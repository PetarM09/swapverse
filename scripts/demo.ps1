# Builds the modules and runs the market demo; the result opens in the browser (target/swapverse-demo.html).
# Optional arguments: rounds seed output.html
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
& .\mvnw.cmd -q -B install -DskipTests
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& .\mvnw.cmd -q -B -pl demo exec:java "-Dexec.args=$($args -join ' ')"
exit $LASTEXITCODE
