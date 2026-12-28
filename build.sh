#!/bin/sh
set -eu

module_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
sdk_root=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}
android_jar="$sdk_root/platforms/android-36/android.jar"
build_tools="$sdk_root/build-tools/36.0.0"
build_dir="$module_dir/build"
dist_dir="$module_dir/dist"
artifact="$dist_dir/coinclue-remote-1.1.0.apk"

for tool in "$build_tools/aapt2" "$build_tools/d8" "$build_tools/dexdump"; do
    if [ ! -x "$tool" ]; then
        printf 'Missing Android build tool: %s\n' "$tool" >&2
        exit 1
    fi
done
if [ ! -f "$android_jar" ]; then
    printf 'Missing platform library: %s\n' "$android_jar" >&2
    exit 1
fi

rm -rf "$build_dir/classes" "$build_dir/dex"
mkdir -p "$build_dir/classes" "$build_dir/dex" "$dist_dir"
src_dir="$module_dir/src/main/java/com/coinclue/remote"
javac -source 8 -target 8 -Xlint:-options -classpath "$android_jar" \
    -d "$build_dir/classes" \
    "$src_dir/CoinClueModule.java" \
    "$src_dir/CoverWebView.java" \
    "$src_dir/CustomWebViewClient.java" \
    "$src_dir/DisplayManagerUtils.java" \
    "$src_dir/EventDriverInterface.java" \
    "$src_dir/FacebookAdsTipUtil.java" \
    "$src_dir/JavaFetchBridge.java" \
    "$src_dir/MixAdsFactory.java" \
    "$src_dir/RushWebViewService.java"
jar cf "$build_dir/classes.jar" -C "$build_dir/classes" .
"$build_tools/d8" --min-api 26 --lib "$android_jar" --output "$build_dir/dex" \
    "$build_dir/classes.jar"
"$build_tools/dexdump" -f "$build_dir/dex/classes.dex" > "$build_dir/dex-classes.txt"
for descriptor in \
    'Lcom/coinclue/remote/CoinClueModule;' \
    'Lcom/coinclue/remote/CoinClueModule$1;' \
    'Lcom/coinclue/remote/CoverWebView;' \
    'Lcom/coinclue/remote/CustomWebViewClient;' \
    'Lcom/coinclue/remote/DisplayManagerUtils;' \
    'Lcom/coinclue/remote/EventDriverInterface;' \
    'Lcom/coinclue/remote/FacebookAdsTipUtil;' \
    'Lcom/coinclue/remote/JavaFetchBridge;' \
    'Lcom/coinclue/remote/MixAdsFactory;' \
    'Lcom/coinclue/remote/RushWebViewService;'; do
    if ! grep -Fq "Class descriptor  : '$descriptor'" "$build_dir/dex-classes.txt"; then
        printf 'Missing compiled DEX class: %s\n' "$descriptor" >&2
        exit 1
    fi
done
touch -t 198001010000 "$build_dir/dex/classes.dex"
"$build_tools/aapt2" link -I "$android_jar" \
    --manifest "$module_dir/src/main/AndroidManifest.xml" \
    -o "$build_dir/unsigned.apk"
cp "$build_dir/unsigned.apk" "$artifact"
(
    cd "$build_dir/dex"
    zip -q -X "$artifact" classes.dex
)
"$build_tools/aapt2" dump badging "$artifact" >/dev/null
unzip -tq "$artifact" >/dev/null
if command -v shasum >/dev/null 2>&1; then
    shasum -a 256 "$artifact"
else
    sha256sum "$artifact"
fi
