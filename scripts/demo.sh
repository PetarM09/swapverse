#!/usr/bin/env bash
# Builds the modules and runs the market demo; the result opens in the browser (target/swapverse-demo.html).
# Optional arguments: rounds seed output.html
set -euo pipefail
cd "$(dirname "$0")/.."
./mvnw -q -B install -DskipTests
./mvnw -q -B -pl demo exec:java -Dexec.args="$*"
