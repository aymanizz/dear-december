#!/bin/bash
# Rasterize the approved SVG illustrations once, to identical offline assets on both platforms.
# Requires rsvg-convert, Netpbm and the libjpeg cjpeg utility.
set -euo pipefail
cd "$(dirname "$0")/../.."
android=android/app/src/main/res/drawable-nodpi
for file in shared/landscapes/*.svg; do
  slug=$(basename "$file" .svg | sed -E 's/^[0-9]+-//;s/-/_/g')
  key="scene_$slug"
  catalog="ios/Images.xcassets/$key.imageset"
  mkdir -p "$catalog"
  rsvg-convert -w 1520 -h 840 "$file" | pngtopnm | cjpeg -quality 91 -optimize -sample 1x1 -outfile "$android/$key.jpg"
  cp "$android/$key.jpg" "$catalog/$key.jpg"
  printf '{"images":[{"filename":"%s.jpg","idiom":"universal","scale":"1x"}],"info":{"author":"xcode","version":1}}\n' "$key" >"$catalog/Contents.json"
done
