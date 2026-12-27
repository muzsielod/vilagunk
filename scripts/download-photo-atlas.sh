#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ATLAS="$ROOT/app/src/main/assets/atlas"

download() {
  local url="$1"
  local destination="$2"
  mkdir -p "$(dirname "$destination")"
  curl --fail --location --retry 3 --retry-delay 2 "$url" --output "$destination"
  test -s "$destination"
  file --mime-type "$destination" | grep -q 'image/jpeg'
}

download "https://upload.wikimedia.org/wikipedia/commons/6/65/Ladybug_on_a_leaf_in_the_garden.jpg" "$ATLAS/ladybug/full.jpg"
download "https://upload.wikimedia.org/wikipedia/commons/c/ce/Close-up_of_Ladybird.jpg" "$ATLAS/ladybug/elytra_macro.jpg"
download "https://upload.wikimedia.org/wikipedia/commons/f/fc/Elytra_%28x400%29.jpg" "$ATLAS/ladybug/elytra_sem.jpg"
download "https://upload.wikimedia.org/wikipedia/commons/9/9d/Js_sideview_4.JPG" "$ATLAS/dog/full.jpg"
download "https://upload.wikimedia.org/wikipedia/commons/c/ca/Child_photographer_%28Unsplash%29.jpg" "$ATLAS/girl/full.jpg"
download "https://upload.wikimedia.org/wikipedia/commons/a/a1/Skin_section.jpg" "$ATLAS/girl/skin_tissue.jpg"
download "https://upload.wikimedia.org/wikipedia/commons/8/86/Param%C3%A9cium_caud%C3%A1tum.jpg" "$ATLAS/paramecium/full.jpg"

echo "Photo atlas ready:"
find "$ATLAS" -type f -printf '%P (%k KB)\n' | sort
