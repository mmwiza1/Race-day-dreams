#!/usr/bin/env bash
# Fetch the CC0 MakeHuman assets used by the exercise illustration renderer.
# Development only: nothing here is shipped in the app. Files are fetched at a
# pinned commit and verified by SHA-256; the licence file is checked too.
#
#   scripts/exercise_art3d/fetch_assets.sh DEST_DIR
#   export MH_DATA=DEST_DIR/makehuman/data
set -euo pipefail
DEST="${1:?usage: fetch_assets.sh DEST_DIR}"
COMMIT=a8bc2d54ff0ac92e78ff71431b1023eda42bf482
REPO=https://github.com/makehumancommunity/makehuman.git

FILES=(
  "f6089cba01cb570a24712b41ab8a586ccd3cc5ef53dc266ca50b95c288956d2c LICENSE.ASSETS.md"
  "8e761e6624b8f54536409135d1636da63b32486a90d4897f84e121d144f6fb4c makehuman/data/3dobjs/base.obj"
  "99f179bce0aa850b45d4191a1d0d234c5851f881c057439470ded3bddf729a24 makehuman/data/rigs/default.mhskel"
  "0f3641d651ae3d00ad6b4ccee43142edb109d3bd909d27d9e4139ef1beed8625 makehuman/data/rigs/default_weights.mhw"
  "da2493215b708a344c33dc72f2a9a5b8fa985dcc5a70ad3b208995cf871da8e1 makehuman/data/eyes/high-poly/high-poly.obj"
  "4659691c7295ad6206c78b003e5fd0e5f91dcd53032fa914a229bb48cabe424b makehuman/data/eyes/materials/brown_eye.png"
  "118379f6e8ba9266247fdb8788a20e1df40a239f97ced0b9905bcbcc74f6e820 makehuman/data/targets/macrodetails/caucasian-female-young.target"
  "4ba5396ddabda448ece15650a566fbebfbb10239256ccb201e8f883429e12249 makehuman/data/targets/macrodetails/universal-female-young-averagemuscle-averageweight.target"
  "2e56b09b44a8497b927585447fdaac5ea7293521d1f3a3df1059495873c53f4e makehuman/data/targets/macrodetails/universal-female-young-maxmuscle-averageweight.target"
  "e53a4afc87ac2703460a59e8290b1111478aeee5c02ece6735328c1f8c62eb63 makehuman/data/targets/macrodetails/universal-female-young-averagemuscle-minweight.target"
  "0a3bd099b7a88150d56d68b69c07d3d3538cb57279e0e775d13f19d3dc3e339d makehuman/data/targets/macrodetails/proportions/female-young-averagemuscle-averageweight-idealproportions.target"
  "3baacc70187410ebba2b62c56a53775266ab859b7844d47e658d36ee78493621 makehuman/data/targets/macrodetails/height/female-young-averagemuscle-averageweight-maxheight.target"
  "65e4ca16353f6c0e23b420cf5d9b31d8993943b76e6cd3a6961943371dd6bc2f makehuman/data/targets/breast/female-young-averagemuscle-averageweight-mincup-averagefirmness.target"
)

mkdir -p "$DEST"
cd "$DEST"
if [ ! -d .git ]; then
  git init -q
  git remote add origin "$REPO"
fi
git sparse-checkout init --no-cone
printf '/%s\n' "${FILES[@]#* }" > .git/info/sparse-checkout
git fetch -q --depth 1 --filter=blob:none origin "$COMMIT"
git checkout -q FETCH_HEAD
for entry in "${FILES[@]}"; do
  echo "$entry" | sed 's/ /  /' | sha256sum -c --quiet -
done
grep -q "CC0 1.0 Universal" LICENSE.ASSETS.md
echo "MakeHuman CC0 assets verified at $COMMIT"
echo "export MH_DATA=$PWD/makehuman/data"
