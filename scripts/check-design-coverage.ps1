$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
try {
    python scripts/check_design_coverage.py @args
    $code = $LASTEXITCODE
} finally { Pop-Location }
exit $code
