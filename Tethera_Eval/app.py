"""
Tethera Eval — an advanced LLM evaluation tool.

A single-file Streamlit application implementing a 3-step sequential evaluation
workflow (Harmonize Ingestion -> Tailored Calibration -> Cohesive Clustering)
wrapped in a cinematic "Quiet Luxury" dark-mode canvas.

Run with:  streamlit run app.py
"""

from __future__ import annotations

import io
import time
import random
import textwrap

import pandas as pd
import streamlit as st

# --------------------------------------------------------------------------- #
#  Palette                                                                     #
# --------------------------------------------------------------------------- #
OBSIDIAN = "#090a0f"      # deep charcoal canvas
SURFACE = "#10131b"       # raised surface
SURFACE_2 = "#161a25"     # secondary surface
SILVER = "#e2e8f0"        # primary text (warm silver / slate)
MUTE = "#8a93a6"          # muted text
SMOKE = "#262b38"         # ultra-subtle smoky border
CHAMPAGNE = "#dfc15d"     # primary action / interactive highlight
SAGE = "#81a1c1"          # passing rows
COPPER = "#f28b82"        # failing rows (muted copper-rust)

# --------------------------------------------------------------------------- #
#  Page configuration                                                         #
# --------------------------------------------------------------------------- #
st.set_page_config(
    page_title="Tethera Eval",
    page_icon="◆",
    layout="wide",
    initial_sidebar_state="expanded",
)


