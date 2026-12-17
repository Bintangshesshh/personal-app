# Owner only. No target discovery, app launch or data reset.
[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [ValidatePattern('^[A-Za-z0-9][A-Za-z0-9._:-]*$')]
    [string]$Device
)

$ErrorActionPreference = 'Stop'
if ($Device -match '^emulator-') { throw 'Gunakan nomor seri HP fisik.' }
$previousSerial = $env:ANDROID_SERIAL
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    $env:ANDROID_SERIAL = $Device
    $state = adb -s $Device get-state
    if ($LASTEXITCODE -ne 0 -or $state -ne 'device') { throw 'HP belum siap atau belum diotorisasi.' }
    $virtual = adb -s $Device shell getprop ro.boot.qemu
    if ($LASTEXITCODE -ne 0 -or $virtual -eq '1') { throw 'Target bukan HP fisik.' }

    # Split installDebug into assembly and a serial-specific install.
    .\gradlew.bat assembleDebug
    if ($LASTEXITCODE -ne 0) { throw 'Build APK debug gagal.' }
    $metadata = Get-Content -Raw app/build/outputs/apk/debug/output-metadata.json | ConvertFrom-Json
    if ($metadata.applicationId -cne 'com.personallife.app.debug') { throw 'ID APK debug tidak sesuai.' }
    adb -s $Device install -r app/build/outputs/apk/debug/app-debug.apk
    if ($LASTEXITCODE -ne 0) { throw 'Instalasi gagal. Data aplikasi tidak dihapus.' }
} finally {
    $env:ANDROID_SERIAL = $previousSerial
    Pop-Location
}
exit 0
