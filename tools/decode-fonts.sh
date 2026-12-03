#!/bin/sh
# Decode the base64-encoded fonts into app/src/main/res/font/.
# Fonts are stored encoded under tools/fonts/ because GitHub's file API
# only accepts text files. Run once after cloning; the GitHub Actions
# workflow runs this automatically before building.
set -e
cd "$(dirname "$0")/.."
mkdir -p app/src/main/res/font
for f in tools/fonts/*.ttf.b64; do
  out="app/src/main/res/font/$(basename "$f" .b64)"
  base64 -d "$f" > "$out"
done
echo "Fonts decoded into app/src/main/res/font/"
