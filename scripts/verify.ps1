[CmdletBinding()]
param(
    [ValidatePattern('^[A-Za-z0-9_-]+(\.yaml)?$')]
    [string]$Flow,
    [ValidatePattern('^emulator-\d+$')]
    [string]$Device = 'emulator-5554'
)

$ErrorActionPreference = 'Stop'
$previousSerial = $env:ANDROID_SERIAL
Push-Location (Split-Path -Parent $PSScriptRoot)
function Invoke-VerificationStep([string]$Name, [scriptblock]$Command) {
    try {
        & $Command
        if ($LASTEXITCODE -ne 0) { throw "Exit code $LASTEXITCODE" }
        Write-Host "[LULUS] $Name" -ForegroundColor Green
    } catch {
        Write-Host "[GAGAL] $Name - $_" -ForegroundColor Red
        throw
    }
}

try {
    $env:ANDROID_SERIAL = $Device
    $flows = @(Get-ChildItem -Path '.maestro/flows' -Filter '*.yaml' -File | Sort-Object Name)
    if ($Flow) {
        $flows = @($flows | Where-Object BaseName -eq ([IO.Path]::GetFileNameWithoutExtension($Flow)))
    }
    if (!$flows.Count) { throw "Flow tidak ditemukan: $Flow" }
    $out = (New-Item -Force -ItemType Directory 'build/maestro').FullName
    Invoke-VerificationStep 'Build dan unit test' {
        .\gradlew.bat assembleDebug testDebugUnitTest
    }
    Invoke-VerificationStep "Emulator $Device" {
        $state = adb -s $Device get-state
        if ($state -ne 'device') { throw "Emulator belum siap. Cek adb devices." }
    }
    Invoke-VerificationStep 'Instal APK debug' {
        .\gradlew.bat installDebug
    }
    Invoke-VerificationStep 'Sintaks Maestro' {
        $files = @((Get-ChildItem .maestro/flows -File -Recurse -Filter '*.yaml').FullName)
        maestro check-syntax @files
    }
    Invoke-VerificationStep 'Flow Maestro' {
        $paths = @($flows.FullName)
        maestro --device $Device test @paths --format junit --output "$out/report.xml" --test-output-dir $out --debug-output $out
    }
} catch {
    Write-Host "[GAGAL] Verifikasi - $_" -ForegroundColor Red
    exit 1
} finally {
    $env:ANDROID_SERIAL = $previousSerial
    Pop-Location
}
exit 0