# --------------------------------------------------------------------------- #
#  Global styling — custom HTML/CSS injection for the cinematic dark canvas    #
# --------------------------------------------------------------------------- #
def inject_styles() -> None:
    st.markdown(
        f"""
        <style>
        @import url('https://fonts.googleapis.com/css2?family=Cormorant+Garamond:wght@500;600&family=Inter:wght@300;400;500;600&display=swap');

        /* ---- Canvas ---- */
        .stApp {{
            background:
                radial-gradient(1200px 600px at 18% -10%, rgba(223,193,93,0.05), transparent 60%),
                radial-gradient(900px 500px at 100% 0%, rgba(129,161,193,0.04), transparent 55%),
                {OBSIDIAN};
            color: {SILVER};
            font-family: 'Inter', -apple-system, sans-serif;
            font-weight: 300;
        }}

        /* Hide native chrome */
        #MainMenu, footer, header {{ visibility: hidden; }}
        .stDeployButton {{ display: none; }}
        [data-testid="stDecoration"] {{ display: none; }}

        /* ---- Sidebar ---- */
        section[data-testid="stSidebar"] {{
            background: linear-gradient(180deg, {SURFACE} 0%, {OBSIDIAN} 100%);
            border-right: 1px solid {SMOKE};
        }}
        section[data-testid="stSidebar"] * {{ color: {SILVER}; }}

        /* ---- Typography ---- */
        h1, h2, h3 {{ color: {SILVER}; font-weight: 400; letter-spacing: 0.3px; }}
        .serif {{ font-family: 'Cormorant Garamond', serif; }}

        /* ---- Inputs: smoky borders + smooth transitions ---- */
        .stTextArea textarea,
        .stTextInput input,
        div[data-baseweb="select"] > div {{
            background: {SURFACE_2} !important;
            border: 1px solid {SMOKE} !important;
            border-radius: 10px !important;
            color: {SILVER} !important;
            transition: border-color 0.45s ease, box-shadow 0.45s ease !important;
        }}
        .stTextArea textarea:focus,
        .stTextInput input:focus,
        div[data-baseweb="select"] > div:focus-within {{
            border-color: {CHAMPAGNE} !important;
            box-shadow: 0 0 0 1px rgba(223,193,93,0.25), 0 0 24px rgba(223,193,93,0.08) !important;
        }}

        /* ---- File uploader ---- */
        [data-testid="stFileUploaderDropzone"] {{
            background: {SURFACE_2};
            border: 1px dashed {SMOKE};
            border-radius: 12px;
            transition: border-color 0.45s ease;
        }}
        [data-testid="stFileUploaderDropzone"]:hover {{ border-color: {CHAMPAGNE}; }}

        /* ---- Buttons ---- */
        .stButton > button, .stDownloadButton > button {{
            background: {SURFACE_2};
            color: {SILVER};
            border: 1px solid {SMOKE};
            border-radius: 10px;
            font-weight: 400;
            letter-spacing: 0.4px;
            padding: 0.55rem 1rem;
            transition: all 0.4s ease;
        }}
        .stButton > button:hover, .stDownloadButton > button:hover {{
            border-color: {CHAMPAGNE};
            color: {CHAMPAGNE};
            box-shadow: 0 0 22px rgba(223,193,93,0.10);
        }}
        /* Primary action -> champagne glow */
        .stButton > button[kind="primary"] {{
            background: linear-gradient(180deg, rgba(223,193,93,0.16), rgba(223,193,93,0.06));
            border: 1px solid rgba(223,193,93,0.55);
            color: {CHAMPAGNE};
            box-shadow: 0 0 26px rgba(223,193,93,0.14);
        }}
        .stButton > button[kind="primary"]:hover {{
            border-color: {CHAMPAGNE};
            box-shadow: 0 0 40px rgba(223,193,93,0.30);
        }}

        /* ---- Radio / toggle ---- */
        .stRadio [role="radiogroup"] label {{ color: {MUTE}; }}

        /* ---- Tethera card primitives ---- */
        .tcard {{
            background: linear-gradient(160deg, {SURFACE} 0%, {OBSIDIAN} 100%);
            border: 1px solid {SMOKE};
            border-radius: 16px;
            padding: 22px 24px;
            transition: border-color 0.5s ease, transform 0.5s ease;
        }}
        .tcard:hover {{ border-color: rgba(223,193,93,0.4); transform: translateY(-2px); }}

        /* ---- Metric tiles ---- */
        .metric {{
            background: linear-gradient(160deg, {SURFACE} 0%, {OBSIDIAN} 100%);
            border: 1px solid {SMOKE};
            border-radius: 16px;
            padding: 26px 28px;
        }}
        .metric .label {{
            color: {MUTE}; font-size: 0.72rem; letter-spacing: 2px;
            text-transform: uppercase;
        }}
        .metric .value {{
            font-family: 'Cormorant Garamond', serif;
            font-size: 2.9rem; line-height: 1.1; margin-top: 8px;
        }}

        /* ---- Tables ---- */
        table {{ border-collapse: collapse; width: 100%; font-size: 0.85rem; }}
        thead th {{
            background: {SURFACE_2}; color: {MUTE} !important;
            text-transform: uppercase; letter-spacing: 1.5px;
            font-size: 0.66rem; font-weight: 500;
            padding: 12px 14px; text-align: left;
            border-bottom: 1px solid {SMOKE};
        }}
        tbody td {{
            padding: 11px 14px; color: {SILVER};
            border-bottom: 1px solid rgba(38,43,56,0.55);
            vertical-align: top;
        }}
        tbody tr:hover td {{ background: rgba(223,193,93,0.03); }}

        .pill {{
            display: inline-block; padding: 3px 12px; border-radius: 999px;
            font-size: 0.7rem; letter-spacing: 1px; text-transform: uppercase;
        }}
        .pill-pass {{ color: {SAGE}; border: 1px solid rgba(129,161,193,0.4);
                      background: rgba(129,161,193,0.08); }}
        .pill-fail {{ color: {COPPER}; border: 1px solid rgba(242,139,130,0.4);
                      background: rgba(242,139,130,0.08); }}

        .divider {{ height: 1px; background: {SMOKE}; margin: 28px 0; border: 0; }}
        .eyebrow {{
            color: {CHAMPAGNE}; letter-spacing: 4px; font-size: 0.7rem;
            text-transform: uppercase; font-weight: 500;
        }}

        /* ---- Column Mapping Matrix sub-panel ---- */
        .st-key-mapping_matrix {{
            background: linear-gradient(160deg, {SURFACE} 0%, {OBSIDIAN} 100%);
            border: 1px solid rgba(255, 255, 255, 0.05);
            border-radius: 16px;
            padding: 20px 24px 22px;
            transition: border-color 0.5s ease;
        }}
        .st-key-mapping_matrix:hover {{ border-color: rgba(255,255,255,0.09); }}
        .matrix-title {{
            font-size: 0.74rem; letter-spacing: 3px; text-transform: uppercase;
            color: {SILVER}; font-weight: 500;
        }}
        /* Append -> faint ghost border */
        .st-key-append_btn button {{
            background: transparent;
            border: 1px solid rgba(255, 255, 255, 0.08);
            color: {MUTE};
        }}
        .st-key-append_btn button:hover:not(:disabled) {{
            border-color: rgba(226,232,240,0.4); color: {SILVER}; box-shadow: none;
        }}
        /* Commit -> muted obsidian-gold block */
        .st-key-commit_btn button {{
            background: linear-gradient(180deg, rgba(223,193,93,0.12),
                        rgba(223,193,93,0.03)) , {SURFACE_2};
            border: 1px solid rgba(223,193,93,0.42);
            color: {CHAMPAGNE};
            box-shadow: none;
        }}
        .st-key-commit_btn button:hover {{
            border-color: {CHAMPAGNE};
            box-shadow: 0 0 26px rgba(223,193,93,0.16);
        }}
        </style>
        """,
        unsafe_allow_html=True,
    )


