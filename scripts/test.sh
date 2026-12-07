#!/usr/bin/env bash
# Builds the graph engine, runs the JUnit tests and prints the demo (greedy 4 vs exact 7).
set -euo pipefail
cd "$(dirname "$0")/.."
./mvnw -B verify
java -cp graph-engine/target/classes rs.swapverse.graph.Demo
