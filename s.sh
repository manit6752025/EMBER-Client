#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C.UTF-8
cd "$(dirname "$0")"

for c in /usr/lib/jvm/java-21-openjdk-amd64 "$HOME/.ember-jdk"; do
  [ -x "$c/bin/javac" ] && export JAVA_HOME="$c" && export PATH="$JAVA_HOME/bin:$PATH" && break
done
[ -n "${JAVA_HOME:-}" ] || { echo "no jdk 21"; exit 1; }

echo "> stopping daemons"
./gradlew --stop >/dev/null 2>&1 || true

echo "> pinning common toolchain to java_version"
cat > common/build.gradle <<'GRADLE'
plugins {
    id "java-library"
}

def minimumJava = providers.gradleProperty("java_version").get().toInteger()

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(minimumJava)
    }
    withSourcesJar()
}

tasks.withType(JavaCompile).configureEach {
    options.encoding = "UTF-8"
    options.release = minimumJava
}

tasks.withType(Test).configureEach {
    useJUnitPlatform()
}

dependencies {
    testImplementation platform("org.junit:junit-bom:5.11.4")
    testImplementation "org.junit.jupiter:junit-jupiter"
    testRuntimeOnly "org.junit.platform:junit-platform-launcher:1.11.4"
}
GRADLE

echo "> restoring mixin AP"
for f in fabric/*/build.gradle; do
  [ -f "$f" ] || continue
  python3 - "$f" <<'PY' 2>/dev/null || sed -i '/defaultRefmapName/,+1d' "$f"
PY
  # strip the obsolete loom.mixin block
  awk '
    /^loom \{/ { inloom=1; buf=""; depth=0 }
    inloom {
      buf = buf $0 "\n"
      n = gsub(/\{/,"{"); m = gsub(/\}/,"}")
      depth += n - m
      if (depth == 0) {
        if (buf ~ /defaultRefmapName/) print "loom {\n    useLegacyMixinAp = true\n}\n"
        else printf "%s", buf
        inloom=0
      }
      next
    }
    { print }
  ' "$f" > "$f.new" && mv "$f.new" "$f"
  grep -q "useLegacyMixinAp" "$f" || printf '\nloom {\n    useLegacyMixinAp = true\n}\n' >> "$f"
done

echo "> sanity"
grep -n "languageVersion" common/build.gradle
grep -n "useLegacyMixinAp" fabric/1.21.8/build.gradle

echo
echo "> building"
if ./build.sh :fabric-1_21_8:build --console=plain 2>&1 | tee build.log | tail -40; then
  echo; echo "BUILD OK"; ls -1 fabric/1.21.8/build/libs/*.jar 2>/dev/null || true
else
  echo; echo "FAILED"
  grep -nE "^e: |error:|Caused by|FAILED" build.log | head -40
fi
