"""Drive the running Streamlit app with Playwright and capture tab screenshots.

Prereqs: app running at http://localhost:8501, `uv run playwright install chromium`.
Outputs PNGs into ./screenshots/.
"""

from __future__ import annotations

import re
import time
from pathlib import Path

from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parent.parent
CSV = ROOT / "transactions.csv"
OUT = ROOT / "screenshots"
OUT.mkdir(exist_ok=True)
URL = "http://localhost:8501"


def shot(page, name: str) -> None:
    path = OUT / name
    page.screenshot(path=str(path), full_page=True)
    print(f"  saved {name}")


def click_tab(page, label_regex: str) -> None:
    page.get_by_role("tab", name=re.compile(label_regex)).click()
    page.wait_for_timeout(800)


def main() -> None:
    with sync_playwright() as p:
        browser = p.chromium.launch()
        page = browser.new_page(viewport={"width": 1440, "height": 1000})
        print("Opening app…")
        page.goto(URL, wait_until="networkidle", timeout=60000)
        page.wait_for_timeout(1500)

        # --- Tab 1: upload the CSV ---
        print("Tab 1: uploading CSV…")
        page.set_input_files('input[type="file"]', str(CSV))
        # Wait for the parsed-transactions table to render.
        try:
            page.get_by_text("Parsed transactions").wait_for(timeout=20000)
        except Exception:
            page.wait_for_timeout(4000)
        page.wait_for_timeout(1500)
        shot(page, "01_data_upload.png")

        # --- Tab 2: Portfolio View (waits on live prices + AI summary) ---
        print("Tab 2: portfolio view…")
        click_tab(page, r"Portfolio View")
        page.wait_for_timeout(2000)
        try:
            page.get_by_text("AI Portfolio Health").wait_for(timeout=25000)
        except Exception:
            pass
        page.wait_for_timeout(6000)  # let the Groq summary finish
        shot(page, "02_portfolio_view.png")

        # --- Tab 3: Historical Performance ---
        print("Tab 3: historical performance…")
        click_tab(page, r"Historical Performance")
        page.wait_for_timeout(3500)
        shot(page, "03_historical_performance.png")

        # --- Tab 4: AI Analyst — trigger a chat answer ---
        print("Tab 4: AI analyst…")
        click_tab(page, r"AI Analyst")
        page.wait_for_timeout(2500)
        try:
            page.get_by_role("button", name=re.compile("Summarize my historical")).click()
            # Wait for the streamed assistant message to settle.
            page.wait_for_timeout(9000)
        except Exception as exc:
            print("  (could not trigger chat suggestion:", exc, ")")
            page.wait_for_timeout(2000)
        shot(page, "04_ai_analyst.png")

        browser.close()
    print(f"\nDone. Screenshots in {OUT}")


if __name__ == "__main__":
    main()
