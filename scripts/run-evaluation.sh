#!/bin/sh
# Runs the academic experiment against a running backend. Usage: scripts/run-evaluation.sh [repeats] [modes-json]
# Static-only needs no API key. AI/hybrid need GEMINI_API_KEY on the server and send dataset sources to the provider.
set -e
BASE="${BACKEND_URL:-http://localhost:8080}"
REPEATS="${1:-1}"
MODES="${2:-[\"STATIC_ONLY\",\"AI_ONLY\",\"HYBRID\"]}"
CONSENT="${AI_CONSENT:-false}"   # set AI_CONSENT=true to allow sending the dataset to the AI provider
curl -fsS -X POST "$BASE/api/v1/evaluation/experiments" -H 'Content-Type: application/json' \
  -d "{\"name\":\"cli-$(date +%Y%m%d-%H%M)\",\"repeats\":$REPEATS,\"modes\":$MODES,\"externalAiConsent\":$CONSENT}"
echo; echo "Started. Poll: curl $BASE/api/v1/evaluation/status ; results: $BASE/api/v1/evaluation/experiments (or the Evaluation page)."
