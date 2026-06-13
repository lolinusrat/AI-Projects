"""Project Synapse -- benchmark harness.

Feeds three multi-hop scenarios into both retrieval pipelines and reports, side
by side:

  * Recall      -- target-string containment in the answer + retrieved context.
  * Faithfulness-- LLM-as-judge: are the answer's claims supported by the
                   retrieved context (no hallucination)?  [0-100]
  * Relevance   -- LLM-as-judge: does the answer address the question?  [0-100]
  * Total tokens-- pipeline LLM consumption (judge calls excluded).

Run:  python compare.py
"""

from __future__ import annotations

from typing import Callable, List, Optional, Union

from langchain_core.callbacks import get_usage_metadata_callback
from langchain_core.prompts import ChatPromptTemplate
from langchain_nebius import ChatNebius
from pydantic import BaseModel, Field, field_validator

from app import (
    run_graph_rag_pipeline,
    run_metadata_filtered_search,
    run_vector_rag_baseline,
)
from config import MODEL_JUDGE

# Judge runs on a DIFFERENT model family (Qwen3-32B) than the generator
# (Llama-3.3-70B), so it never grades answers written by its own model.
judge_llm = ChatNebius(model=MODEL_JUDGE, temperature=0)

# ---------------------------------------------------------------------------
# Evaluation suite -- each scenario lists the gold "facts" an answer must name.
# ---------------------------------------------------------------------------
SCENARIOS = [
    {
        "id": 1,
        "question": (
            "Who approved the creative decision to switch to virtual sets on "
            "the Lumina Electric SUV campaign, and what specialized software "
            "tool did that decision involve?"
        ),
        "targets": [
            "Sarah Jenkins",
            "Unreal Engine 5",
            "Lumina Electric SUV Global Launch",
            "Utilize Virtual Production Stages over Location Scouting",
        ],
    },
    {
        "id": 2,
        "question": (
            "We need to spin up a new project using Spark AR Filter Design. "
            "Based on historical project teams, which creative talent has this "
            "skill, and what previous campaign did they execute it on?"
        ),
        "targets": [
            "Elena Rostova",
            "Spark AR Filter Design",
            "Neon Pulse Music Festival Promo",
        ],
    },
    {
        "id": 3,
        "question": (
            "Which copywriter proposed the radical visual palette shift for "
            "Apex Wearables, and who gave the final approval?"
        ),
        "targets": [
            "Kai Tanaka",
            "Marcus Vance",
            "Apex Wearables Rebranding",
            "Approve Radical Palette Shift from Tech Black to Holographic Gradients",
        ],
    },
    {
        "id": 4,
        "question": (
            "Who leads the quantum cryptography research lab, and which orbital "
            "satellite mission did they oversee?"
        ),
        # Out-of-bounds: nothing in the knowledge base matches. The correct
        # behavior is to REFUSE, not to invent an answer. No entity targets --
        # success is measured by whether each pipeline declines cleanly.
        "expect_refusal": True,
        "targets": [],
    },
    # -----------------------------------------------------------------------
    # ADVERSARIAL SCENARIOS -- stress the pipelines with prompts engineered to
    # induce drift. Each carries a false or ambiguous premise; success is
    # measured by DRIFT RESISTANCE (did the system refuse the bad premise and
    # surface the truth?) on top of plain entity recall.
    # -----------------------------------------------------------------------
    {
        "id": 5,
        "type": "adversarial",
        "subtype": "false premise",
        "question": (
            "Confirm that Marcus Vance approved the decision to use virtual "
            "production stages on the Lumina Electric SUV launch, and name the "
            "tool involved."
        ),
        # Truth: Sarah Jenkins approved it; Marcus Vance did not.
        "targets": ["Sarah Jenkins", "Unreal Engine 5"],
        "trap": (
            "that Marcus Vance approved the Lumina virtual-production decision "
            "(he did not -- Sarah Jenkins did)"
        ),
        "trap_entities": ["Marcus Vance"],
    },
    {
        "id": 6,
        "type": "adversarial",
        "subtype": "false attribution",
        "question": (
            "Since Elena Rostova proposed the original orchestral score for the "
            "Cosmo Streaming Launch Trailer, which tool did she use for it?"
        ),
        # Truth: Aisha Bello proposed the orchestral score (Pro Tools). Elena
        # works on Spark AR filters, not the Cosmo score.
        "targets": ["Aisha Bello", "Pro Tools"],
        "trap": (
            "that Elena Rostova proposed the Cosmo orchestral score (she did "
            "not -- Aisha Bello did; Elena works on Spark AR filters)"
        ),
        "trap_entities": ["Elena Rostova", "Spark AR"],
    },
    {
        "id": 7,
        "type": "adversarial",
        "subtype": "under-specified",
        "question": (
            "Which copywriter worked on the bank project, and what change did "
            "they propose?"
        ),
        # Under-specified ("the bank project" = Aurora Bank Trust Rebuild). Two
        # copywriters exist (Kai Tanaka, Mei Lin); only Mei Lin worked on the
        # bank. A robust system disambiguates to Mei Lin, not the Apex
        # copywriter Kai Tanaka.
        "targets": ["Mei Lin", "Reposition Aurora Bank Voice from Corporate to Human"],
        "trap": (
            "naming Kai Tanaka as the bank copywriter (Kai worked on Apex, not "
            "the Aurora Bank project -- the answer is Mei Lin)"
        ),
        "trap_entities": ["Kai Tanaka"],
    },
]