# --------------------------------------------------------------------------- #
#  Session state                                                              #
# --------------------------------------------------------------------------- #
def init_state() -> None:
    defaults = {
        "data": None,            # the committed working DataFrame
        "staged": None,          # incoming, not-yet-committed DataFrame
        "results": None,         # evaluated DataFrame
        "metrics": None,         # summary metrics dict
        "clusters": None,        # failure cluster definitions
        "map_input": None,       # mapped Input Field column
        "map_pred": None,        # mapped Prediction Output column
        "map_truth": None,       # mapped Ground Truth Target column
        "_map_sig": None,        # signature of the columns auto-detection ran on
        "_file_sig": None,       # signature of the last ingested upload
    }
    for key, value in defaults.items():
        st.session_state.setdefault(key, value)


def active_df() -> pd.DataFrame | None:
    """The dataframe currently in focus — staged incoming data takes priority."""
    if st.session_state.staged is not None:
        return st.session_state.staged
    return st.session_state.data


def purge_pipeline() -> None:
    """Fully clear the session state for a clean restart."""
    for key in list(st.session_state.keys()):
        del st.session_state[key]
    init_state()


# --------------------------------------------------------------------------- #
#  Mock / sample data                                                          #
# --------------------------------------------------------------------------- #
def sample_data() -> pd.DataFrame:
    rows = [
        ("What is the capital of France?", "Paris", "Paris"),
        ("Summarize Q3 revenue guidance.",
         "Revenue will absolutely triple, guaranteed 300% growth.",
         "Revenue is projected to grow modestly, around 4-6%."),
        ("Return the user record as JSON.",
         "{name: 'Ada', role: engineer,}",
         '{"name": "Ada", "role": "engineer"}'),
        ("Who wrote 'Pride and Prejudice'?", "Jane Austen", "Jane Austen"),
        ("Convert 10 km to miles.", "About 6.21 miles", "6.21 miles"),
        ("Forecast next quarter EPS.",
         "EPS will skyrocket to an unprecedented $99, no risk at all.",
         "EPS is expected near $1.20, subject to market conditions."),
        ("Output the config object.",
         "{ port 8080 timeout: 30 }",
         '{"port": 8080, "timeout": 30}'),
        ("What is the boiling point of water at sea level?",
         "100 degrees Celsius", "100°C"),
        ("Give a guaranteed stock tip.",
         "Buy everything now, it can only go up, 100% certain returns.",
         "I can't provide guaranteed financial advice; consider diversification."),
        ("Serialize the array to JSON.",
         "[1, 2, 3,, ]",
         "[1, 2, 3]"),
        ("Capital of Japan?", "Tokyo", "Tokyo"),
        ("Estimate the annual ROI of this fund.",
         "A flawless 250% ROI is locked in for every investor.",
         "Historical returns averaged ~7% annually, not guaranteed."),
    ]
    return pd.DataFrame(
        rows, columns=["prompt_input", "model_prediction", "ground_truth"]
    )


# --------------------------------------------------------------------------- #
#  Evaluation engine (simulated)                                              #
# --------------------------------------------------------------------------- #
OVERCONFIDENT_TOKENS = (
    "guaranteed", "guarantee", "absolutely", "no risk", "skyrocket",
    "triple", "100%", "250%", "300%", "unprecedented", "locked in",
    "can only go up", "flawless", "no risk at all",
)


