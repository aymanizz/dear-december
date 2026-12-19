#!/bin/sh
# Render with librsvg on macOS. Inline the app art so the SVG renderer needs no external file access.
set -eu
cd "$(dirname "$0")"
{
  sed '/<image /,$d' feature.svg
  echo '<svg x="207" width="905" height="500" viewBox="0 0 380 210">'
  sed '1d' ../shared/landscapes/05-mountain-journey-morning.svg
  echo '<rect width="1024" height="500" fill="url(#paper)"/>'
  sed 's/<svg /<svg x="84" y="94" height="46" /;s/width="80"/width="57"/' ../shared/envelope.svg
  sed -n '/<g font-family/,$p' feature.svg
} | rsvg-convert -b '#fbf7e8' -o play/feature.png
sips -z 512 512 ../ios/Images.xcassets/AppIcon.appiconset/AppIcon.png --out play/icon.png