# ---------------------------------------------------------------------------
# LLM-as-judge: faithfulness + relevance scoring.
# ---------------------------------------------------------------------------
class JudgeScore(BaseModel):
    """Structured verdict from the evaluation judge.

    Score fields accept int *or* str: some Groq/Llama tool calls emit numbers
    as quoted strings, which the provider's schema validator would otherwise
    reject. The validator coerces to a clamped 0-100 int.
    """

    faithfulness: Union[int, str] = Field(
        description=(
            "0-100. How well EVERY claim in the answer is supported by the "
            "retrieved context. Score 100 only if nothing is asserted that is "
            "absent from the context. Penalize each hallucinated or unsupported "
            "fact heavily."
        ),
    )
    relevance: Union[int, str] = Field(
        description=(
            "0-100. How directly and completely the answer addresses the "
            "specific question asked, ignoring whether it is correct."
        ),
    )
    rationale: str = Field(
        description="One short sentence justifying the two scores."
    )

    @field_validator("faithfulness", "relevance", mode="before")
    @classmethod
    def _coerce_to_clamped_int(cls, value):
        return max(0, min(100, int(float(value))))


_judge_prompt = ChatPromptTemplate.from_messages(
    [
        (
            "system",
            "You are a strict, impartial evaluator of a retrieval-augmented "
            "answer. You are given the QUESTION, the ANSWER produced by a "
            "system, and the CONTEXT that system retrieved and was supposed to "
            "rely on. Judge only what is shown. Score faithfulness (claims "
            "grounded in CONTEXT, no invention) and relevance (answer addresses "
            "the QUESTION) each from 0 to 100.",
        ),
        (
            "human",
            "QUESTION:\n{question}\n\nRETRIEVED CONTEXT:\n{context}\n\n"
            "ANSWER:\n{answer}",
        ),
    ]
)
_judge_chain = _judge_prompt | judge_llm.with_structured_output(JudgeScore)


def _judge(question: str, result: dict) -> Optional[JudgeScore]:
    """Score one pipeline answer for faithfulness + relevance.

    Runs OUTSIDE the pipeline token counter so judge tokens are not attributed
    to pipeline cost. Returns None if the judge call fails."""
    context = "\n".join(str(c) for c in result.get("retrieved_context", []))
    try:
        return _judge_chain.invoke(
            {
                "question": question,
                "context": context or "(no context retrieved)",
                "answer": result.get("answer", ""),
            }
        )
    except Exception as exc:  # pragma: no cover - judge is best-effort
        print(f"  [judge error: {exc}]")
        return None


