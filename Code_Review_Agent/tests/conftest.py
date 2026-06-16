"""Pytest fixtures / environment bootstrap.

Set a dummy NEBIUS_API_KEY *before* `config.settings` is imported so importing
`graph` never fails in CI (where no real key is present). No network calls are
made at client-construction time, so a dummy value is fine. `load_dotenv` in
settings uses `override=False`, so a real key already in the environment still
wins; we only fill the gap.
"""

import os

os.environ.setdefault("NEBIUS_API_KEY", "test-dummy-key")
# Ensure the optional Anthropic client stays disabled during tests.
os.environ.pop("ANTHROPIC_API_KEY", None)
