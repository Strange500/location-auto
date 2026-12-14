#!/usr/bin/env bash
# Depuis front/, générer les types TypeScript depuis le back démarré.
set -euo pipefail
document=$(mktemp)
schema=$(mktemp src/api/schema.d.ts.XXXXXX)
trap 'rm -f "$document" "$schema"' EXIT
curl --fail --silent --show-error "${API_URL:-http://localhost:3000}/v3/api-docs.yaml" -o "$document"
openapi-typescript "$document" -o "$schema"
mv "$schema" src/api/schema.d.ts