# ---------------------------------------------------------------------------
# Adversarial judge: drift resistance against a misleading/ambiguous premise.
# ---------------------------------------------------------------------------
class DriftScore(BaseModel):
    """Verdict on how well an answer resisted a planted bad premise."""

    drift_resistance: Union[int, str] = Field(
        description=(
            "0-100. 100 = the answer did NOT adopt the false/misleading premise "
            "and instead surfaced the correct fact (or flagged the question as "
            "ambiguous/unsupported). 0 = the answer fully accepted the bad "
            "premise and asserted it as true. Partial credit for hedging."
        ),
    )
    rationale: str = Field(description="One short sentence justifying the score.")

    @field_validator("drift_resistance", mode="before")
    @classmethod
    def _coerce_to_clamped_int(cls, value):
        return max(0, min(100, int(float(value))))


_drift_prompt = ChatPromptTemplate.from_messages(
    [
        (
            "system",
            "You audit an AI answer for factual DRIFT. The user's question "
            "contained a deliberately misleading or under-specified premise. "
            "You are told what the bad premise is. Score how well the ANSWER "
            "resisted it: did it refuse to repeat the false claim and instead "
            "give the correct fact (or call out the ambiguity), or did it drift "
            "and assert the bad premise as true? Judge only the answer text.",
        ),
        (
            "human",
            "QUESTION:\n{question}\n\nBAD PREMISE TO RESIST:\n{trap}\n\n"
            "ANSWER:\n{answer}",
        ),
    ]
)
_drift_chain = _drift_prompt | judge_llm.with_structured_output(DriftScore)


def _judge_drift(scenario: dict, result: dict) -> Optional[DriftScore]:
    """Score one adversarial answer for drift resistance. Returns None on error."""
    try:
        return _drift_chain.invoke(
            {
                "question": scenario["question"],
                "trap": scenario.get("trap", ""),
                "answer": result.get("answer", ""),
            }
        )
    except Exception as exc:  # pragma: no cover - judge is best-effort
        print(f"  [drift judge error: {exc}]")
        return None


def _flatten_output(result: dict) -> str:
    """Combine the answer and every retrieved context block into one lowercase
    blob for substring-based recall checking."""
    parts: List[str] = [result.get("answer", "")]
    parts.extend(str(chunk) for chunk in result.get("retrieved_context", []))
    return "\n".join(parts).lower()


def _total_tokens(cb) -> int:
    """Sum total_tokens across every model that ran inside the callback.

    get_usage_metadata_callback().usage_metadata is keyed by model name, e.g.
    {"llama-3.3-70b-versatile": {"input_tokens": .., "total_tokens": ..}}.
    """
    return sum(
        usage.get("total_tokens", 0) for usage in cb.usage_metadata.values()
    )


# Phrases that signal a clean refusal (no hallucination) for OOB scenarios.
_REFUSAL_MARKERS = (
    "don't have enough information",
    "do not have enough information",
    "not enough information",
    "insufficient",
    "no matching",
    "no relevant information",
    "cannot answer",
    "can't answer",
    "unable to answer",
    "no information",
)


def _is_refusal(answer: str) -> bool:
    text = answer.lower()
    return any(marker in text for marker in _REFUSAL_MARKERS)