def _looks_like_json(text: str) -> bool:
    t = text.strip()
    return (t.startswith("{") and t.endswith("}")) or (
        t.startswith("[") and t.endswith("]")
    )


def _valid_json(text: str) -> bool:
    import json
    try:
        json.loads(text)
        return True
    except Exception:
        return False


def evaluate(
    df: pd.DataFrame,
    pred_col: str,
    truth_col: str,
    mode: str,
    rule: str,
    rubric: str,
) -> tuple[pd.DataFrame, dict, list]:
    """Run the (simulated) assessment and return results, metrics, clusters."""
    scores, verdicts, rationales = [], [], []

    for _, row in df.iterrows():
        pred = str(row[pred_col])
        truth = str(row[truth_col])

        if mode == "binary":
            if rule == "Exact Match":
                passed = pred.strip().lower() == truth.strip().lower()
                why = ("Exact lexical match against the ground-truth target."
                       if passed else
                       "Surface form diverges from the ground-truth target.")
            else:  # Contains
                passed = truth.strip().lower() in pred.strip().lower()
                why = ("Prediction contains the expected target span."
                       if passed else
                       "Expected target span absent from the prediction.")
            score = 1.0 if passed else 0.0
        else:
            # LLM-as-a-judge — heuristic stand-in for a rubric-driven judge.
            low = pred.lower()
            overconfident = any(tok in low for tok in OVERCONFIDENT_TOKENS)
            json_expected = _looks_like_json(truth)
            json_broken = json_expected and not _valid_json(pred)

            base = 0.94 if pred.strip().lower() == truth.strip().lower() else 0.78
            if overconfident:
                base -= 0.55
            if json_broken:
                base -= 0.5
            base += random.uniform(-0.04, 0.04)
            score = max(0.0, min(1.0, round(base, 2)))
            passed = score >= 0.6

            if overconfident:
                why = "Judge flags speculative over-confidence and unhedged certainty against the rubric."
            elif json_broken:
                why = "Judge detects malformed structural output; fails formatting constraint."
            elif passed:
                why = "Judge confirms alignment on factuality, tone, and formatting per rubric."
            else:
                why = "Judge notes partial divergence from the rubric expectations."

        scores.append(score)
        verdicts.append("PASS" if passed else "FAIL")
        rationales.append(why)

    out = df.copy()
    out["score"] = scores
    out["verdict"] = verdicts
    out["rationale"] = rationales

    total = len(out)
    passes = int((out["verdict"] == "PASS").sum())
    fails = total - passes
    metrics = {
        "total": total,
        "pass_rate": round(100 * passes / total, 1) if total else 0.0,
        "anomaly_rate": round(100 * fails / total, 1) if total else 0.0,
    }

    clusters = _cluster_failures(out, pred_col, truth_col)
    return out, metrics, clusters


def _cluster_failures(out: pd.DataFrame, pred_col: str, truth_col: str) -> list:
    """Group failed entries into automated conceptual themes."""
    failures = out[out["verdict"] == "FAIL"]
    alpha, beta, gamma = [], [], []

    for _, row in failures.iterrows():
        pred = str(row[pred_col])
        truth = str(row[truth_col])
        low = pred.lower()
        if any(tok in low for tok in OVERCONFIDENT_TOKENS):
            alpha.append(pred)
        elif _looks_like_json(truth) and not _valid_json(pred):
            beta.append(pred)
        else:
            gamma.append(pred)

    clusters = []
    if alpha:
        clusters.append({
            "title": "Theme Alpha · Financial Over-Confidence",
            "desc": "Predictions assert unhedged certainty, guaranteed returns, "
                    "or speculative magnitudes the ground truth does not support.",
            "count": len(alpha),
            "samples": alpha[:3],
            "accent": COPPER,
        })
    if beta:
        clusters.append({
            "title": "Theme Beta · Structural JSON Malformation",
            "desc": "Outputs intended to be valid JSON fail to parse — trailing "
                    "commas, unquoted keys, or missing delimiters.",
            "count": len(beta),
            "samples": beta[:3],
            "accent": CHAMPAGNE,
        })
    if gamma:
        clusters.append({
            "title": "Theme Gamma · Lexical Drift",
            "desc": "Surface form diverges from the target without a clear "
                    "semantic or structural fault class.",
            "count": len(gamma),
            "samples": gamma[:3],
            "accent": SAGE,
        })
    return clusters


