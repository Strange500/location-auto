#!/usr/bin/env bash
# Depuis front/, valider la spécification exposée par le back démarré.
set -euo pipefail
document=$(mktemp --suffix=.yaml)
trap 'rm -f "$document"' EXIT
curl --fail --silent --show-error "${API_URL:-http://localhost:3000}/v3/api-docs.yaml" -o "$document"
redocly lint "$document"
