#!/usr/bin/env bash
# Depuis front/, exporter le document de l'instance Spring Boot démarrée.
set -euo pipefail
sortie=$(mktemp ../openapi.yaml.XXXXXX)
trap 'rm -f "$sortie"' EXIT
curl --fail --silent --show-error "${API_URL:-http://localhost:3000}/v3/api-docs.yaml" -o "$sortie"
openapi-typescript "$sortie" -o src/api/schema.d.ts
mv "$sortie" ../openapi.yaml