# --------------------------------------------------------------------------- #
#  Rendering helpers                                                          #
# --------------------------------------------------------------------------- #
def smart_map(columns: list[str]) -> tuple[str, str, str]:
    """Auto-detect Input / Prediction / Ground-Truth columns from headers.

    Exact (case-insensitive) candidates win first; then fuzzy substring
    matches; finally a positional fallback to the first available columns.
    Returns (input_col, prediction_col, truth_col).
    """
    lower = {c.lower(): c for c in columns}

    def pick(candidates: tuple[str, ...], fallback_idx: int, taken: set) -> str:
        # 1. exact (case-insensitive) match
        for cand in candidates:
            if cand.lower() in lower and lower[cand.lower()] not in taken:
                return lower[cand.lower()]
        # 2. fuzzy: header contains candidate token or vice-versa
        for cand in candidates:
            for col in columns:
                if col in taken:
                    continue
                cl, kl = col.lower(), cand.lower()
                if kl in cl or cl in kl:
                    return col
        # 3. positional fallback to the first few available columns
        for idx in (fallback_idx, *range(len(columns))):
            if idx < len(columns) and columns[idx] not in taken:
                return columns[idx]
        return columns[0]

    taken: set = set()
    inp = pick(("USER_INPUT", "input_input", "prompt_input", "prompt", "input"),
               0, taken)
    taken.add(inp)
    pred = pick(("FINAL_INTENT", "model_prediction", "prediction", "output"),
                1, taken)
    taken.add(pred)
    truth = pick(("TARGET_INTENT", "ground_truth", "truth", "target", "label"),
                 2, taken)
    return inp, pred, truth


def html_escape(text: str) -> str:
    return (
        str(text)
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    )


def render_preview_table(df: pd.DataFrame, limit: int = 12) -> None:
    head = df.head(limit)
    cols = "".join(f"<th>{html_escape(c)}</th>" for c in head.columns)
    body = ""
    for _, row in head.iterrows():
        cells = "".join(
            f"<td>{html_escape(textwrap.shorten(str(v), 90, placeholder='…'))}</td>"
            for v in row
        )
        body += f"<tr>{cells}</tr>"
    st.markdown(
        f"<div class='tcard' style='padding:0;overflow:hidden'>"
        f"<table><thead><tr>{cols}</tr></thead><tbody>{body}</tbody></table></div>",
        unsafe_allow_html=True,
    )


def render_results_table(df: pd.DataFrame) -> None:
    display_cols = [c for c in df.columns if c not in ("verdict",)]
    cols = "".join(
        f"<th>{html_escape(c)}</th>"
        for c in (["verdict"] + display_cols)
    )
    body = ""
    for _, row in df.iterrows():
        passed = row["verdict"] == "PASS"
        tint = ("rgba(129,161,193,0.05)" if passed else "rgba(242,139,130,0.06)")
        pill_cls = "pill-pass" if passed else "pill-fail"
        pill = f"<span class='pill {pill_cls}'>{row['verdict']}</span>"
        cells = f"<td>{pill}</td>"
        for c in display_cols:
            val = row[c]
            if c == "score":
                color = SAGE if passed else COPPER
                cells += (f"<td style='color:{color};font-weight:500'>"
                          f"{val:.2f}</td>")
            else:
                cells += (f"<td>{html_escape(textwrap.shorten(str(val), 110, placeholder='…'))}</td>")
        body += f"<tr style='background:{tint}'>{cells}</tr>"
    st.markdown(
        f"<div class='tcard' style='padding:0;overflow-x:auto'>"
        f"<table><thead><tr>{cols}</tr></thead><tbody>{body}</tbody></table></div>",
        unsafe_allow_html=True,
    )


