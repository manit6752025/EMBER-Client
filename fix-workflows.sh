#!/usr/bin/env bash
# Regenerate the broken GitHub Actions workflows.
# Backs up existing files, deletes the broken ones, writes fresh valid ones,
# then validates every workflow with a YAML parser.
set -euo pipefail
cd "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

WF=".github/workflows"
STAMP="$(date +%Y%m%d-%H%M%S)"
BAK=".github/workflow-backups/$STAMP"

echo "==> Backing up existing workflows to $BAK"
mkdir -p "$BAK"
for f in build-release.yml release-matrix.yml core.yml; do
    [ -f "$WF/$f" ] && cp "$WF/$f" "$BAK/$f" || true
done

echo "==> Deleting old broken workflows"
rm -f "$WF/build-release.yml" "$WF/release-matrix.yml" "$WF/core.yml"

echo "==> Writing build-release.yml"
cat > "$WF/build-release.yml" <<'YAML_BUILD_RELEASE'
name: Build EMBER Client Multi-Version JARs

on:
  push:
    branches: [ "main" ]
    tags: [ "v*" ]
  pull_request:
    branches: [ "main" ]
  workflow_dispatch:

permissions:
  contents: write

jobs:
  build-fabric:
    name: Fabric ${{ matrix.mc }}
    runs-on: ubuntu-latest
    strategy:
      fail-fast: false
      matrix:
        include:
          - { mc: "1.21.8",  java: "21" }
          - { mc: "1.21.9",  java: "21" }
          - { mc: "1.21.10", java: "21" }
          - { mc: "1.21.11", java: "21" }
          - { mc: "26.1",    java: "25" }
          - { mc: "26.1.1",  java: "25" }
          - { mc: "26.1.2",  java: "25" }
          - { mc: "26.2",    java: "25" }
          - { mc: "26.3",    java: "25" }
    steps:
      - uses: actions/checkout@v7
      - name: Make gradlew executable
        run: chmod +x gradlew
      - name: Set up JDK ${{ matrix.java }}
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: ${{ matrix.java }}
      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: wrapper
      - name: Build Fabric ${{ matrix.mc }}
        run: ./gradlew build -Pfabric_target=${{ matrix.mc }} --stacktrace --no-daemon
      - name: Upload JAR artifact
        uses: actions/upload-artifact@v4
        with:
          name: ember-client-fabric-${{ matrix.mc }}
          if-no-files-found: error
          path: |
            fabric/${{ matrix.mc }}/build/libs/*.jar
            !fabric/${{ matrix.mc }}/build/libs/*-sources.jar
            !fabric/${{ matrix.mc }}/build/libs/*-dev.jar

  publish-release:
    name: Publish GitHub Release
    needs: build-fabric
    if: startsWith(github.ref, 'refs/tags/v')
    runs-on: ubuntu-latest
    steps:
      - uses: actions/download-artifact@v4
        with:
          path: dist
          merge-multiple: true
      - name: Generate SHA256SUMS.txt
        run: |
          cd dist
          sha256sum *.jar > SHA256SUMS.txt
      - uses: softprops/action-gh-release@v2
        with:
          files: dist/*
          generate_release_notes: true
          fail_on_unmatched_files: false
YAML_BUILD_RELEASE

echo "==> Writing release-matrix.yml"
cat > "$WF/release-matrix.yml" <<'YAML_RELEASE_MATRIX'
name: EMBER full multi-version release

on:
  push:
    tags: [ "v*" ]
  workflow_dispatch:
    inputs:
      version:
        description: Release version without the v prefix
        required: true
        type: string
        default: "0.0.2"

permissions:
  contents: write

concurrency:
  group: ember-release-${{ github.ref }}
  cancel-in-progress: false

jobs:
  build-fabric:
    name: Fabric ${{ matrix.minecraft }} / Java ${{ matrix.java }}
    runs-on: ubuntu-latest
    strategy:
      fail-fast: false
      matrix:
        include:
          - { minecraft: "1.21.8",  project: "fabric-1_21_8",  java: "21" }
          - { minecraft: "1.21.9",  project: "fabric-1_21_9",  java: "21" }
          - { minecraft: "1.21.10", project: "fabric-1_21_10", java: "21" }
          - { minecraft: "1.21.11", project: "fabric-1_21_11", java: "21" }
          - { minecraft: "26.1.2",  project: "fabric-26_1_2",  java: "25" }
          - { minecraft: "26.2",    project: "fabric-26_2",    java: "25" }
          - { minecraft: "26.3",    project: "fabric-26_3",    java: "25" }
    steps:
      - uses: actions/checkout@v7
      - name: Make gradlew executable
        run: chmod +x gradlew
      - name: Set up Java ${{ matrix.java }}
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: ${{ matrix.java }}
      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: wrapper
      - name: Build this exact adapter
        run: |
          VERSION="${GITHUB_REF_NAME#v}"
          if [[ "${GITHUB_EVENT_NAME}" == "workflow_dispatch" ]]; then VERSION="${{ inputs.version }}"; fi
          ./gradlew --no-daemon -Pinclude_fabric=true -Pfabric_target=${{ matrix.minecraft }} -Pmod_version="$VERSION" :${{ matrix.project }}:build
      - name: Verify and name distributable JAR
        shell: bash
        run: |
          set -euo pipefail
          mkdir -p release-assets
          mapfile -t JARS < <(find "fabric/${{ matrix.minecraft }}/build/libs" -maxdepth 1 -type f -name '*.jar' \
            ! -name '*-dev.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' | sort)
          if [[ "${#JARS[@]}" -ne 1 ]]; then
            echo "Expected exactly one JAR, found ${#JARS[@]}"; printf '%s\n' "${JARS[@]}"; exit 1
          fi
          VERSION="${GITHUB_REF_NAME#v}"
          if [[ "${GITHUB_EVENT_NAME}" == "workflow_dispatch" ]]; then VERSION="${{ inputs.version }}"; fi
          cp "${JARS[0]}" "release-assets/ember-client-fabric-${{ matrix.minecraft }}-${VERSION}.jar"
      - uses: actions/upload-artifact@v4
        with:
          name: ember-fabric-${{ matrix.minecraft }}
          path: release-assets/*.jar
          if-no-files-found: error
          retention-days: 14

  publish:
    name: Publish complete tested release
    runs-on: ubuntu-latest
    needs: [build-fabric]
    steps:
      - uses: actions/checkout@v7
      - name: Resolve release version
        id: version
        shell: bash
        run: |
          VERSION="${GITHUB_REF_NAME#v}"
          if [[ "${GITHUB_EVENT_NAME}" == "workflow_dispatch" ]]; then VERSION="${{ inputs.version }}"; fi
          if [[ ! "${VERSION}" =~ ^[0-9]+\.[0-9]+\.[0-9]+([.-][A-Za-z0-9.-]+)?$ ]]; then
            echo "::error::Invalid release version: ${VERSION}"
            exit 1
          fi
          echo "value=${VERSION}" >> "${GITHUB_OUTPUT}"
      - uses: actions/download-artifact@v4
        with:
          path: release-assets
          merge-multiple: true
      - name: Create SHA-256 manifest
        shell: bash
        run: |
          set -euo pipefail
          (
            cd release-assets
            shopt -s nullglob
            assets=( *.jar )
            sha256sum "${assets[@]}" > SHA256SUMS.txt
          )
      - uses: softprops/action-gh-release@v2
        with:
          tag_name: v${{ steps.version.outputs.value }}
          target_commitish: main
          name: EMBER Client v${{ steps.version.outputs.value }}
          generate_release_notes: true
          prerelease: ${{ contains(steps.version.outputs.value, '-') }}
          fail_on_unmatched_files: false
          files: |
            release-assets/*.jar
            release-assets/SHA256SUMS.txt
YAML_RELEASE_MATRIX

echo "==> Writing core.yml"
cat > "$WF/core.yml" <<'YAML_CORE'
name: Core CI

on:
  push:
    branches: [main]
    paths-ignore:
      - '.release/**'
  workflow_dispatch:

concurrency:
  group: ember-main-ci-v2-${{ github.ref }}
  cancel-in-progress: true

permissions:
  contents: read

jobs:
  core-tests:
    name: Core tests (JDK ${{ matrix.java }})
    runs-on: ubuntu-latest
    strategy:
      fail-fast: false
      matrix:
        java: ["21", "22", "23", "24", "25"]
    steps:
      - uses: actions/checkout@v7
      - name: Make gradlew executable
        run: chmod +x gradlew
      - name: Set up Java
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: ${{ matrix.java }}
      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: wrapper
      - name: Verify toolchain
        run: java -version
      - name: Run core tests
        run: ./gradlew --no-daemon -Pinclude_fabric=false :common:test

  fabric:
    name: Fabric ${{ matrix.mc }} / Java ${{ matrix.java }}
    runs-on: ubuntu-latest
    strategy:
      fail-fast: false
      matrix:
        include:
          - { mc: "1.21.8",  project: "fabric-1_21_8",  java: "21" }
          - { mc: "1.21.9",  project: "fabric-1_21_9",  java: "21" }
          - { mc: "1.21.10", project: "fabric-1_21_10", java: "21" }
          - { mc: "1.21.11", project: "fabric-1_21_11", java: "21" }
          - { mc: "26.1",    project: "fabric-26_1",    java: "25" }
          - { mc: "26.1.1",  project: "fabric-26_1_1",  java: "25" }
          - { mc: "26.1.2",  project: "fabric-26_1_2",  java: "25" }
          - { mc: "26.2",    project: "fabric-26_2",    java: "25" }
          - { mc: "26.3",    project: "fabric-26_3",    java: "25" }
    steps:
      - uses: actions/checkout@v7
      - name: Make gradlew executable
        run: chmod +x gradlew
      - name: Set up Java ${{ matrix.java }}
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: ${{ matrix.java }}
      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: wrapper
      - name: Build remapped Fabric mod
        run: ./gradlew --no-daemon -Pinclude_fabric=true -Pfabric_target=${{ matrix.mc }} :${{ matrix.project }}:build
      - uses: actions/upload-artifact@v4
        with:
          name: ember-client-fabric-${{ matrix.mc }}
          if-no-files-found: error
          path: |
            fabric/${{ matrix.mc }}/build/libs/*.jar
            !fabric/${{ matrix.mc }}/build/libs/*-sources.jar
            !fabric/${{ matrix.mc }}/build/libs/*-dev.jar

  legacy-forge:
    name: Forge 1.8.9 / Java 8
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - name: Make gradlew executable
        run: chmod +x gradlew
      - name: Set up Java 8
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "8"
      - name: Build Forge 1.8.9 adapter
        run: |
          if [ -f legacy/1.8.9/gradlew ]; then chmod +x legacy/1.8.9/gradlew; fi
          ./legacy/1.8.9/gradlew --no-daemon -Pmod_version=0.0.2 build || \
            (cd legacy/1.8.9 && gradle --no-daemon -Pmod_version=0.0.2 build)
      - name: Verify legacy mod metadata
        run: |
          JAR=$(find legacy/1.8.9/build/libs -maxdepth 1 -type f -name '*.jar' ! -name '*-sources.jar' | head -n 1)
          test -n "$JAR"
          unzip -p "$JAR" mcmod.info | grep -q '"mcversion"[[:space:]]*:[[:space:]]*"1.8.9"'

  resourcepack:
    name: Resource pack generator
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-python@v5
        with:
          python-version: "3.12"
      - name: Test pack generator
        run: python -m unittest discover -s resourcepacks/tests -v
      - name: Generate pack ZIPs
        run: python resourcepacks/ember-bedwars-16x/generate.py
      - uses: actions/upload-artifact@v4
        with:
          name: ember-bedwars-16x-packs
          if-no-files-found: error
          path: resourcepacks/ember-bedwars-16x/dist/*.zip

  lab-isolation:
    name: Private lab isolation checks
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - name: Install lab test dependencies
        run: python3 -m pip install -r lab/requirements.txt
      - name: Run lab tests
        run: python3 -m unittest discover -s lab/tests -v
      - name: Validate shell script
        run: bash -n lab/scripts/check-isolation.sh
      - name: Validate lab JSON assets
        run: |
          python3 -m json.tool lab/scenarios/scenarios.json > /dev/null
          python3 -m json.tool lab/telemetry/movement-sample.schema.json > /dev/null
YAML_CORE

echo "==> Checking gradle-wrapper.properties"
WRAPPER="gradle/wrapper/gradle-wrapper.properties"
if [ -f "$WRAPPER" ]; then
    URL=$(grep '^distributionUrl=' "$WRAPPER" | cut -d= -f2 | sed 's/\\//g')
    echo "    Wrapper URL: $URL"
    CODE=$(curl -sIL -o /dev/null -w '%{http_code}' "$URL" || echo "000")
    if [ "$CODE" = "404" ]; then
        echo "    !! Wrapper version 404s. Pinning to 9.8.0 (known good)."
        sed -i 's|gradle-[0-9.]*-bin\.zip|gradle-9.8.0-bin.zip|' "$WRAPPER"
    else
        echo "    Wrapper OK (HTTP $CODE)"
    fi
fi

echo "==> Ensuring gradle.properties has auto-download enabled"
if [ ! -f gradle.properties ]; then touch gradle.properties; fi
grep -q 'org.gradle.java.installations.auto-download' gradle.properties \
    || echo 'org.gradle.java.installations.auto-download=true' >> gradle.properties

echo "==> Validating all workflow YAML"
python3 <<'PY_VALIDATE'
import yaml, glob, sys
failed = 0
for path in sorted(glob.glob('.github/workflows/*.yml')):
    try:
        yaml.safe_load(open(path))
        print(f"  OK    {path}")
    except yaml.YAMLError as e:
        print(f"  FAIL  {path}: {e}")
        failed = 1
sys.exit(failed)
PY_VALIDATE

echo ""
echo "==> Done. Next steps:"
echo "    git add .github/workflows/ gradle.properties gradle/wrapper/ fix-workflows.sh"
echo "    git commit -m 'ci: regenerate workflows with correct setup-gradle steps'"
echo "    git push"
echo ""
echo "    Backups of old workflows are in: $BAK"