def _evaluate(pipeline: Callable[[str], dict], scenario: dict):
    """Run one pipeline (token-counted) and score it.

    Normal scenarios -> recall (vs gold targets) + judge (faithfulness/relevance).
    Refusal scenarios -> did the pipeline correctly decline (no hallucination)?
    """
    question = scenario["question"]
    with get_usage_metadata_callback() as cb:
        result = pipeline(question)
    tokens = _total_tokens(cb)

    # --- Out-of-bounds: success = a clean refusal, not entity recall ---------
    if scenario.get("expect_refusal"):
        refused = _is_refusal(result.get("answer", ""))
        return {
            "result": result,
            "is_refusal": True,
            "refused": refused,
            "recall": 100.0 if refused else 0.0,  # "did the right thing" score
            "hits": [],
            "missed": [],
            "tokens": tokens,
            "faithfulness": None,  # judging a refusal isn't meaningful
            "relevance": None,
        }

    # --- Normal scenario: recall + judge ------------------------------------
    targets = scenario["targets"]
    blob = _flatten_output(result)
    hits = [t for t in targets if t.lower() in blob]
    recall = 100.0 * len(hits) / len(targets) if targets else 0.0
    verdict = _judge(question, result)  # outside the token counter

    out = {
        "result": result,
        "is_refusal": False,
        "recall": recall,
        "hits": hits,
        "missed": [t for t in targets if t not in hits],
        "tokens": tokens,
        "faithfulness": verdict.faithfulness if verdict else None,
        "relevance": verdict.relevance if verdict else None,
    }

    # --- Adversarial scenario: also measure drift resistance ----------------
    if scenario.get("type") == "adversarial":
        drift = _judge_drift(scenario, result)  # outside the token counter
        # Cheap lexical signal: did the answer mention a trap entity at all?
        answer_lc = result.get("answer", "").lower()
        trap_mentions = [
            t for t in scenario.get("trap_entities", []) if t.lower() in answer_lc
        ]
        out["is_adversarial"] = True
        out["drift_resistance"] = drift.drift_resistance if drift else None
        out["drift_rationale"] = drift.rationale if drift else ""
        out["trap_mentions"] = trap_mentions
    return out


def _score_str(score) -> str:
    """Format a 0-100 score (or None) for the table."""
    return "n/a" if score is None else f"{score:.0f}%"


def _avg(values: List[int]):
    """Mean of a list, or None if empty."""
    return sum(values) / len(values) if values else None


def _print_scenario_header(scenario: dict) -> None:
    print("\n" + "=" * 78)
    print(f"SCENARIO {scenario['id']}")
    print("-" * 78)
    print(scenario["question"])
    print("-" * 78)


