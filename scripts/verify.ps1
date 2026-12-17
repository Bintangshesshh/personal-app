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
$restoreHandwriting = $false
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
        $name = [IO.Path]::GetFileNameWithoutExtension($Flow)
        $flows = @($flows | Where-Object BaseName -eq $name)
        if (!$flows.Count -and (Test-Path ".maestro/flows/planned/$name.yaml" -PathType Leaf)) {
            $flows = @(Get-Item -LiteralPath ".maestro/flows/planned/$name.yaml")
        }
    }
    if (!$flows.Count) { throw "Flow tidak ditemukan: $Flow" }
    $out = (New-Item -Force -ItemType Directory 'build/maestro').FullName
    Invoke-VerificationStep 'Build dan unit test' {
        .\gradlew.bat assembleDebug testDebugUnitTest assembleDebugAndroidTest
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
    Invoke-VerificationStep 'Migrasi dan transaksi Room' {
        adb -s $Device install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
        if ($LASTEXITCODE) { throw 'Instal APK instrumentasi gagal.' }
        $result = adb -s $Device shell am instrument -w com.personallife.app.debug.test/androidx.test.runner.AndroidJUnitRunner
        Write-Host ($result -join "`n")
        if ($LASTEXITCODE -ne 0 -or ($result -join "`n") -notmatch 'OK \([1-9]\d* tests?\)') {
            throw 'Instrumentasi gagal atau tidak ada tes.'
        }
    }
    Invoke-VerificationStep 'Sintaks Maestro' {
        $files = @((Get-ChildItem .maestro/flows -File -Recurse -Filter '*.yaml').FullName)
        maestro --device $Device check-syntax @files
    }
    # Gboard's first-run handwriting tutorial can capture text meant for Compose.
    Invoke-VerificationStep 'Input teks emulator' {
        $script:handwriting = adb -s $Device shell settings get secure stylus_handwriting_enabled
        if ($LASTEXITCODE -or $script:handwriting -notin @('null', '0', '1')) {
            throw 'Gagal membaca pengaturan stylus emulator.'
        }
        if ($script:handwriting -ne '0') {
            $script:restoreHandwriting = $true
            adb -s $Device shell settings put secure stylus_handwriting_enabled 0
        }
    }
    Invoke-VerificationStep 'Flow Maestro' {
        $paths = @($flows.FullName)
        maestro --device $Device test @paths --format junit --output "$out/report.xml" --test-output-dir $out --debug-output $out
    }
} catch {
    Write-Host "[GAGAL] Verifikasi - $_" -ForegroundColor Red
    exit 1
} finally {
    if ($restoreHandwriting) {
        if ($handwriting -eq 'null') {
            adb -s $Device shell settings delete secure stylus_handwriting_enabled
        } else {
            adb -s $Device shell settings put secure stylus_handwriting_enabled $handwriting
        }
        if ($LASTEXITCODE) { Write-Warning "Periksa kembali stylus_handwriting_enabled ($handwriting) di $Device." }
    }
    $env:ANDROID_SERIAL = $previousSerial
    Pop-Location
}
exit 0
