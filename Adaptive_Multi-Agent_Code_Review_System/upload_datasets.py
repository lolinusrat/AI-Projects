"""Upload the local golden datasets into LangSmith as Key-Value datasets.

Reads the CSVs under ``Golden_dataset/`` with pandas, parses the stringified
JSON in ``input_context`` into real dicts, and bulk-uploads each file as a
LangSmith ``kv`` dataset. Idempotent: a dataset that already exists is skipped,
so re-running never creates duplicates.

    python upload_datasets.py
"""

from __future__ import annotations

import json
import os
from pathlib import Path

import pandas as pd
from dotenv import load_dotenv
from langsmith import Client
from langsmith.schemas import DataType

load_dotenv()

DATASET_DIR = Path(__file__).resolve().parent / "evals" / "Golden_dataset"

# (csv filename, LangSmith dataset name, description)
DATASETS = [
    (
        "triage_router_dataset.csv",
        "triage_router_golden",
        "50 cases measuring zero-LLM triage routing (LIGHT vs HEAVY) classification accuracy.",
    ),
    (
        "mcp_server_dataset.csv",
        "mcp_server_golden",
        "30 cases validating MCP path-containment boundaries and file-constraint thresholds.",
    ),
]


def _parse_context(raw: object, test_id: object) -> dict:
    """Safely turn the stringified-JSON ``input_context`` cell into a dict.

    Empty/NaN cells become ``{}``; anything that fails to parse is reported and
    also falls back to ``{}`` so one bad row can't abort the whole upload.
    """
    if pd.isna(raw) or str(raw).strip() == "":
        return {}
    try:
        parsed = json.loads(raw)
        return parsed if isinstance(parsed, dict) else {"value": parsed}
    except (json.JSONDecodeError, TypeError) as exc:
        print(f"  ! could not parse input_context for {test_id}: {exc} — using {{}}")
        return {}


def _build_examples(df: pd.DataFrame) -> list[dict]:
    """Map each CSV row to a LangSmith example (inputs / outputs / metadata)."""
    examples: list[dict] = []
    for _, row in df.iterrows():
        examples.append(
            {
                "inputs": {
                    # test_id in inputs so it's a first-class column in the
                    # LangSmith experiment grid (metadata isn't shown by default).
                    "test_id": row["test_id"],
                    "input_primary": row["input_primary"],
                    "input_context": _parse_context(row["input_context"], row["test_id"]),
                    "sub_component": row["sub_component"],
                },
                "outputs": {
                    "expected_output": row["expected_output"],
                    "expected_route": row["expected_route"],
                    "eval_metric": row["eval_metric"],
                },
                # Light metadata for traceability back to the source row.
                "metadata": {
                    "test_id": row["test_id"],
                    "category": row["category"],
                    "eval_criteria": row["eval_criteria"],
                    "notes": row["notes"],
                },
            }
        )
    return examples


def upload_dataset(client: Client, filename: str, dataset_name: str, description: str) -> None:
    """Create one LangSmith kv dataset from a CSV and bulk-upload its examples."""
    if client.has_dataset(dataset_name=dataset_name):
        print(f"= Skipping '{dataset_name}' — dataset already exists.")
        return

    csv_path = DATASET_DIR / filename
    if not csv_path.exists():
        print(f"! Skipping '{dataset_name}' — file not found: {csv_path}")
        return

    df = pd.read_csv(csv_path)
    examples = _build_examples(df)

    dataset = client.create_dataset(
        dataset_name=dataset_name,
        description=description,
        data_type=DataType.kv,  # Key-Value dataset ("kv")
    )
    # Single bulk call — efficient and avoids per-example rate limits.
    client.create_examples(dataset_id=dataset.id, examples=examples)
    print(f"+ Created '{dataset_name}' with {len(examples)} examples (from {filename}).")


def main() -> None:
    if not (os.getenv("LANGSMITH_API_KEY") or os.getenv("LANGCHAIN_API_KEY")):
        raise SystemExit("LANGSMITH_API_KEY is required to upload datasets.")

    client = Client()
    print(f"Uploading golden datasets from {DATASET_DIR} ...")
    for filename, dataset_name, description in DATASETS:
        upload_dataset(client, filename, dataset_name, description)
    print("Done.")


if __name__ == "__main__":
    main()
