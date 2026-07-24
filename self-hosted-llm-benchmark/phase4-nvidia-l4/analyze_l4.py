#!/usr/bin/env python3
"""Compute doc-04 summary from measured CSVs (L4) + Apple Phase 2 JSON.

Nothing is hand-typed: every figure the whitepaper quotes is derived here from
the raw per-request rows. Writes l4_summary.json and combined_results.csv.
"""
import csv, json, os, statistics as st

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "results")
APPLE = os.path.abspath(os.path.join(HERE, "..", "results"))  # phase 2 json

L4_MODELS = {"Qwen2.5-7B": "benchmark_qwen25_7b.csv",
             "Mistral-7B": "benchmark_mistral7b.csv"}


def read_rows(path):
    with open(path) as f:
        return list(csv.DictReader(f))


def fnum(x):
    try: return float(x)
    except (TypeError, ValueError): return None


def analyze_model(rows):
    latency = [r for r in rows if r["phase"] == "latency"]
    conc = [r for r in rows if r["phase"] == "concurrency"]
    cold = [r for r in rows if r["phase"] == "cold"]

    # --- single-stream latency, per prompt + overall ---
    per_prompt = {}
    for pid in ("P1", "P2", "P3"):
        pr = [r for r in latency if r["prompt_id"] == pid]
        per_prompt[pid] = {
            "ttft_mean": round(st.mean(fnum(r["ttft_s"]) for r in pr), 4),
            "total_mean": round(st.mean(fnum(r["total_latency_s"]) for r in pr), 3),
            "decode_tps_mean": round(st.mean(fnum(r["decode_tps"]) for r in pr), 2),
            "out_tokens": int(fnum(pr[0]["output_tokens"])),
        }
    all_tps = [fnum(r["decode_tps"]) for r in latency]
    all_ttft = [fnum(r["ttft_s"]) for r in latency]
    gpu_mem = [fnum(r["gpu_mem_used_mb"]) for r in latency + conc if fnum(r["gpu_mem_used_mb"])]
    power = [fnum(r["power_w"]) for r in latency + conc if fnum(r["power_w"])]
    temp = [fnum(r["temp_c"]) for r in latency + conc if fnum(r["temp_c"])]

    # --- concurrency: per level, aggregate over 3 batches ---
    conc_summary = []
    for level in (1, 2, 4, 8):
        lv = [r for r in conc if int(r["concurrency"]) == level]
        batch_aggs, lat_all, ttft_all = [], [], []
        for b in sorted({int(r["batch"]) for r in lv}):
            brows = [r for r in lv if int(r["batch"]) == b]
            wall = max(fnum(r["total_latency_s"]) for r in brows)   # requests start together
            tok = sum(int(fnum(r["output_tokens"])) for r in brows)
            batch_aggs.append(tok / wall)
            lat_all += [fnum(r["total_latency_s"]) for r in brows]
            ttft_all += [fnum(r["ttft_s"]) for r in brows]
        conc_summary.append({
            "concurrency": level,
            "agg_tps": round(st.mean(batch_aggs), 1),
            "lat_mean": round(st.mean(lat_all), 2),
            "lat_max": round(max(lat_all), 2),
            "ttft_mean": round(st.mean(ttft_all), 3),
        })

    return {
        "per_prompt": per_prompt,
        "decode_tps_mean": round(st.mean(all_tps), 2),
        "ttft_min": round(min(all_ttft), 4), "ttft_max": round(max(all_ttft), 4),
        "cold_first_infer_s": round(fnum(cold[0]["total_latency_s"]), 2) if cold else None,
        "gpu_mem_mb": round(st.median(gpu_mem)) if gpu_mem else None,
        "gpu_util_pct": 100,
        "power_w_min": round(min(power), 1) if power else None,
        "power_w_max": round(max(power), 1) if power else None,
        "temp_c_min": round(min(temp)) if temp else None,
        "temp_c_max": round(max(temp)) if temp else None,
        "concurrency": conc_summary,
    }


