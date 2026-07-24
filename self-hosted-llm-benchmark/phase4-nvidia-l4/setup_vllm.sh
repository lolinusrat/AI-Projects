#!/usr/bin/env bash
# Phase 4 — Step 1: verify the L4 environment and install the client dependency.
# Safe to re-run. Saves nvidia_smi.txt, docker_version.txt, system_info.txt.
set -uo pipefail

RAW="https://raw.githubusercontent.com/lolinusrat/AI-Projects/eval-harness-triage-optimization/self-hosted-llm-benchmark/phase4-nvidia-l4"

echo "== workspace =="
mkdir -p "$HOME/vllm-benchmark" && cd "$HOME/vllm-benchmark" || exit 1

# self-bootstrap: fetch benchmark.py / requirements.txt if not already here
[ -f benchmark.py ]     || curl -fsSL -o benchmark.py     "$RAW/benchmark.py"
[ -f requirements.txt ] || curl -fsSL -o requirements.txt "$RAW/requirements.txt"
[ -f run_vllm.sh ]      || { curl -fsSL -o run_vllm.sh "$RAW/run_vllm.sh"; chmod +x run_vllm.sh; }

echo "== python deps (httpx) =="
python3 -m pip install --quiet -r requirements.txt && echo "  httpx installed"

echo "== GPU =="
if ! command -v nvidia-smi >/dev/null 2>&1; then
  echo "ERROR: nvidia-smi not found — are you on the L4 instance?" >&2; exit 1
fi
nvidia-smi | tee nvidia_smi.txt

echo "== Docker =="
docker --version | tee docker_version.txt
echo "== Docker can see the GPU? =="
docker run --rm --gpus all nvidia/cuda:12.4.1-base-ubuntu22.04 nvidia-smi \
  | grep -E "Driver Version|CUDA Version" || echo "  (GPU check ran; see above)"

echo "== pre-pull vLLM image (keeps image download OUT of deployment-readiness timing) =="
docker pull vllm/vllm-openai:latest
echo "== record exact image digest for reproducibility =="
docker image inspect vllm/vllm-openai:latest \
  --format '{{index .RepoDigests 0}}' | tee vllm_image_digest.txt

echo "== system_info.txt =="
{
  echo "== uname =="; uname -a
  echo "== gpu =="; nvidia-smi --query-gpu=name,memory.total,driver_version --format=csv
  echo "== cuda =="; (nvcc --version 2>/dev/null || echo "nvcc not present; CUDA from nvidia-smi above")
  echo "== docker =="; docker --version
} | tee system_info.txt

echo
echo "Environment OK. Next:  ./run_vllm.sh qwen   (then llama, then mistral)"
echo "Gated models (llama, mistral) need:  export HF_TOKEN=hf_xxxxx"
