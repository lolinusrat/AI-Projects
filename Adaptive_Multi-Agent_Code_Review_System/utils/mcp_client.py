"""Synchronous client for the Git/Filesystem MCP server (``mcp_server.py``).

`connect_mcp_server(workspace_path)` is a context manager that spawns the MCP
server as a stdio subprocess scoped to one sandbox, yields a thin **synchronous**
session wrapper, and tears the subprocess down on exit. The live JSON-RPC pipe
therefore lives only for the duration of a node's ``with`` block — it never
enters ``CodeReviewState`` and so never reaches the SqliteSaver checkpointer.

    with connect_mcp_server(state["workspace_path"]) as mcp:
        manifest = mcp.clone(repo_url)["file_manifest"]
        code = mcp.read("app.py")

The MCP SDK is async-only; we bridge to sync with a private event loop per
``with`` block. That is safe because nodes are synchronous (no running loop) and
each node opens its own short-lived session, exactly as designed.
"""

from __future__ import annotations

import asyncio
import json
import queue
import sys
import threading
from concurrent.futures import Future
from contextlib import contextmanager
from pathlib import Path
from typing import Any, Callable, Dict, Iterator, List, Optional

from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

# Repo root = parent of this `utils/` package. The server is launched with this
# as its cwd so its ``from utils.repo import ...`` reuse resolves.
_REPO_ROOT = Path(__file__).resolve().parent.parent
_SERVER_SCRIPT = _REPO_ROOT / "mcp_server.py"


def _unwrap(result: Any) -> Any:
    """Turn a CallToolResult into the plain Python value the tool returned.

    Prefers the typed ``structuredContent`` (FastMCP wraps bare list/str returns
    under a ``"result"`` key; dict returns pass through). Falls back to decoding
    the text content block as JSON, then to raw text. Raises on tool errors.
    """
    if getattr(result, "isError", False):
        raise RuntimeError(_text(result) or "MCP tool returned an error.")

    structured = getattr(result, "structuredContent", None)
    if isinstance(structured, dict):
        return structured["result"] if set(structured) == {"result"} else structured

    text = _text(result)
    try:
        return json.loads(text)
    except (json.JSONDecodeError, TypeError):
        return text


def _text(result: Any) -> str:
    """Concatenate the text content blocks of a CallToolResult."""
    return "".join(
        getattr(block, "text", "") for block in getattr(result, "content", []) or []
    )


class _SyncMCPSession:
    """Synchronous facade over the async ``ClientSession``.

    Tool calls are forwarded to the worker thread (which owns the event loop and
    the live session) via the injected `call_fn`, which blocks until the result
    is ready. The caller never touches the loop or the session directly.
    """

    def __init__(self, call_fn: Callable[[str, Dict[str, Any]], Any]) -> None:
        self._call_fn = call_fn

    def call(self, name: str, arguments: Dict[str, Any]) -> Any:
        """Invoke an MCP tool by name and return its unwrapped Python result."""
        return self._call_fn(name, arguments)

    # --- Convenience wrappers mirroring the server's three tools -----------

    def clone(self, repo_url: str, branch: Optional[str] = None) -> Dict[str, Any]:
        """Shallow-clone into the sandbox; returns {workspace_path, file_count,
        file_manifest}."""
        return self.call("git_clone", {"repo_url": repo_url, "branch": branch})

    def list_dir(self, rel_path: str = ".") -> List[Dict[str, str]]:
        """List immediate entries under a sandbox-relative directory."""
        return self.call("list_directory", {"rel_path": rel_path})

    def read(self, rel_path: str) -> str:
        """Return one sandbox-relative file's contents (lazy load)."""
        return self.call("read_file", {"rel_path": rel_path})


# Sentinel pushed onto the command queue to tell the worker coroutine to exit.
_SHUTDOWN = object()


@contextmanager
def connect_mcp_server(workspace_path: str) -> Iterator[_SyncMCPSession]:
    """Spawn the sandbox-scoped MCP server over stdio and yield a sync session.

    A dedicated worker thread runs one event loop whose single coroutine holds
    the stdio + session ``async with`` stack open for the whole block and
    services tool calls pulled off a queue. Opening and closing the anyio task
    groups in the *same* task is mandatory — doing it across two
    ``run_until_complete`` calls trips "exit cancel scope in a different task".

    The subprocess and pipe are fully torn down when the ``with`` block exits.
    Nothing here is stored in graph state.
    """
    params = StdioServerParameters(
        command=sys.executable,                 # the venv interpreter
        args=[str(_SERVER_SCRIPT), workspace_path],
        cwd=str(_REPO_ROOT),                     # so the server's utils import resolves
    )

    cmd_q: "queue.Queue[Any]" = queue.Queue()
    ready = threading.Event()
    startup: Dict[str, BaseException] = {}

    def _thread_main() -> None:
        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)

        async def _serve() -> None:
            try:
                async with stdio_client(params) as (read, write):
                    async with ClientSession(read, write) as session:
                        await session.initialize()
                        ready.set()  # session live — unblock the caller
                        while True:
                            # Await the blocking queue without stalling the loop.
                            item = await loop.run_in_executor(None, cmd_q.get)
                            if item is _SHUTDOWN:
                                return
                            name, arguments, fut = item
                            try:
                                result = await session.call_tool(name, arguments)
                                fut.set_result(_unwrap(result))
                            except BaseException as exc:  # noqa: BLE001 — relay to caller
                                fut.set_exception(exc)
            except BaseException as exc:  # noqa: BLE001 — startup/transport failure
                startup["error"] = exc
                ready.set()

        loop.run_until_complete(_serve())
        loop.close()

    worker = threading.Thread(target=_thread_main, name="mcp-session", daemon=True)
    worker.start()
    ready.wait()
    if "error" in startup:
        worker.join(timeout=5)
        raise RuntimeError("MCP server failed to start.") from startup["error"]

    def _call(name: str, arguments: Dict[str, Any]) -> Any:
        fut: "Future[Any]" = Future()
        cmd_q.put((name, arguments, fut))
        return fut.result()  # blocks until the worker fulfills it

    try:
        yield _SyncMCPSession(_call)
    finally:
        cmd_q.put(_SHUTDOWN)
        worker.join(timeout=10)
