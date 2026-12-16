#!/bin/bash
# Construit le front en un seul fichier HTML et l'installe comme page d'accueil du back.
# À lancer depuis front/ : pnpm run publier
set -e
if [[ ${1:-} != --schema-versionne ]]; then
  pnpm run api:exporter
fi
pnpm exec tsc -b
rm -rf dist bundle.html
pnpm exec parcel build index.html --dist-dir dist --no-source-maps
pnpm exec html-inline dist/index.html > bundle.html
mkdir -p ../src/main/resources/static
cp bundle.html ../src/main/resources/static/index.html
echo "Front publié dans src/main/resources/static/index.html ($(du -h bundle.html | cut -f1))"