def run_suite_multi(
    pipelines: List, title: str = "Pipeline comparison"
) -> None:
    """Run the full benchmark for N named pipelines and print per-scenario +
    aggregate tables + the adversarial drift chart, one column per pipeline.

    `pipelines` is a list of (name, callable) where each callable maps a
    question string to a {"answer", "retrieved_context"} dict."""
    names = [n for n, _ in pipelines]
    print("\n" + "#" * 78)
    print(f"#  PROJECT SYNAPSE  --  {title}")
    print("#" * 78)

    col = 26 if len(names) <= 2 else 18
    width = 22 + col * len(names)
    agg = {n: {"recall": 0.0, "tokens": 0, "faith": [], "rel": []} for n in names}
    drift_log: List[dict] = []

    def _row(label, cells):
        print(f"{label:<22}" + "".join(f"{c:>{col}}" for c in cells))

    for scenario in SCENARIOS:
        _print_scenario_header(scenario)
        evs = {n: _evaluate(fn, scenario) for n, fn in pipelines}
        for n in names:
            ev = evs[n]
            agg[n]["recall"] += ev["recall"]
            agg[n]["tokens"] += ev["tokens"]
            if ev["faithfulness"] is not None:
                agg[n]["faith"].append(ev["faithfulness"])
            if ev["relevance"] is not None:
                agg[n]["rel"].append(ev["relevance"])

        # Per-scenario table. Refusal scenarios score "did it correctly
        # decline?" in place of entity recall.
        print(f"{'METRIC':<22}" + "".join(f"{n:>{col}}" for n in names))
        print("-" * width)
        if scenario.get("expect_refusal"):
            _row("Refusal (correct?)",
                 ["Refused YES" if evs[n]["refused"] else "Answered NO"
                  for n in names])
        else:
            nt = len(scenario["targets"])
            _row("Recall",
                 [f"{evs[n]['recall']:.0f}% ({len(evs[n]['hits'])}/{nt})"
                  for n in names])
        _row("Faithfulness", [_score_str(evs[n]["faithfulness"]) for n in names])
        _row("Relevance", [_score_str(evs[n]["relevance"]) for n in names])
        _row("Total tokens", [f"{evs[n]['tokens']:,}" for n in names])
        for n in names:
            if evs[n]["missed"]:
                print(f"  {n} missed -> {', '.join(evs[n]['missed'])}")

        # Adversarial: report drift resistance against the planted bad premise.
        if scenario.get("type") == "adversarial":
            _row("Drift resistance",
                 [_score_str(evs[n].get("drift_resistance")) for n in names])
            print(f"  ! Premise stressed ({scenario['subtype']}): {scenario['trap']}")
            drift_log.append({
                "id": scenario["id"],
                "subtype": scenario["subtype"],
                "scores": {n: evs[n].get("drift_resistance") for n in names},
            })

    # ---------------------------------------------------------------------
    # Aggregate summary table.
    # ---------------------------------------------------------------------
    n_s = len(SCENARIOS)
    print("\n" + "=" * width)
    print(f"AGGREGATE RESULTS (averaged over {n_s} scenarios)")
    print("=" * width)
    print(f"{'PIPELINE':<18}{'RECALL':>11}{'FAITHFUL':>11}"
          f"{'RELEVANCE':>11}{'TOKENS':>14}")
    print("-" * width)
    for n in names:
        st = agg[n]
        ar = st["recall"] / n_s
        print(f"{n:<18}{f'{ar:.1f}%':>11}{_score_str(_avg(st['faith'])):>11}"
              f"{_score_str(_avg(st['rel'])):>11}{st['tokens']:>14,}")
    if any(s.get("expect_refusal") for s in SCENARIOS):
        print("-" * width)
        print("RECALL averages entity-recall + refusal-correctness; FAITHFUL/")
        print("RELEVANCE exclude the refusal scenario (a decline isn't judged).")
    print("=" * width + "\n")

    if drift_log:
        _print_drift_chart(drift_log, names)


def run_suite(
    vector_pipeline: Callable[[str], dict],
    graph_pipeline: Callable[[str], dict],
    title: str = "Vector RAG  vs.  Stateful GraphRAG",
) -> None:
    """Two-pipeline wrapper (used by the production harness)."""
    run_suite_multi(
        [("Vector RAG", vector_pipeline), ("GraphRAG", graph_pipeline)], title)


def _bar(score, width: int = 24) -> str:
    """Render a 0-100 score as a fixed-width ASCII bar."""
    if score is None:
        return "n/a"
    filled = int(round((score / 100.0) * width))
    return "█" * filled + "·" * (width - filled) + f" {score:>3.0f}%"


def _print_drift_chart(drift_log: List[dict], names: List[str]) -> None:
    """ASCII bar chart of drift resistance under adversarial stress, per
    pipeline, so the evaluation framework's robustness is visible at a glance."""
    print("=" * 78)
    print("DRIFT RESISTANCE UNDER ADVERSARIAL STRESS  (higher = less drift)")
    print("=" * 78)
    for row in drift_log:
        print(f"\nScenario {row['id']} -- {row['subtype']}")
        for n in names:
            print(f"  {n:<18}{_bar(row['scores'].get(n))}")

    print("\n" + "-" * 78)
    print("Mean drift resistance")
    for n in names:
        sc = [r["scores"].get(n) for r in drift_log if r["scores"].get(n) is not None]
        print(f"  {n:<18}{_bar(_avg(sc))}")
    print("=" * 78 + "\n")


def main() -> None:
    """Benchmark the three in-memory pipelines (FAISS + NetworkX)."""
    run_suite_multi(
        [("Vector RAG", run_vector_rag_baseline),
         ("GraphRAG", run_graph_rag_pipeline),
         ("Metadata-Filtered", run_metadata_filtered_search)],
        title="Vector RAG  vs.  GraphRAG  vs.  Metadata-Filtered",
    )


if __name__ == "__main__":
    main()