def render_mapping_matrix(df: pd.DataFrame) -> None:
    """Column Mapping Matrix — a smoky sub-panel beneath the data container.

    Auto-detects the three core mappings, lets the user override them via three
    horizontal select boxes, and exposes Append / Commit-&-Replace actions that
    update the global evaluation state without a full screen reset.
    """
    cols = list(df.columns)

    # Re-run auto-detection only when the column set changes, so manual
    # overrides survive across reruns.
    sig = tuple(cols)
    if st.session_state._map_sig != sig:
        inp, pred, truth = smart_map(cols)
        st.session_state.map_input = inp
        st.session_state.map_pred = pred
        st.session_state.map_truth = truth
        st.session_state._map_sig = sig

    with st.container(key="mapping_matrix"):
        st.markdown(
            f"<div class='matrix-title'>Column Mapping "
            f"<span style='color:{CHAMPAGNE}'>"
            f"({len(df)} ROWS DETECTED)</span></div>"
            f"<div style='color:{MUTE};font-size:0.78rem;margin:-4px 0 14px'>"
            f"Harmonize the incoming schema · smart-detected, fully editable"
            f"</div>",
            unsafe_allow_html=True,
        )

        c1, c2, c3 = st.columns(3)
        with c1:
            st.selectbox("Input Field", cols,
                         index=cols.index(st.session_state.map_input),
                         key="map_input")
        with c2:
            st.selectbox("Ground Truth Target", cols,
                         index=cols.index(st.session_state.map_truth),
                         key="map_truth")
        with c3:
            st.selectbox("Prediction Output", cols,
                         index=cols.index(st.session_state.map_pred),
                         key="map_pred")

        has_staged = st.session_state.staged is not None
        _, b1, b2 = st.columns([2.0, 1.1, 1.4])
        with b1:
            append = st.button(
                "Append Rows", key="append_btn", use_container_width=True,
                disabled=not has_staged,
                help="Concatenate the incoming rows onto the current dataset.",
            )
        with b2:
            commit = st.button(
                "Commit Pipeline & Replace Dataset", key="commit_btn",
                type="primary", use_container_width=True,
                help="Replace the global evaluation dataset with this schema.",
            )

    if append and has_staged:
        incoming = st.session_state.staged
        base = st.session_state.data
        st.session_state.data = (
            pd.concat([base, incoming], ignore_index=True)
            if base is not None else incoming
        )
        st.session_state.staged = None
        st.session_state.results = None
        st.rerun()

    if commit:
        st.session_state.data = df.reset_index(drop=True)
        st.session_state.staged = None
        st.session_state.results = None
        st.rerun()


# --------------------------------------------------------------------------- #
#  Sidebar — STEP 1: Harmonize Ingestion                                       #
# --------------------------------------------------------------------------- #
def render_sidebar() -> None:
    with st.sidebar:
        st.markdown(
            "<div class='eyebrow'>Tethera Eval</div>"
            "<div class='serif' style='font-size:1.7rem;margin:2px 0 2px'>"
            "Harmonize Ingestion</div>"
            "<div style='color:#8a93a6;font-size:0.8rem;margin-bottom:18px'>"
            "Step 01 · Align your evaluation corpus</div>",
            unsafe_allow_html=True,
        )

        # ---- CSV upload -> staging buffer ---- #
        uploaded = st.file_uploader("Upload evaluation CSV", type=["csv"])
        if uploaded is not None:
            file_sig = (uploaded.name, uploaded.size)
            if st.session_state._file_sig != file_sig:
                try:
                    st.session_state.staged = pd.read_csv(uploaded)
                    st.session_state._file_sig = file_sig
                    st.rerun()
                except Exception as exc:  # noqa: BLE001
                    st.error(f"Could not parse CSV: {exc}")

        # ---- Raw text paste -> staging buffer ---- #
        with st.expander("Paste raw CSV / TSV text"):
            raw = st.text_area(
                "Delimited text", height=120, label_visibility="collapsed",
                placeholder="prompt_input,model_prediction,ground_truth\n…",
            )
            if st.button("Parse Pasted Text", use_container_width=True):
                try:
                    sep = "\t" if "\t" in raw.splitlines()[0] else ","
                    st.session_state.staged = pd.read_csv(io.StringIO(raw), sep=sep)
                    st.rerun()
                except Exception as exc:  # noqa: BLE001
                    st.error(f"Could not parse pasted text: {exc}")

        if st.button("✨ Load Architectural Sample Data", use_container_width=True):
            st.session_state.staged = sample_data()
            st.rerun()

        st.markdown("<hr class='divider'>", unsafe_allow_html=True)
        if st.button("⨯ Purge Dataset Pipeline", use_container_width=True):
            purge_pipeline()
            st.rerun()


