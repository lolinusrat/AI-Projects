"""Shared benchmark primitives for MLX and Ollama (both OpenAI-compatible).

Design notes
------------
* Both MLX (`mlx_lm.server`) and Ollama expose an OpenAI-compatible
  `/v1/chat/completions` endpoint, so a *single* streaming client measures both
  engines with identical code -> the comparison is controlled by construction.
* We stream (SSE) so Time-To-First-Token is a true wall-clock measurement:
  time from request send to the first non-empty content delta.
* Throughput is reported as *decode* tokens/sec = output_tokens / (total - ttft).
  This matches Ollama's own tok/s (eval_count / eval_duration), which excludes
  prompt-eval time, so the two engines are compared on the same definition.
* max_tokens is capped (default 512) so runtime and output length are bounded
  and equal across engines -> tok/s and latency are apples-to-apples.
"""
import json, time, subprocess, threading, urllib.request

# The three prompts, exactly as specified for this benchmark.
PROMPTS = {
    "P1_Explain":   "Explain Project Synapse architecture.",
    "P2_Summary":   "Summarize Project Synapse in five bullet points.",
    "P3_Reasoning": "Explain why Stateful GraphRAG outperforms Vector RAG for multi-hop reasoning.",
}
MAX_TOKENS = 512


def stream_chat(base_url, model, prompt, max_tokens=MAX_TOKENS, timeout=180):
    """One streaming chat completion. Returns per-request metrics dict."""
    body = json.dumps({
        "model": model,
        "messages": [{"role": "user", "content": prompt}],
        "max_tokens": max_tokens,
        "temperature": 0.0,
        "stream": True,
        "stream_options": {"include_usage": True},
    }).encode()
    req = urllib.request.Request(base_url.rstrip("/") + "/chat/completions",
                                 data=body, headers={"Content-Type": "application/json"})
    start = time.perf_counter()
    ttft = None
    n_content = 0            # streamed content deltas (1 delta ~= 1 token)
    usage_out = None
    text = []
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        for raw in resp:
            line = raw.decode("utf-8", "ignore").strip()
            if not line.startswith("data:"):
                continue
            data = line[5:].strip()
            if data == "[DONE]":
                break
            obj = json.loads(data)
            if obj.get("usage"):
                usage_out = obj["usage"].get("completion_tokens")
            choices = obj.get("choices") or []
            if not choices:
                continue
            delta = choices[0].get("delta", {})
            piece = delta.get("content") or ""
            if piece:
                if ttft is None:
                    ttft = time.perf_counter() - start
                n_content += 1
                text.append(piece)
    total = time.perf_counter() - start
    out_tokens = usage_out if usage_out else n_content
    gen_time = max(total - (ttft or 0), 1e-6)
    return {
        "ttft": ttft, "total": total,
        "out_tokens": out_tokens,
        "decode_tps": out_tokens / gen_time,
        "words": len("".join(text).split()),
        "sample": "".join(text).strip(),
    }


def get_rss_mb(pids):
    """Resident memory (MB) summed over the given PIDs (best-effort)."""
    if not pids:
        return 0.0
    plist = ",".join(str(p) for p in pids)
    out = subprocess.run(["bash", "-c", f"ps -o rss= -p {plist} 2>/dev/null | awk '{{s+=$1}} END{{print s}}'"],
                         capture_output=True, text=True).stdout.strip()
    try:
        return int(out) / 1024.0
    except ValueError:
        return 0.0


def ollama_pids():
    out = subprocess.run(["bash", "-c", "pgrep -i ollama | tr '\\n' ' '"],
                         capture_output=True, text=True).stdout.split()
    return [int(x) for x in out if x.isdigit()]


class MemSampler(threading.Thread):
    """Sample peak RSS (MB) of a PID set every `interval` seconds."""
    def __init__(self, pids_fn, interval=0.25):
        super().__init__(daemon=True)
        self.pids_fn = pids_fn
        self.interval = interval
        self.peak = 0.0
        self._stopped = False  # NB: not `_stop` -- that name shadows Thread._stop()
    def run(self):
        while not self._stopped:
            self.peak = max(self.peak, get_rss_mb(self.pids_fn()))
            time.sleep(self.interval)
    def stop(self):
        self._stopped = True
        self.join()


def wait_http_ok(url, timeout_s, interval=0.2):
    """Poll a URL until it returns HTTP 200; return seconds waited, or None."""
    start = time.perf_counter()
    while time.perf_counter() - start < timeout_s:
        try:
            with urllib.request.urlopen(url, timeout=3) as r:
                if r.status == 200:
                    return time.perf_counter() - start
        except Exception:
            time.sleep(interval)
    return None
