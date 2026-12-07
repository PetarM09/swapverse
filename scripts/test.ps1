# Builds the graph engine, runs the JUnit tests and prints the demo (greedy 4 vs exact 7).
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
& .\mvnw.cmd -B verify
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp graph-engine/target/classes rs.swapverse.graph.Demo