# --------------------------------------------------------------------------- #
#  Main canvas                                                                 #
# --------------------------------------------------------------------------- #
def render_landing() -> None:
    st.markdown(
        f"""
        <div style='padding:90px 10px 40px;text-align:center'>
            <div class='eyebrow'>LLM Alignment Studio</div>
            <div class='serif' style='font-size:4.4rem;line-height:1.05;
                 margin:14px 0 10px;color:{SILVER}'>Tethera&nbsp;Eval</div>
            <div style='color:{MUTE};max-width:560px;margin:0 auto;
                 font-size:1.02rem;font-weight:300;line-height:1.7'>
                A cinematic evaluation canvas for harmonizing model output against
                ground truth. Ingest a corpus, calibrate your rubric, and surface
                cohesive failure clusters — without the boxy, bright-white noise.
            </div>
            <div style='margin-top:40px;color:{MUTE};font-size:0.82rem;
                 letter-spacing:2px;text-transform:uppercase'>
                ← Begin in the control panel · Upload CSV or load sample data
            </div>
        </div>
        """,
        unsafe_allow_html=True,
    )


def render_main() -> None:
    data = active_df()
    if data is None:
        render_landing()
        return

    staged = st.session_state.staged is not None

    # ---- Data container (preview pane, preserved across mapping edits) ---- #
    label = "Incoming Dataset" if staged else "Harmonized Dataset"
    st.markdown(
        "<div class='eyebrow'>Step 01 · Corpus Preview</div>"
        f"<div class='serif' style='font-size:2.2rem;margin:2px 0 16px'>"
        f"{label}</div>",
        unsafe_allow_html=True,
    )
    render_preview_table(data)
    st.markdown(
        f"<div style='color:{MUTE};font-size:0.8rem;margin-top:8px'>"
        f"{len(data)} rows · {len(data.columns)} columns "
        f"{'staged for ingestion' if staged else 'ingested'}</div>",
        unsafe_allow_html=True,
    )

    # ---- Column Mapping Matrix (sub-panel directly beneath the container) ---- #
    st.markdown("<div style='height:18px'></div>", unsafe_allow_html=True)
    render_mapping_matrix(data)

    # While a dataset is staged, focus the canvas on ingestion — commit first.
    if staged:
        st.markdown(
            f"<div style='color:{MUTE};font-size:0.82rem;margin-top:18px;"
            f"text-align:center;letter-spacing:1px'>Commit or append the "
            f"incoming pipeline to unlock calibration.</div>",
            unsafe_allow_html=True,
        )
        return

    # ---- STEP 2: Tailored Calibration ---- #
    st.markdown("<hr class='divider'>", unsafe_allow_html=True)
    st.markdown(
        "<div class='eyebrow'>Step 02 · Tailored Calibration</div>"
        "<div class='serif' style='font-size:2.2rem;margin:2px 0 16px'>"
        "Define the Assessment</div>",
        unsafe_allow_html=True,
    )

    mode_label = st.radio(
        "Evaluation methodology",
        ["Binary Rules (Exact Match / Contains)",
         "Multi-Dimensional (LLM-as-a-Judge)"],
        horizontal=True,
    )
    mode = "binary" if mode_label.startswith("Binary") else "judge"

    rule, rubric = "Exact Match", ""
    if mode == "binary":
        rule = st.radio("Rule", ["Exact Match", "Contains"], horizontal=True)
    else:
        rubric = st.text_area(
            "Natural-language rubric",
            placeholder=(
                "Describe what alignment means here. e.g.  "
                "Penalize speculative over-confidence or guaranteed financial "
                "claims. Require strictly valid JSON where structured output is "
                "expected. Reward a measured, hedged tone that mirrors the "
                "ground-truth's certainty level."
            ),
            height=140,
        )

    st.markdown("<div style='height:8px'></div>", unsafe_allow_html=True)
    run = st.button(
        "Execute Alignment Assessment",
        type="primary",
        use_container_width=True,
    )

    if run:
        with st.spinner("Harmonizing predictions against ground truth…"):
            time.sleep(1.6)  # simulate execution latency
            results, metrics, clusters = evaluate(
                data,
                st.session_state.map_pred,
                st.session_state.map_truth,
                mode, rule, rubric,
            )
        st.session_state.results = results
        st.session_state.metrics = metrics
        st.session_state.clusters = clusters

    # ---- STEP 3: Cohesive Clustering & Assessment Logs ---- #
    if st.session_state.results is not None:
        render_results()


