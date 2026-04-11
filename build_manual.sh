#!/bin/bash
set -e

# Build configuration
ANDROID_HOME="${ANDROID_HOME:-/home/lxr2/Android/Sdk}"
BUILD_TOOLS="$ANDROID_HOME/build-tools/34.0.0"
PLATFORM="$ANDROID_HOME/platforms/android-34/android.jar"
PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
SRC_DIR="$PROJECT_DIR/src/main/java"
RES_DIR="$PROJECT_DIR/src/main/res"
MANIFEST="$PROJECT_DIR/src/main/AndroidManifest.xml"
BUILD_DIR="$PROJECT_DIR/build_tmp"
OUTPUT_APK="$PROJECT_DIR/clipper.apk"

# Tools
AAPT2="$BUILD_TOOLS/aapt2"
D8="$BUILD_TOOLS/d8"
ZIPALIGN="$BUILD_TOOLS/zipalign"
APKSIGNER="$BUILD_TOOLS/apksigner"

echo "=== Building Clipper APK ==="
echo "Build tools: $BUILD_TOOLS"
echo "Platform: $PLATFORM"

# Clean
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/compiled_res" "$BUILD_DIR/classes" "$BUILD_DIR/gen"

# Step 1: Compile resources
echo ">>> Compiling resources..."
$AAPT2 compile --dir "$RES_DIR" -o "$BUILD_DIR/compiled_res/"

# Step 2: Link resources (generates R.java and base APK)
echo ">>> Linking resources..."
$AAPT2 link \
    -o "$BUILD_DIR/base.apk" \
    --manifest "$MANIFEST" \
    -I "$PLATFORM" \
    --java "$BUILD_DIR/gen" \
    --auto-add-overlay \
    "$BUILD_DIR/compiled_res/"*.flat

# Step 3: Compile Java
echo ">>> Compiling Java..."
find "$SRC_DIR" -name "*.java" > "$BUILD_DIR/sources.txt"
find "$BUILD_DIR/gen" -name "*.java" >> "$BUILD_DIR/sources.txt"
javac \
    -source 1.8 -target 1.8 \
    -classpath "$PLATFORM" \
    -d "$BUILD_DIR/classes" \
    @"$BUILD_DIR/sources.txt"

# Step 4: Convert to DEX
echo ">>> Creating DEX..."
$D8 \
    --lib "$PLATFORM" \
    --output "$BUILD_DIR" \
    $(find "$BUILD_DIR/classes" -name "*.class")

# Step 5: Add DEX to APK
echo ">>> Packaging APK..."
cp "$BUILD_DIR/base.apk" "$BUILD_DIR/unsigned.apk"
cd "$BUILD_DIR"
zip -j unsigned.apk classes.dex
cd "$PROJECT_DIR"

# Step 6: Zipalign
echo ">>> Aligning APK..."
$ZIPALIGN -f 4 "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/aligned.apk"

# Step 7: Sign APK (debug key)
echo ">>> Signing APK..."
DEBUG_KEYSTORE="$HOME/.android/debug.keystore"
if [ ! -f "$DEBUG_KEYSTORE" ]; then
    echo "Creating debug keystore..."
    keytool -genkey -v -keystore "$DEBUG_KEYSTORE" \
        -storepass android -alias androiddebugkey -keypass android \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US"
fi

$APKSIGNER sign \
    --ks "$DEBUG_KEYSTORE" \
    --ks-pass pass:android \
    --ks-key-alias androiddebugkey \
    --key-pass pass:android \
    --out "$OUTPUT_APK" \
    "$BUILD_DIR/aligned.apk"

echo ">>> APK built: $OUTPUT_APK"

# Clean up
rm -rf "$BUILD_DIR"
echo "=== Done ==="
