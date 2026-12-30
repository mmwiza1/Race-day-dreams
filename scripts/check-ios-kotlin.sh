#!/usr/bin/env bash
# Type-checks the shared code and its tests for the iPhone on Linux, before any Mac is used.
#
# It finds: calls that exist only on the JVM or Android, missing or different `actual` parts, wrong types, and test
# code that no longer matches the app, in commonMain, iosMain, commonTest and iosTest of all four shared modules.
# It cannot find: anything in AppleSqliteDatabase.kt (its SQLite binding needs Apple's files, so a stand-in is used),
# any Swift, linking, packaging, or how anything behaves. No test runs here. The Mac jobs stay necessary.
set -euo pipefail
cd "$(dirname "$0")/.."
version=2.4.21
compiler_sha256=4935d8c8da90a2d2a8ff51da7d2c264c0d6026e1d35a8f169e218d9209965678
plugin_sha256=634f5c17bed5854548208f2901071f2ead5993ffad25b34fea1668ee9e314b53
grep -q "org.jetbrains.kotlin.multiplatform' version '$version'" build.gradle ||
    { echo "The Kotlin version changed: update the version and both checksums in $0" >&2; exit 1; }
# The interface code can fill the compiler's default space for compiled code, which stops it with a virtual machine error.
export JAVA_OPTS="${JAVA_OPTS:-} -XX:ReservedCodeCacheSize=512M"
store="${RDD_KONAN_DIR:-$HOME/.konan}"
home="$store/kotlin-native-prebuilt-linux-x86_64-$version"
plugin="$store/kotlin-compose-compiler-plugin-embeddable-$version.jar"
fetch() { # file in the store, checksum, address under org/jetbrains/kotlin
    curl -fsSL --retry 5 --retry-delay 5 -o "$1.part" "https://repo1.maven.org/maven2/org/jetbrains/kotlin/$3" ||
        curl -fsSL --retry 5 --retry-delay 5 -o "$1.part" "https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/$3"
    echo "$2  $1.part" | sha256sum -c - >/dev/null
    mv "$1.part" "$1"
}
mkdir -p "$store"
if [ ! -x "$home/bin/kotlinc-native" ]; then
    fetch "$store/compiler.tar.gz" "$compiler_sha256" \
        "kotlin-native-prebuilt/$version/kotlin-native-prebuilt-$version-linux-x86_64.tar.gz"
    tar -xzf "$store/compiler.tar.gz" -C "$store"
    rm -f "$store/compiler.tar.gz"
fi
[ -s "$plugin" ] || fetch "$plugin" "$plugin_sha256" \
    "kotlin-compose-compiler-plugin-embeddable/$version/kotlin-compose-compiler-plugin-embeddable-$version.jar"
out=build/ios-linux-check
rm -rf "$out"; mkdir -p "$out/stand-in"
mkdir "$out/libraries"
IOS_LIBRARY_LIST="$PWD/$out/libraries" ./gradlew --quiet --init-script scripts/ios-linux-libraries.gradle \
    :sharedHealth:listIosLibraries :sharedUi:listIosLibraries
# Each library once: the version the app's own screens resolve to, plus what only the health tests need.
awk -F/ '{ key = $(NF-4) "/" $(NF-3) } FNR == NR { seen[key] = 1; print; next } !(key in seen)' \
    "$out/libraries/sharedUi.txt" "$out/libraries/sharedHealth.txt" > "$out/libraries.txt"
grep -q coroutines-test "$out/libraries.txt"
cat > "$out/stand-in/AppleSqliteDatabase.kt" <<'KT'
package org.racedaydreams.storage

class AppleSqliteDatabase(path: String) : SqlDatabase by (null as SqlDatabase)
KT

libraries=()
while read -r library; do [ -z "$library" ] || libraries+=(-l "$library"); done < "$out/libraries.txt"
compose=(-Xplugin="$plugin")

compile() { # name, extra arguments..., -- source folders
    local name=$1; shift
    local arguments=() common=() files=() folder
    while [ "$1" != -- ]; do arguments+=("$1"); shift; done; shift
    for folder in "$@"; do
        [ -d "$folder" ] || continue
        while read -r file; do
            files+=("$file")
            case "$folder" in */common*) common+=("$file") ;; esac
        done < <(find "$folder" -name '*.kt' ! -path '*/iosMain/*/AppleSqliteDatabase.kt' | sort)
    done
    [ "${#files[@]}" -gt 0 ] || { echo "no sources for $name" >&2; return 1; }
    printf '%s\n' "${arguments[@]}" "${files[@]}" > "$out/$name.arguments"
    local started=$SECONDS
    if ! "$home/bin/kotlinc-native" -target ios_simulator_arm64 -p library -nopack -module-name "$name" \
        -Xexpect-actual-classes -Xmulti-platform -Xcommon-sources="$(IFS=,; echo "${common[*]}")" \
        "${libraries[@]}" "@$out/$name.arguments" -o "$out/$name" > "$out/$name.log" 2>&1; then
        grep -E '(^|: )(error|exception):' "$out/$name.log" || tail -40 "$out/$name.log"
        echo "IOS_KOTLIN_CHECK $name: does not compile for iPhone" >&2
        return 1
    fi
    echo "IOS_KOTLIN_CHECK $name: ${#files[@]} files, $((SECONDS - started)) s"
}
D=(-l "$out/sharedDomain") H=(-l "$out/sharedHealth") S=(-l "$out/sharedStorage") U=(-l "$out/sharedUi")
tests() { # module, extra arguments
    local module=$1; shift
    compile "$module-tests" "$@" -friend-modules "$out/$module" -- "$module/src/commonTest" "$module/src/iosTest"
}
compile sharedDomain -- sharedDomain/src/commonMain sharedDomain/src/iosMain
compile sharedHealth "${D[@]}" -- sharedHealth/src/commonMain sharedHealth/src/iosMain
compile sharedStorage "${D[@]}" -- sharedStorage/src/commonMain sharedStorage/src/iosMain "$out/stand-in"
# Two at a time: a runner has four cores and 16 GB.
failed=0
tests sharedDomain "${D[@]}" & domain=$!
screens=1
compile sharedUi "${D[@]}" "${H[@]}" "${S[@]}" "${compose[@]}" -- sharedUi/src/commonMain sharedUi/src/iosMain || { screens=0; failed=1; }
wait "$domain" || failed=1
tests sharedStorage "${D[@]}" "${H[@]}" "${S[@]}" & storage=$!
tests sharedHealth "${D[@]}" "${H[@]}" || failed=1
[ "$screens" = 0 ] || tests sharedUi "${D[@]}" "${H[@]}" "${S[@]}" "${U[@]}" "${compose[@]}" || failed=1
wait "$storage" || failed=1
exit "$failed"
