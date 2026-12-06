#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TEMP=$(mktemp -d)
trap 'rm -rf "$TEMP"' EXIT
javac --release 17 -d "$TEMP" app/src/main/java/dev/addonstudio/Core.java app/src/main/java/dev/addonstudio/LoopServer.java tests/CoreTest.java
java -cp "$TEMP" dev.addonstudio.CoreTest