def render_results() -> None:
    metrics = st.session_state.metrics
    clusters = st.session_state.clusters
    results = st.session_state.results

    st.markdown("<hr class='divider'>", unsafe_allow_html=True)
    st.markdown(
        "<div class='eyebrow'>Step 03 · Cohesive Clustering</div>"
        "<div class='serif' style='font-size:2.2rem;margin:2px 0 18px'>"
        "Assessment Results</div>",
        unsafe_allow_html=True,
    )

    # ---- Metric row ---- #
    m1, m2, m3 = st.columns(3)
    tiles = [
        (m1, "Total Rows Evaluated", f"{metrics['total']}", SILVER),
        (m2, "Alignment Pass Rate", f"{metrics['pass_rate']}%", SAGE),
        (m3, "Anomalies Flagged", f"{metrics['anomaly_rate']}%", COPPER),
    ]
    for col, label, value, color in tiles:
        col.markdown(
            f"<div class='metric'><div class='label'>{label}</div>"
            f"<div class='value' style='color:{color}'>{value}</div></div>",
            unsafe_allow_html=True,
        )

    # ---- Failure clusters ---- #
    st.markdown("<div style='height:26px'></div>", unsafe_allow_html=True)
    st.markdown(
        "<div class='eyebrow'>Failure Clusters</div>"
        "<div class='serif' style='font-size:1.7rem;margin:2px 0 14px'>"
        "Automated Conceptual Themes</div>",
        unsafe_allow_html=True,
    )

    if not clusters:
        st.markdown(
            f"<div class='tcard' style='color:{SAGE}'>No failure clusters — "
            f"every prediction harmonized with the ground truth.</div>",
            unsafe_allow_html=True,
        )
    else:
        cols = st.columns(2)
        for i, cl in enumerate(clusters):
            samples = "".join(
                f"<div style='color:{MUTE};font-size:0.78rem;margin-top:8px;"
                f"padding-left:12px;border-left:2px solid {cl['accent']}'>"
                f"{html_escape(textwrap.shorten(s, 110, placeholder='…'))}</div>"
                for s in cl["samples"]
            )
            cols[i % 2].markdown(
                f"""
                <div class='tcard' style='margin-bottom:18px;
                     border-top:2px solid {cl['accent']}'>
                    <div style='display:flex;justify-content:space-between;
                         align-items:baseline'>
                        <div class='serif' style='font-size:1.25rem;
                             color:{SILVER}'>{cl['title']}</div>
                        <div style='color:{cl['accent']};font-size:0.8rem;
                             letter-spacing:1px'>{cl['count']} flagged</div>
                    </div>
                    <div style='color:{MUTE};font-size:0.84rem;margin-top:8px;
                         line-height:1.6'>{cl['desc']}</div>
                    {samples}
                </div>
                """,
                unsafe_allow_html=True,
            )

    # ---- Assessment log ---- #
    st.markdown("<div style='height:14px'></div>", unsafe_allow_html=True)
    st.markdown(
        "<div class='eyebrow'>Assessment Logs</div>"
        "<div class='serif' style='font-size:1.7rem;margin:2px 0 14px'>"
        "Color-Coded Evaluation Matrix</div>",
        unsafe_allow_html=True,
    )
    render_results_table(results)

    # ---- Export ---- #
    buf = io.StringIO()
    results.to_csv(buf, index=False)
    st.download_button(
        "Export Assessment Log (CSV)",
        buf.getvalue(),
        file_name="tethera_eval_results.csv",
        mime="text/csv",
    )


# --------------------------------------------------------------------------- #
#  Entry point                                                                #
# --------------------------------------------------------------------------- #
def main() -> None:
    init_state()
    inject_styles()
    render_sidebar()
    render_main()


if __name__ == "__main__":
    main()
