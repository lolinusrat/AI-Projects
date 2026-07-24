#!/usr/bin/env bash
# Phase 4 — deploy vLLM for ONE model, benchmark it, then tear it down.
# Guarantees only one vLLM container runs at a time (never concurrent models).
#
# Usage:
#   ./run_vllm.sh qwen            # single model
#   ./run_vllm.sh qwen llama mistral   # sequential (still one at a time)
#   ./run_vllm.sh                 # no args = all three, in order
#
# Gated models (llama, mistral) require:  export HF_TOKEN=hf_xxxxx
# Frozen vLLM config (matches the brief): dtype auto, util 0.80, max-model-len 4096.
set -uo pipefail
cd "$HOME/vllm-benchmark" 2>/dev/null || { echo "run setup_vllm.sh first"; exit 1; }

run_one() {
  local key="$1" HF NAME LABEL CSV
  case "$key" in
    qwen)    HF=Qwen/Qwen2.5-7B-Instruct;              NAME=qwen25-vllm;   LABEL=Qwen2.5-7B;  CSV=benchmark_qwen25_7b.csv ;;
    llama)   HF=meta-llama/Meta-Llama-3.1-8B-Instruct; NAME=llama31-vllm;  LABEL=Llama-3.1-8B; CSV=benchmark_llama31_8b.csv ;;
    mistral) HF=mistralai/Mistral-7B-Instruct-v0.3;    NAME=mistral7b-vllm; LABEL=Mistral-7B;  CSV=benchmark_mistral7b.csv ;;
    *) echo "unknown model '$key' (use: qwen | llama | mistral)"; return 1 ;;
  esac

  # Only Llama-3.1 is gated on Hugging Face; Qwen2.5 and Mistral-7B-v0.3 are public.
  if [ "$key" = "llama" ] && [ -z "${HF_TOKEN:-}" ]; then
    echo ">>> SKIP $LABEL — gated model (Llama). Run: export HF_TOKEN=hf_xxxxx  then retry."; return 0
  fi

  # Is this model already in the HF cache? (for the deployment-readiness cache label)
  local CACHE_DIR="$HOME/.cache/huggingface/hub/models--${HF//\//--}"
  local CACHED="no"; [ -d "$CACHE_DIR" ] && CACHED="yes"

  echo; echo ">>> [$LABEL] deploying vLLM ($HF)  [weights cached: $CACHED]"
  docker rm -f vllm >/dev/null 2>&1 || true
  local START; START=$(date +%s)
  docker run -d --name vllm --gpus all --ipc=host -p 8000:8000 \
    -v "$HOME/.cache/huggingface:/root/.cache/huggingface" \
    -e HF_TOKEN="${HF_TOKEN:-}" \
    vllm/vllm-openai:latest \
    --model "$HF" --served-model-name "$NAME" \
    --dtype auto --max-model-len 4096 --gpu-memory-utilization 0.80 >/dev/null

  echo ">>> [$LABEL] waiting for server to become healthy..."
  local ready=0 i
  for i in $(seq 1 240); do
    if curl -sf http://localhost:8000/v1/models >/dev/null 2>&1; then ready=1; break; fi
    if ! docker ps --format '{{.Names}}' | grep -q '^vllm$'; then
      echo ">>> [$LABEL] container exited early. Last logs:"; docker logs vllm 2>&1 | tail -40
      return 1
    fi
    sleep 2
  done
  if [ "$ready" -ne 1 ]; then
    echo ">>> [$LABEL] server did not become healthy in time. Logs:"; docker logs vllm 2>&1 | tail -40
    docker rm -f vllm >/dev/null 2>&1 || true; return 1
  fi

  # "First deployment readiness time": container start -> /v1/models healthy,
  # INCLUDING uncached model download on first use (the vLLM image is pre-pulled
  # in setup, so image download is excluded). Cache state recorded alongside.
  local COLD=$(( $(date +%s) - START ))
  echo ">>> [$LABEL] healthy. deployment_readiness_s=$COLD (weights cached: $CACHED)"
  echo "$LABEL deployment_readiness_s=$COLD cached=$CACHED" >> cold_start.txt
  # vLLM version from the image label (the image ships python3, not python)
  docker image inspect vllm/vllm-openai:latest \
    --format '{{index .Config.Labels "ai.vllm.image.tag"}}' | tee vllm_version.txt
  curl -s http://localhost:8000/v1/models | python3 -m json.tool || true

  echo ">>> [$LABEL] running benchmark (frozen Phase 2 methodology)"
  if python3 benchmark.py \
      --model-name "$NAME" --model-label "$LABEL" \
      --csv "$CSV" --gpu "NVIDIA L4" --cold-start-s "$COLD" --cached "$CACHED"; then
    echo ">>> [$LABEL] benchmark completed successfully."
  else
    local status=$?
    echo ">>> [$LABEL] benchmark FAILED with exit code $status."
    docker logs vllm 2>&1 | tail -80 > "vllm_${key}_failure.log"
    docker rm -f vllm >/dev/null 2>&1 || true
    return "$status"
  fi

  docker rm -f vllm >/dev/null 2>&1 || true
  echo ">>> [$LABEL] done; container removed."
}

MODELS=("$@"); [ $# -eq 0 ] && MODELS=(qwen llama mistral)
for m in "${MODELS[@]}"; do run_one "$m" || echo ">>> [$m] FAILED (continuing)"; done

echo; echo "All requested models processed. Evidence in $HOME/vllm-benchmark:"
ls -1 *.csv *.txt 2>/dev/null
echo "Send me: nvidia_smi.txt, system_info.txt, docker_version.txt, vllm_version.txt, benchmark_*.csv, combined_results.csv"
