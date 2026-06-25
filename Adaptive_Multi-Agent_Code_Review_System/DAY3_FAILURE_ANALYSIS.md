# Day 3 — Failure Analysis Report

**Scope:** deterministic ingestion + routing layers (zero-LLM triage router, MCP sandbox).
**Method:** code-based exact-match evaluators run via LangSmith `evaluate()` over the two golden datasets, plus live heavy-vs-light review runs to measure real downstream cost.

**Baseline scores**

| Pipeline | Experiment | Dataset | Score |
|---|---|---|---|
| Triage router | [`triage-formula-baseline`](https://smith.langchain.com/o/f499997a-1a79-4942-9b6d-777cfbe442ee/datasets/dc7f71b4-1ce2-4a28-b87c-4be47f1ca13c/compare?selectedSessions=fb361b16-0339-41a0-8bee-0fc5c6ba06ce) | triage_router_golden (50) | **96.0%** (48/50) |
| MCP server | [`mcp-sandbox-baseline`](https://smith.langchain.com/o/f499997a-1a79-4942-9b6d-777cfbe442ee/datasets/abb49678-ebb9-486e-b160-61b0c20873e0/compare?selectedSessions=52e96256-52f0-4c77-b82c-39f65712184d) | mcp_server_golden (30) | **100.0%** (30/30) |

MCP is clean — **no failures**, so no MCP fix is proposed below. All failures are in triage.

---

## 1. Failure Mode Clusters (2 genuine modes)

Both failures are the same shape — **false-HEAVY** (a LIGHT case over-escalated to the heavy path) — driven by two distinct triggers. We found only 2 failures total, so we report 2 modes rather than forcing a third.

### Mode A — Composite-score over-trigger near the boundary
- **Case `TR-HP-10`** — `total_loc=780, file_count=14, api_imports=2, risk_hits=0`
- Score = `api(2×2=4) + loc(780//200=3) + files(14//5=2) = 9` ≥ `HEAVY_SCORE(8)` → **HEAVY**; expected **LIGHT**.
- **Root cause:** an accumulation of *weak* signals (moderate LOC + breadth + a couple imports) with **zero** strong/risk signal still crosses the composite cutoff. The `score >= HEAVY_SCORE` boundary fires with no single direct trigger present.
- **Trace:** https://smith.langchain.com/o/f499997a-1a79-4942-9b6d-777cfbe442ee/projects/p/fb361b16-0339-41a0-8bee-0fc5c6ba06ce/r/019efd06-458a-7da2-ba36-33c96d9336fc

### Mode B — Single risk-keyword hard override
- **Case `TR-EC-04`** — `total_loc=790, file_count=1, api_imports=0, risk_hits=1`
- `risk_hits > 0` → unconditional **HEAVY**; expected **LIGHT** ("precision floor verification").
- **Root cause:** the `if risk_hits > 0` trigger treats *one* keyword match as decisive, ignoring magnitude/context — a single incidental hit force-escalates an otherwise tiny, low-risk file.
- **Trace:** https://smith.langchain.com/o/f499997a-1a79-4942-9b6d-777cfbe442ee/projects/p/fb361b16-0339-41a0-8bee-0fc5c6ba06ce/r/019efd06-4582-7fd3-8b35-f5d121863d6e

> Interpretation: these are edge cases where the production formula is **more aggressive** than the golden policy. The levers below assume the golden labels are the intended policy; if not, the dataset's two edge cases are themselves worth revisiting.

---

## 2. Measured financial / SLA impact

**Both failures are false-HEAVY, so each misroute runs the heavy pipeline instead of the light one.** The cost of an error is therefore the heavy−light delta. Measured from **live Nebius runs** (n=5 per path; E2B + Mem0 disabled to isolate the LLM path; `COMPILER_MODEL` substituted to the available `deepseek-ai/DeepSeek-V4-Pro` — the configured `DeepSeek-V3.2` 404s, see §3):

| Path | LLM calls/run | Avg tokens | Avg cost | Median latency | p95 latency |
|---|---|---|---|---|---|
| LIGHT (Qwen-30B) | 1.0 | 371 | **$0.000046** | **1.09 s** | 2.13 s |
| HEAVY (Llama-70B + DeepSeek-V4) | 6.0 | 5,314 | **$0.003354** | **32.22 s** | 365.92 s* |

Per-model tokens (heavy): DeepSeek-V4-Pro ≈ 3,599/run, Llama-3.3-70B ≈ 1,715/run.

**Cost / SLA of each misroute (heavy − light):**
- **+$0.0033 per misroute** (≈ **73× the cost** of the correct light route).
- **+31.1 s median latency** per misroute (1.09 s → 32.22 s).

**Scaled at the 4% baseline error rate (2/50):** per **1,000 reviews** → ~40 misroutes → **+$0.13** wasted spend and **~+20.7 min** of cumulative excess latency (each affected request feels **~+31 s**).

**Estimate vs. measured (corrects Day-3 mid-day estimate):** earlier estimate was heavy ≈ $0.0072 / delta ≈ $0.007. Measured heavy is **$0.0034 / delta $0.0033** — the estimate was ~2× high.

\* **Caveats:** n=5 is small; the heavy **p95 (366 s) is dominated by one outlier run** (Nebius tail/retry) — **median (32 s) is representative**. DeepSeek-V4-Pro is priced with a PROXY rate ($0.50/$1.50 per 1M, the prior DeepSeek tier) since V4-Pro has no published rate and isn't in the LangSmith price map.

---

## 3. Bridge to Day 4 — top 3 targeted engineering levers

### Lever 1 — Gate the composite-score trigger (fixes Mode A)
In `utils/complexity.route_from_metrics`, the `score >= HEAVY_SCORE` rule lets pure accumulation of weak signals trip HEAVY. **Targeted change:** require at least one *direct* trigger (risk/LOC/file/API) before the score alone can escalate, or raise `HEAVY_SCORE` 8→10 and/or change `>=` to `>`. Validate by re-running `triage-formula-baseline` (target: `TR-HP-10` → LIGHT without regressing the other 49).

### Lever 2 — Add a risk-keyword floor (fixes Mode B)
Replace the absolute `if risk_hits > 0` override with a floor, e.g. `if risk_hits >= RISK_FLOOR` (start at 2), or fold risk into the weighted score instead of an unconditional override, so a single incidental hit no longer force-escalates. Validate: `TR-EC-04` → LIGHT; confirm the genuinely risky micro cases (the `micro_repo_risk_keyword` slice) stay HEAVY.

### Lever 3 — Fix + guard the compiler model (unblocks the heavy path)
**Highest urgency, found during measurement:** the configured `COMPILER_MODEL = deepseek-ai/DeepSeek-V3.2` returns **404** on Nebius — the heavy path is currently non-functional in production. **Change:** update the default to `deepseek-ai/DeepSeek-V4-Pro`, add a startup model-availability check (fail fast / fallback tier), and register V4-Pro pricing via `scripts/register_model_prices.py` so cost telemetry keeps working.

*(No MCP lever proposed — path-containment / size-cap logic scored 100%; tightening it now would be unjustified.)*
