#!/bin/bash
# Construit le front en un seul fichier HTML et l'installe comme page d'accueil du back.
# À lancer depuis front/ : pnpm run publier
set -e
pnpm run api:exporter
pnpm exec tsc -b
rm -rf dist bundle.html
pnpm exec parcel build index.html --dist-dir dist --no-source-maps
pnpm exec html-inline dist/index.html > bundle.html
cp bundle.html ../src/main/resources/static/index.html
echo "Front publié dans src/main/resources/static/index.html ($(du -h bundle.html | cut -f1))"
