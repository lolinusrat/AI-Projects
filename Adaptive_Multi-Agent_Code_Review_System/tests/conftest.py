"""Pytest fixtures / environment bootstrap.

Set a dummy NEBIUS_API_KEY *before* `config.settings` is imported so importing
`graph` never fails in CI (where no real key is present). No network calls are
made at client-construction time, so a dummy value is fine. `load_dotenv` in
settings uses `override=False`, so a real key already in the environment still
wins; we only fill the gap.
"""

import os

import pytest

os.environ.setdefault("NEBIUS_API_KEY", "test-dummy-key")
# Ensure the optional Anthropic client stays disabled during tests.
os.environ.pop("ANTHROPIC_API_KEY", None)
# Hard-disable the Mem0 memory layer for tests so nothing ever hits a real
# account. Setting these *before* `config.settings` runs `load_dotenv()` means
# (override=False) a real key in `.env` can't re-enable it; tests that exercise
# memory monkeypatch the wrapper functions directly instead.
os.environ["MEM0_API_KEY"] = ""
os.environ["MEM0_ENABLED"] = "false"
# Likewise hard-disable E2B so the self-correction loop validates locally in tests
# (no real micro-VMs spun up); the E2B path is unit-tested with a mocked client.
os.environ["E2B_API_KEY"] = ""
# The shipped default checkpointer is now SqliteSaver (durable, on-disk). Importing
# `graph` compiles a module-level graph, so without this the mere import would
# write a stray `checkpoints.sqlite` into the repo. Pin tests to the in-RAM saver
# *before* any test module imports `config.settings` / `graph`. `setdefault` lets a
# developer still force sqlite for a manual run.
os.environ.setdefault("CHECKPOINTER_BACKEND", "memory")


@pytest.fixture(autouse=True)
def _isolate_checkpointer(monkeypatch):
    """Default every test to the in-RAM checkpointer.

    The shipped default is now SqliteSaver (durable, on-disk). For tests that
    build and invoke the graph, that would write a stray `checkpoints.sqlite` into
    the repo and could leak state across runs via shared thread_ids. Pinning to
    `memory` keeps graph tests isolated and side-effect-free. The two tests that
    specifically exercise the SQLite backend monkeypatch this back themselves.
    """
    import config.settings as _cfg

    monkeypatch.setattr(_cfg, "CHECKPOINTER_BACKEND", "memory")
