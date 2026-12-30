#!/usr/bin/env bash
# Usage: mathcheck/run.sh /path/to/gson.jar
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
base=src/main/java/dev/voidclient
javac --release 21 -d "$out" -cp "$1" $base/math/*.java $base/setting/*.java \
    $base/config/*.java mathcheck/PureChecks.java
java -cp "$out:$1" PureChecks
