#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C.UTF-8

[ -d fabric/1.21.8/src/main/java/dev/emberclient/fabric/modules ] || { echo "wrong dir"; exit 1; }
F=fabric/1.21.8/src/main/java/dev/emberclient/fabric
MODS=$F/modules

# ---------------------------------------------------------------- 1. jdk 21
echo "> toolchain"
JAVA21=""
for candidate in /usr/lib/jvm/java-21-openjdk-amd64 /usr/lib/jvm/java-21-openjdk /usr/lib/jvm/temurin-21-jdk-amd64; do
  [ -x "$candidate/bin/javac" ] && JAVA21="$candidate" && break
done

if [ -z "$JAVA21" ]; then
  echo "  no jdk 21 found, provisioning temurin"
  ARCH=$(uname -m); case "$ARCH" in x86_64) A=x64;; aarch64) A=aarch64;; *) A=x64;; esac
  DEST="$HOME/.ember-jdk"
  rm -rf "$DEST"; mkdir -p "$DEST"
  curl -sSL "https://api.adoptium.net/v3/binary/latest/21/ga/linux/${A}/jdk/hotspot/normal/eclipse?project=jdk" \
    | tar xz -C "$DEST" --strip-components=1
  JAVA21="$DEST"
fi

export JAVA_HOME="$JAVA21"
export PATH="$JAVA_HOME/bin:$PATH"
echo "  using $JAVA_HOME"
java -version 2>&1 | head -1

# ---------------------------------------------------------------- 2. wrapper
echo "> gradle wrapper"
if [ ! -x ./gradlew ] || ! grep -q "8.14" gradle/wrapper/gradle-wrapper.properties 2>/dev/null; then
  TMP=$(mktemp -d)
  curl -sSLo "$TMP/gradle.zip" "https://services.gradle.org/distributions/gradle-8.14-bin.zip"
  unzip -q "$TMP/gradle.zip" -d "$TMP"
  "$TMP/gradle-8.14/bin/gradle" wrapper --gradle-version 8.14 --distribution-type bin >/dev/null
  rm -rf "$TMP"
  chmod +x ./gradlew
fi

cat > build.sh <<'SH'
#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C.UTF-8
for candidate in /usr/lib/jvm/java-21-openjdk-amd64 /usr/lib/jvm/java-21-openjdk "$HOME/.ember-jdk"; do
  if [ -x "$candidate/bin/javac" ]; then export JAVA_HOME="$candidate"; export PATH="$JAVA_HOME/bin:$PATH"; break; fi
done
[ -n "${JAVA_HOME:-}" ] || { echo "no jdk 21 available"; exit 1; }
exec ./gradlew "$@"
SH
chmod +x build.sh

# ---------------------------------------------------------------- 3. repair ids
echo "> repairing module ids"
REPAIRED=0
for file in "$MODS"/*.java; do
  id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$file" | head -1)
  [ -n "$id" ] || continue
  ascii=$(printf '%s' "$id" | tr 'аеорсхуАЕОРСХУ' 'aeopcxyAEOPCXY')
  [ "$id" = "$ascii" ] && continue
  sed -i "s/super(\"$id\"/super(\"$ascii\"/" "$file"
  cls=$(basename "$file" .java)
  newcls="$(printf '%s' "${ascii:0:1}" | tr 'a-z' 'A-Z')${ascii:1}Module"
  if [ "$cls" != "$newcls" ]; then
    sed -i "s/class $cls /class $newcls /; s/public $cls(/public $newcls(/" "$file"
    mv "$file" "$MODS/$newcls.java"
  fi
  echo "  $id -> $ascii"
  REPAIRED=$((REPAIRED+1))
done
[ "$REPAIRED" -eq 0 ] && echo "  none needed"

# ---------------------------------------------------------------- 4. registry from disk
echo "> regenerating registry from disk"
{
  echo "package dev.emberclient.fabric;"
  echo
  echo "import dev.emberclient.core.module.ModuleRegistry;"
  echo "import dev.emberclient.fabric.modules.*;"
  echo
  echo "public final class EmberModules {"
  echo "    public static final ModuleRegistry REGISTRY = new ModuleRegistry();"
  echo "    public static AnticheatProfile currentProfile = AnticheatProfile.VANILLA;"
  echo
  for file in "$MODS"/*.java; do
    cls=$(basename "$file" .java)
    [ "$cls" = "WorldRenderable" ] && continue
    id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$file" | head -1)
    [ -n "$id" ] || continue
    echo "    public static final $cls ${id^^} = new $cls();"
  done
  echo
  echo "    public static void registerAll() {"
  for file in "$MODS"/*.java; do
    cls=$(basename "$file" .java)
    [ "$cls" = "WorldRenderable" ] && continue
    id=$(sed -n 's/.*super("\([^"]*\)".*/\1/p' "$file" | head -1)
    [ -n "$id" ] || continue
    echo "        REGISTRY.register(${id^^});"
  done
  echo "    }"
  echo "}"
} > "$F/EmberModules.java"

COUNT=$(ls -1 "$MODS"/*.java | grep -v WorldRenderable | wc -l)
echo "  $COUNT modules registered"

git add -A >/dev/null 2>&1 || true
git commit -q -m "fix(build): provision jdk 21, repair ids, rebuild registry" >/dev/null 2>&1 || true

# ---------------------------------------------------------------- 5. build
echo
echo "> building with $JAVA_HOME"
if ./build.sh :fabric-1_21_8:build --console=plain 2>&1 | tail -40; then
  echo
  echo "BUILD OK -> fabric/1.21.8/build/libs/"
  ls -1 fabric/1.21.8/build/libs/*.jar 2>/dev/null || true
else
  echo
  echo "BUILD FAILED — paste the error above."
fi
