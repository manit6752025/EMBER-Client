#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C.UTF-8

[ -d fabric/1.21.8 ] || { echo "wrong dir"; exit 1; }

for c in /usr/lib/jvm/java-21-openjdk-amd64 "$HOME/.ember-jdk"; do
  [ -x "$c/bin/javac" ] && export JAVA_HOME="$c" && export PATH="$JAVA_HOME/bin:$PATH" && break
done
[ -n "${JAVA_HOME:-}" ] || { echo "no jdk 21 available"; exit 1; }
echo "JAVA_HOME=$JAVA_HOME"

# kill any daemon started on the wrong jvm/gradle version
./gradlew --stop >/dev/null 2>&1 || true
rm -rf .gradle/4.4.1

# recreate wrapper if missing or pinned wrong
NEED=0
[ -x ./gradlew ] || NEED=1
grep -q "gradle-9.8.0" gradle/wrapper/gradle-wrapper.properties 2>/dev/null || NEED=1

if [ "$NEED" -eq 1 ]; then
  echo "regenerating wrapper at 9.8.0"
  rm -rf gradle/wrapper gradlew gradlew.bat
  TMP=$(mktemp -d)
  curl -sSLo "$TMP/g.zip" "https://services.gradle.org/distributions/gradle-9.8.0-bin.zip"
  unzip -q "$TMP/g.zip" -d "$TMP"
  "$TMP/gradle-9.8.0/bin/gradle" wrapper --gradle-version 9.8.0 --distribution-type bin \
    -Pfabric_target=1.21.8 --console=plain -q >/dev/null
  rm -rf "$TMP"
  chmod +x ./gradlew
fi

# build.sh guard
cat > build.sh <<'SH'
#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C.UTF-8
for c in /usr/lib/jvm/java-21-openjdk-amd64 "$HOME/.ember-jdk"; do
  [ -x "$c/bin/javac" ] && export JAVA_HOME="$c" && export PATH="$JAVA_HOME/bin:$PATH" && break
done
[ -n "${JAVA_HOME:-}" ] || { echo "no jdk 21"; exit 1; }
exec ./gradlew -Pfabric_target=1.21.8 "$@"
SH
chmod +x build.sh

echo "wrapper: $(grep distributionUrl gradle/wrapper/gradle-wrapper.properties)"
echo "gradle:  $(./gradlew --version 2>/dev/null | grep -m1 Gradle)"

echo
echo "> building"
if ./build.sh :fabric-1_21_8:build --console=plain 2>&1 | tail -40; then
  echo; echo "BUILD OK"; ls -1 fabric/1.21.8/build/libs/*.jar 2>/dev/null || true
else
  echo; echo "BUILD FAILED — paste the first ERROR block"
fi
