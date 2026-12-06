#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C.UTF-8
for c in /usr/lib/jvm/java-21-openjdk-amd64 "$HOME/.ember-jdk"; do
  [ -x "$c/bin/javac" ] && export JAVA_HOME="$c" && export PATH="$JAVA_HOME/bin:$PATH" && break
done
[ -n "${JAVA_HOME:-}" ] || { echo "no jdk 21"; exit 1; }
exec ./gradlew -Pfabric_target=1.21.8 "$@"
