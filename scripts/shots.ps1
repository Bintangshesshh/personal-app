param([string]$Group, [string[]]$Modes = @("light-1.0","dark-1.0","light-1.3","dark-1.3"))
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$out = (New-Item -Force -ItemType Directory "$root/build/shots").FullName
if ($Group) {
    Push-Location $root
    try {
        python -u scripts/parity_shots.py $Group *> "$out/parity-$Group.log"
        if ($LASTEXITCODE) { throw "Check $out/parity-$Group.log" }
    } finally { Pop-Location }
    return
}
$serial = 'emulator-5554'
$pkg = 'com.personallife.app.debug.shots'
$log = "$out/shots.log"
$priorSerial = $env:ANDROID_SERIAL
$priorAnalytics = $env:MAESTRO_CLI_NO_ANALYTICS
function Invoke-ShotDevice {
    $result = adb -s $serial @args 2>&1
    $result | Out-File $log -Append
    if ($LASTEXITCODE) { throw "ADB failed. See $log" }
    return ($result -join " ")
}
if ((Invoke-ShotDevice shell getprop ro.boot.qemu).Trim() -ne '1') { throw 'Expected emulator-5554' }
$size = Invoke-ShotDevice shell wm size
$dpi = Invoke-ShotDevice shell wm density
if ($dpi -notmatch '(\d+)\s*$') { throw 'Cannot read screen density' }
$density = [int]$Matches[1]
if ($density -lt 120) { throw 'Invalid density' }
$original = if ($size -match 'Override size: (\d+x\d+)') { $Matches[1] } else { 'reset' }
$width = [Math]::Round(393*$density/160)
$height = [Math]::Round(852*$density/160)
try {
    $env:ANDROID_SERIAL = $serial
    $env:MAESTRO_CLI_NO_ANALYTICS = '1'
    # Assemble with -Pshots. Refuse an APK built for the normal package.
    $apk = "$root/app/build/outputs/apk/debug/app-debug.apk"
    $meta = Get-Content "$root/app/build/outputs/apk/debug/output-metadata.json" -Raw | ConvertFrom-Json
    if ($meta.applicationId -ne $pkg) { throw 'Run gradlew assembleDebug -Pshots first' }
    $null = Invoke-ShotDevice install -r -t $apk
    $null = Invoke-ShotDevice shell wm size ("${width}x${height}")
    foreach ($mode in $Modes) {
        if ($mode -notmatch '^(light|dark)-(1\.[03])$') { throw 'Invalid mode' }
        $theme = $Matches[1].ToUpperInvariant()
        $scale = $Matches[2]
        $dest = (New-Item -Force -ItemType Directory "$out/$mode").FullName
        $null = Invoke-ShotDevice shell settings put system font_scale $scale
        $null = Invoke-ShotDevice shell am force-stop $pkg
        if ($mode -eq $Modes[0]) {
            # Disposable screenshot APK only, never the normal debug or production app.
            $null = Invoke-ShotDevice shell pm clear com.personallife.app.debug.shots
        }
        $result = Invoke-ShotDevice shell am broadcast --include-stopped-packages -n "$pkg/com.personallife.app.DemoSeeder" --es theme $theme
        if ($result -notmatch 'result=42') { throw 'DemoSeeder failed' }
        # Isolate from local workspace config and place screenshots beside the copied flow.
        Copy-Item "$root/.maestro/screens.yaml" "$dest/screens.yaml"
        Push-Location $dest
        try {
            $ErrorActionPreference = 'Continue'
            maestro --device $serial test screens.yaml --test-output-dir $dest --debug-output $dest *> "$dest/maestro.log"
            if ($LASTEXITCODE) { throw "Maestro failed in $mode" }
        } finally {
            $ErrorActionPreference = 'Stop'
            Pop-Location
        }
        $latest = Get-ChildItem $dest -Directory -Filter '20*' | Sort-Object Name -Descending | Select-Object -First 1
        $images = @(Get-ChildItem $latest.FullName -Filter '*.png' -Recurse |
            Where-Object { $_.Directory.Name -eq 'takeScreenshot' })
        if ($images.Count -ne (Select-String -Path "$dest/screens.yaml" -Pattern '^- takeScreenshot:').Count) {
            throw "Incomplete screenshot set in $mode"
        }
        $images | Copy-Item -Destination $dest -Force
        "$mode complete" | Out-File $log -Append
    }
} finally {
    $env:ANDROID_SERIAL = $priorSerial
    $env:MAESTRO_CLI_NO_ANALYTICS = $priorAnalytics
    try { $null = Invoke-ShotDevice shell settings put system font_scale 1.0 }
    finally { $null = Invoke-ShotDevice shell wm size $original }
}
Push-Location $root
try {
    $ErrorActionPreference = 'Continue'
    if (Get-Command node -ErrorAction SilentlyContinue) {
        $key = (Get-FileHash "$root/docs/design/personal-life-v3.html","$root/scripts/render-v3.mjs").Hash -join '-'
        $stamp = "$out/reference-$key-$(Get-Date -Format yyyyMMdd).txt"
        $cached = if (Test-Path $stamp) { Get-Content $stamp } else { @() }
        $missing = @($Modes | Where-Object { $_ -notin $cached -or !(Test-Path "$out/ref-$_/settings.png") })
        if ($missing.Count) {
            node scripts/render-v3.mjs @missing *> "$out/render.log"
            if ($LASTEXITCODE) { throw 'Reference render failed' }
            $missing | Add-Content $stamp
        }
        python scripts/compare-v3.py @Modes *> "$out/scores.log"
        if ($LASTEXITCODE) { throw 'Comparison failed' }
    }
} finally { Pop-Location }
