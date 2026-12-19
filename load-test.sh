#!/usr/bin/env bash
# =============================================================================
# load-test.sh — Concurrent load test for the ShobhitGPT chat endpoint
#
# Usage:
#   chmod +x load-test.sh
#   ./load-test.sh <JWT_TOKEN>
#
# Sends 20 concurrent POST requests to /api/chat.
# Expects a mix of 200 OK (within rate limit) and 429 Too Many Requests.
# =============================================================================

set -euo pipefail

# ── Validate arguments ────────────────────────────────────────────────────────
if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <JWT_TOKEN>"
  echo "Example: $0 eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
  exit 1
fi

JWT_TOKEN="$1"
BASE_URL="http://localhost:8080"
ENDPOINT="${BASE_URL}/api/chat"
PAYLOAD='{"message": "Hello, this is a load test."}'
CONCURRENT_REQUESTS=20

echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "  ShobhitGPT Load Test"
echo "  Target   : ${ENDPOINT}"
echo "  Requests : ${CONCURRENT_REQUESTS} concurrent"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

# ── Track all background PIDs so we can wait for them ────────────────────────
declare -a PIDS=()

# Ensure all background jobs are waited on even if the script is interrupted
trap 'echo ""; echo "Interrupted — waiting for in-flight requests..."; wait "${PIDS[@]}" 2>/dev/null; exit 1' INT TERM

# ── Shared counters via temp files (bash doesn't share vars across subshells) ─
TMPDIR_RESULTS="$(mktemp -d)"
trap 'rm -rf "${TMPDIR_RESULTS}"' EXIT

# ── Fire all requests concurrently ───────────────────────────────────────────
for i in $(seq 1 "${CONCURRENT_REQUESTS}"); do
  (
    HTTP_STATUS=$(curl --silent --output /dev/null \
      --write-out "%{http_code}" \
      --max-time 30 \
      --request POST "${ENDPOINT}" \
      --header "Content-Type: application/json" \
      --header "Authorization: Bearer ${JWT_TOKEN}" \
      --data "${PAYLOAD}" \
    )

    # Colour-code the output: green for 2xx, yellow for 429, red for others
    if [[ "${HTTP_STATUS}" == 2* ]]; then
      printf "\033[0;32m  [Request %02d] HTTP %s — OK (within rate limit)\033[0m\n" "${i}" "${HTTP_STATUS}"
      echo "OK" > "${TMPDIR_RESULTS}/req_${i}"
    elif [[ "${HTTP_STATUS}" == "429" ]]; then
      printf "\033[0;33m  [Request %02d] HTTP %s — Rate limited (expected under load)\033[0m\n" "${i}" "${HTTP_STATUS}"
      echo "RATE_LIMITED" > "${TMPDIR_RESULTS}/req_${i}"
    else
      printf "\033[0;31m  [Request %02d] HTTP %s — Unexpected error\033[0m\n" "${i}" "${HTTP_STATUS}"
      echo "ERROR" > "${TMPDIR_RESULTS}/req_${i}"
    fi
  ) &
  PIDS+=($!)
done

# ── Wait for every background job to finish ───────────────────────────────────
echo ""
echo "  Waiting for all ${CONCURRENT_REQUESTS} requests to complete..."
wait "${PIDS[@]}"

# ── Summarise results ─────────────────────────────────────────────────────────
OK_COUNT=0
RATE_COUNT=0
ERR_COUNT=0

for result_file in "${TMPDIR_RESULTS}"/req_*; do
  [[ -f "${result_file}" ]] || continue
  content="$(cat "${result_file}")"
  case "${content}" in
    OK)           OK_COUNT=$(( OK_COUNT + 1 ))   ;;
    RATE_LIMITED) RATE_COUNT=$(( RATE_COUNT + 1 )) ;;
    ERROR)        ERR_COUNT=$(( ERR_COUNT + 1 ))  ;;
  esac
done

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "  Results Summary"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
printf "  \033[0;32m✔  200 OK           : %d\033[0m\n" "${OK_COUNT}"
printf "  \033[0;33m⚡ 429 Rate Limited : %d\033[0m\n" "${RATE_COUNT}"
printf "  \033[0;31m✗  Other Errors     : %d\033[0m\n" "${ERR_COUNT}"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

# Exit with non-zero if there were unexpected errors (not rate limits)
if [[ "${ERR_COUNT}" -gt 0 ]]; then
  echo "  WARNING: ${ERR_COUNT} request(s) returned unexpected errors."
  exit 1
fi

echo "  Load test complete."
exit 0
