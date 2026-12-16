#!/bin/sh
set -eu
destination="${TARGET_BUILD_DIR}/${PLUGINS_FOLDER_PATH}/TrainingWidget.appex"
if [ "${RDD_WIDGETS_ENABLED:-NO}" != YES ]; then
    # Clear this build product if the same output directory previously hosted the optional variant.
    if [ -d "$destination" ]; then rm -rf "$destination"; fi
    exit 0
fi

source="${BUILT_PRODUCTS_DIR}/TrainingWidget.appex"
if [ ! -d "$source" ]; then
    echo "error: Build the TrainingWidget target into this build directory before enabling widgets."
    exit 1
fi
for key in CFBundleShortVersionString CFBundleVersion; do
    expected=$(/usr/libexec/PlistBuddy -c "Print :$key" "${SRCROOT}/Info.plist")
    actual=$(/usr/libexec/PlistBuddy -c "Print :$key" "$source/Info.plist")
    if [ "$expected" != "$actual" ]; then
        echo "error: TrainingWidget $key must match the host ($expected)."
        exit 1
    fi
done
mkdir -p "$(dirname "$destination")"
ditto "$source" "$destination"
