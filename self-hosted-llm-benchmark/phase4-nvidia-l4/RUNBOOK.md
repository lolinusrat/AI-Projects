# Phase 4 Runbook — NVIDIA L4 + vLLM (run on the Brev instance)

Copy-paste, **one model at a time** (never two vLLM containers at once). The
methodology is frozen to match Phase 2 — do not change prompts/token limits.

Models (served sequentially):
| # | HF model | served-name | CSV |
|---|---|---|---|
| 1 | `meta-llama/Meta-Llama-3.1-8B-Instruct` | `llama31-vllm` | `benchmark_llama31_8b.csv` |
| 2 | `Qwen/Qwen2.5-7B-Instruct` | `qwen25-vllm` | `benchmark_qwen25_7b.csv` |
| 3 | `mistralai/Mistral-7B-Instruct-v0.3` | `mistral7b-vllm` | `benchmark_mistral7b.csv` |

> Llama-3.1 and Mistral are gated on Hugging Face. Either accept the licenses and
> `export HF_TOKEN=hf_xxx` before deploying, or tell me and we can swap in an
> ungated mirror. Qwen2.5 is ungated.

---

## Step 0 — workspace + fetch the benchmark script

```bash
mkdir -p ~/vllm-benchmark && cd ~/vllm-benchmark
# pull the frozen-methodology benchmark script from the repo
curl -fsSL -o benchmark.py \
  https://raw.githubusercontent.com/lolinusrat/AI-Projects/eval-harness-triage-optimization/self-hosted-llm-benchmark/phase4-nvidia-l4/benchmark.py
python3 -m pip install --quiet httpx
```

## Step 1 — verify environment  → saves `nvidia_smi.txt`, `system_info.txt`

```bash
cd ~/vllm-benchmark
nvidia-smi | tee nvidia_smi.txt
docker --version | tee docker_version.txt
docker run --rm --gpus all nvidia/cuda:12.4.1-base-ubuntu22.04 nvidia-smi | tail -n +1
{ echo "== uname =="; uname -a
  echo "== nvidia-smi (short) =="; nvidia-smi --query-gpu=name,memory.total,driver_version --format=csv
  echo "== cuda (nvcc) =="; (nvcc --version 2>/dev/null || echo "nvcc not present; driver CUDA below")
  echo "== docker =="; docker --version
} | tee system_info.txt
```
Record: **GPU model, VRAM, driver version, CUDA version** (from `nvidia_smi.txt`).

## Step 2 — deploy vLLM (per model)  → verify, then benchmark

Set the model you're on (example = Qwen, the ungated one — start here):

```bash
HF=Qwen/Qwen2.5-7B-Instruct ; NAME=qwen25-vllm ; CSV=benchmark_qwen25_7b.csv
# (Llama:  HF=meta-llama/Meta-Llama-3.1-8B-Instruct ; NAME=llama31-vllm ; CSV=benchmark_llama31_8b.csv)
# (Mistral: HF=mistralai/Mistral-7B-Instruct-v0.3   ; NAME=mistral7b-vllm ; CSV=benchmark_mistral7b.csv)
```

Launch (frozen config: dtype auto, util 0.80, max-model-len 4096; time the cold start):

```bash
START=$(date +%s)
docker run -d --name vllm --gpus all --ipc=host -p 8000:8000 \
  -v "$HOME/.cache/huggingface:/root/.cache/huggingface" \
  -e HF_TOKEN=${HF_TOKEN:-} \
  vllm/vllm-openai:latest \
  --model "$HF" --served-model-name "$NAME" \
  --dtype auto --max-model-len 4096 --gpu-memory-utilization 0.80

# wait until healthy, then compute cold-start seconds (container start -> model ready)
until curl -sf http://localhost:8000/v1/models >/dev/null 2>&1; do sleep 2; done
COLD=$(( $(date +%s) - START )); echo "cold_start_s=$COLD"
docker exec vllm python -c "import vllm; print('vllm', vllm.__version__)" | tee vllm_version.txt
curl -s http://localhost:8000/v1/models | python3 -m json.tool
```

## Step 3 — run the benchmark (frozen Phase 2 methodology)

```bash
python3 benchmark.py --model-name "$NAME" --model-label "${NAME%-vllm}" \
  --csv "$CSV" --gpu "NVIDIA L4" --cold-start-s "$COLD"
```

This runs: cold request → warm-up → latency (3 prompts × 3 reps, 512 tok) →
concurrency (1/2/4/8, 256 tok), sampling `nvidia-smi` throughout, and writes
`$CSV` + appends to `combined_results.csv`.

## Step 4 — tear down this model, move to the next

```bash
docker rm -f vllm            # stop+remove the container (model unloaded)
```
Then repeat Steps 2–4 with the next model's `HF/NAME/CSV`. **Do Qwen, then Llama,
then Mistral.** Only one container runs at a time.

## Step 5 — collect evidence, then paste back to me

```bash
docker images | tee docker_images.txt
ls -la ~/vllm-benchmark
echo '--- combined_results.csv ---'; cat combined_results.csv
```

Send me the contents of:
`nvidia_smi.txt`, `system_info.txt`, `docker_version.txt`, `vllm_version.txt`,
and the four CSVs (`benchmark_*.csv`, `combined_results.csv`).

I will then build **doc 04** (whitepaper `.docx` + `.pdf`) using your measured L4
numbers alongside the already-measured Apple-Silicon (MLX + Ollama) results.

> Do **not** delete the Brev instance yet — stop the vLLM container only. We tear
> down the VM after doc 04 is finalized and you approve.
