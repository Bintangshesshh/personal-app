[CmdletBinding()]
param(
    [ValidatePattern('^[A-Za-z0-9_-]+(\.yaml)?$')]
    [string]$Flow,
    [ValidatePattern('^[A-Za-z0-9][A-Za-z0-9._:-]*$')]
    [string]$Device = 'emulator-5554',
    [switch]$AllowPhysical
)

$ErrorActionPreference = 'Stop'
if ($Device -cnotmatch '^emulator-[0-9]+\z') {
    if (!$AllowPhysical -or [Console]::IsInputRedirected) {
        throw 'Perangkat fisik ditolak. Verifikasi otomatis hanya untuk emulator.'
    }
    $answer = Read-Host "Khusus pemilik. Ketik INSTALL $Device untuk memasang debug saja tanpa Maestro"
    if ($answer -cne "INSTALL $Device") { throw 'Konfirmasi tidak cocok. Dibatalkan.' }
    & "$PSScriptRoot/install-phone.ps1" -Device $Device
    exit $LASTEXITCODE
}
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
        if ($LASTEXITCODE -ne 0 -or $state -ne 'device') { throw "Emulator $Device belum siap." }
        $virtual = adb -s $Device shell getprop ro.boot.qemu
        if ($LASTEXITCODE -ne 0 -or $virtual -ne '1') { throw 'Target tidak terkonfirmasi sebagai emulator.' }
    }
    Invoke-VerificationStep 'Instal APK debug' {
        # Do not let Gradle discover additional devices during installation.
        adb -s $Device install -r app/build/outputs/apk/debug/app-debug.apk
    }
    Invoke-VerificationStep 'Sintaks Maestro' {
        $files = @((Get-ChildItem .maestro/flows -File -Recurse -Filter '*.yaml').FullName)
        maestro --device $Device check-syntax @files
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