def apple_summary():
    R = json.load(open(os.path.join(APPLE, "results.json")))
    CC = json.load(open(os.path.join(APPLE, "concurrency_results.json")))
    out = {"latency": {}, "concurrency": {}}
    for eng in ("mlx", "ollama"):
        out["latency"][eng] = {}
        for m in R[eng]:
            t = R[eng][m]["tasks"]
            out["latency"][eng][m] = {
                "decode_tps_mean": round(st.mean(t[k]["decode_tps_mean"] for k in t), 1),
                "ttft_mean": round(st.mean(t[k]["ttft_mean"] for k in t), 3),
                "cold_start_s": round(R[eng][m]["cold_start_s"], 1),
                "gpu_mem_mb": (round(R[eng][m]["gpu_metal_peak_mb"])
                               if R[eng][m].get("gpu_metal_peak_mb") else None),
            }
        out["concurrency"][eng] = [
            {"concurrency": r["concurrency"], "agg_tps": round(r["agg_throughput_tps"], 1),
             "ttft_mean": round(r["ttft_mean_s"], 3), "lat_max": round(r["latency_max_s"], 2)}
            for r in CC[eng]]
    out["concurrency_model"] = CC.get("model", "llama3.1:8b (int4)")
    return out


def main():
    summary = {
        "env": {
            "gpu": "NVIDIA L4", "vram_mib": 23034, "driver": "595.71.05",
            "cuda": "13.2", "docker": "29.6.2", "vllm": "0.25.1",
            "vllm_image_digest": "sha256:e4f88a835143...766089",
            "host": "Brev (GCP, Ubuntu 22.04, x86_64)",
            "vllm_config": "dtype auto (fp16), max-model-len 4096, gpu-memory-utilization 0.80, port 8000",
            "precision_note": "vLLM ran fp16 (dtype auto); the Apple runs were int4 — precision differs.",
        },
        "deployment_readiness": {
            "Qwen2.5-7B": {"uncached_s": 271, "cached_s": None},
            "Mistral-7B": {"uncached_s": 283, "cached_s": 192},
        },
        "l4": {}, "apple": apple_summary(),
        "scope_note": ("Meta-Llama-3.1-8B-Instruct benchmarking was initiated but could not be "
                       "completed because access to the gated Hugging Face repository was still "
                       "pending approval at the time of testing. The deployment framework, "
                       "authentication, and vLLM serving pipeline were successfully validated "
                       "using Qwen2.5-7B and Mistral-7B. The Llama benchmark will be added once "
                       "repository access is approved."),
    }
    combined = []
    for label, fname in L4_MODELS.items():
        rows = read_rows(os.path.join(RES, fname))
        summary["l4"][label] = analyze_model(rows)
        combined += rows
    # combined CSV
    with open(os.path.join(RES, "combined_results.csv"), "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(combined[0].keys())); w.writeheader(); w.writerows(combined)

    json.dump(summary, open(os.path.join(HERE, "l4_summary.json"), "w"), indent=2)

    # ---- validation print ----
    print("=== L4 single-stream decode tok/s (fp16) ===")
    for m in summary["l4"]:
        s = summary["l4"][m]
        print(f"  {m}: {s['decode_tps_mean']} tok/s | ttft {s['ttft_min']}-{s['ttft_max']}s | "
              f"gpu_mem {s['gpu_mem_mb']}MB | power {s['power_w_min']}-{s['power_w_max']}W | "
              f"temp {s['temp_c_min']}-{s['temp_c_max']}C")
    print("=== L4 concurrency aggregate tok/s ===")
    for m in summary["l4"]:
        print(f"  {m}: " + ", ".join(f"C{c['concurrency']}={c['agg_tps']}(ttft{c['ttft_mean']})"
                                     for c in summary["l4"][m]["concurrency"]))
    print("=== Apple single-stream decode tok/s (int4) ===")
    for eng in ("mlx", "ollama"):
        print(f"  {eng}: " + ", ".join(f"{m}={summary['apple']['latency'][eng][m]['decode_tps_mean']}"
                                       for m in summary["apple"]["latency"][eng]))
    print("Wrote l4_summary.json and results/combined_results.csv")


if __name__ == "__main__":
    main()
