"""Zero-LLM triage routing evaluation harness.

Measures the deterministic triage router (`utils.complexity.compute_complexity_profile`,
exposed in the graph as `triage_node`) against a reproducible golden dataset:

  * **Triage Routing Precision** — accuracy of route vs. the golden label.
  * **System Efficiency** — per-case latency of the (zero-LLM) profile call.
  * **Token / infra cost** — $0.00 by construction; the router makes no model call.

The harness also reconstructs the *initial unoptimized string-matching baseline*
(`evals.baseline.baseline_route`) so the delta from that baseline to the current
weighted-metric engine is measurable (`evals.report`).

Everything here is offline and deterministic. The LangSmith evaluation of the
ingestion + routing layers lives in the top-level `run_evals.py`.
"""
