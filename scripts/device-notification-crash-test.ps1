[CmdletBinding()]
param(
    [string]$DeviceSerial,
    [string]$PackageName = "com.habittracker.daily.debug",
    [string]$LaunchActivity = "com.example.habittracker.MainActivity",
    [string]$ApkPath = "app/build/outputs/apk/debug/app-debug.apk",
    [switch]$BuildApkIfMissing,
    [switch]$RunConnectedTests,
    [string]$OutputRoot = "test-artifacts/notification-crash"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$script:AdbPath = $null
$script:TargetSerial = $null

function Resolve-SdkPathFromLocalProperties {
    $localProps = Join-Path $script:RepoRoot "local.properties"
    if (-not (Test-Path -LiteralPath $localProps)) {
        return $null
    }

    $sdkLine = Get-Content -LiteralPath $localProps |
        Where-Object { $_ -like "sdk.dir=*" } |
        Select-Object -First 1

    if (-not $sdkLine) {
        return $null
    }

    $raw = $sdkLine.Substring("sdk.dir=".Length)
    $decoded = $raw.Replace('\:', ':').Replace('\\', '\')
    return $decoded
}

function Resolve-AdbPath {
    $candidates = @()

    if ($env:ANDROID_HOME) {
        $candidates += (Join-Path $env:ANDROID_HOME "platform-tools/adb.exe")
    }

    if ($env:ANDROID_SDK_ROOT) {
        $candidates += (Join-Path $env:ANDROID_SDK_ROOT "platform-tools/adb.exe")
    }

    $localSdk = Resolve-SdkPathFromLocalProperties
    if ($localSdk) {
        $candidates += (Join-Path $localSdk "platform-tools/adb.exe")
    }

    foreach ($candidate in $candidates) {
        if ($candidate -and (Test-Path -LiteralPath $candidate)) {
            return (Resolve-Path -LiteralPath $candidate).Path
        }
    }

    $fromPath = Get-Command adb -ErrorAction SilentlyContinue
    if ($fromPath) {
        return $fromPath.Source
    }

    throw "Unable to find adb. Install Android SDK platform-tools or set ANDROID_HOME/ANDROID_SDK_ROOT."
}

function Invoke-Adb {
    param([Parameter(Mandatory = $true)][string[]]$Args)

    if ($script:TargetSerial) {
        return & $script:AdbPath -s $script:TargetSerial @Args
    }

    return & $script:AdbPath @Args
}

function Find-AppFatalCrash {
    param(
        [Parameter(Mandatory = $true)][string]$LogFile,
        [Parameter(Mandatory = $true)][string]$AppPackage
    )

    $lines = Get-Content -LiteralPath $LogFile
    for ($i = 0; $i -lt $lines.Count; $i++) {
        if ($lines[$i] -match "FATAL EXCEPTION") {
            $max = [Math]::Min($lines.Count - 1, $i + 15)
            for ($j = $i; $j -le $max; $j++) {
                if ($lines[$j] -match [Regex]::Escape("Process: $AppPackage")) {
                    return $true
                }
            }
        }
    }

    return $false
}

$script:RepoRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot "..")).Path
Push-Location $script:RepoRoot

try {
    $timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
    $outputDir = Join-Path $OutputRoot $timestamp
    New-Item -ItemType Directory -Force -Path $outputDir | Out-Null

    $script:AdbPath = Resolve-AdbPath
    Write-Host "Using adb: $script:AdbPath"

    $jdkDir = Join-Path $script:RepoRoot "jdk-17.0.10+7"
    if (Test-Path -LiteralPath $jdkDir) {
        $env:JAVA_HOME = (Resolve-Path -LiteralPath $jdkDir).Path
        $env:Path = "$env:JAVA_HOME\bin;$env:Path"
    }

    $apkFullPath = Join-Path $script:RepoRoot $ApkPath
    if (-not (Test-Path -LiteralPath $apkFullPath)) {
        if ($BuildApkIfMissing) {
            Write-Host "Debug APK not found. Building with :app:assembleDebug ..."
            & .\gradlew.bat :app:assembleDebug --console=plain
            $apkFullPath = Join-Path $script:RepoRoot $ApkPath
        }
    }

    if (-not (Test-Path -LiteralPath $apkFullPath)) {
        throw "APK not found at '$apkFullPath'. Build first or run script with -BuildApkIfMissing."
    }

    Invoke-Adb @("start-server") | Out-Null
    $deviceRows = (& $script:AdbPath devices) |
        Select-Object -Skip 1 |
        Where-Object { $_ -match "\S+\s+device$" }

    if (-not $deviceRows -or $deviceRows.Count -eq 0) {
        throw "No connected device/emulator detected. Connect one and re-run."
    }

    if ($DeviceSerial) {
        $script:TargetSerial = $DeviceSerial
    } else {
        $script:TargetSerial = ($deviceRows[0] -split "\s+")[0]
        if ($deviceRows.Count -gt 1) {
            Write-Host "Multiple devices found. Defaulting to first: $script:TargetSerial"
            Write-Host "Use -DeviceSerial to target a different device."
        }
    }

    Write-Host "Target device: $script:TargetSerial"

    $logFile = Join-Path $outputDir "device-logcat.txt"
    $logErrFile = Join-Path $outputDir "logcat-stderr.txt"
    $analysisFile = Join-Path $outputDir "analysis.txt"
    $summaryJson = Join-Path $outputDir "summary.json"

    Invoke-Adb @("logcat", "-c")

    $logcatArgs = @("-s", $script:TargetSerial, "logcat", "-v", "threadtime")
    $logcatProc = Start-Process -FilePath $script:AdbPath -ArgumentList $logcatArgs -PassThru -RedirectStandardOutput $logFile -RedirectStandardError $logErrFile

    try {
        Write-Host "Installing APK..."
        Invoke-Adb @("install", "-r", $apkFullPath)

        Write-Host "Launching app..."
        Invoke-Adb @("shell", "am", "start", "-n", "$PackageName/$LaunchActivity") | Out-Null

        Write-Host ""
        Write-Host "Manual test sequence:"
        Write-Host "1. In the app, create a habit with reminder time in the next 1-2 minutes."
        Write-Host "2. Send app to background (home button)."
        Write-Host "3. When reminder notification appears, tap 'Mark as Complete'."
        Write-Host "4. Verify app does not crash and completion is reflected when reopened."
        Write-Host ""
        Read-Host "Press ENTER after finishing the sequence"
    }
    finally {
        if ($logcatProc -and -not $logcatProc.HasExited) {
            Stop-Process -Id $logcatProc.Id -Force
        }
    }

    $fatalCrash = Find-AppFatalCrash -LogFile $logFile -AppPackage $PackageName
    $receiverErrors = @(Select-String -Path $logFile -Pattern "MarkCompleteReceiver", "Failed to mark habit complete from notification")
    $habitCrashTag = @(Select-String -Path $logFile -Pattern "HABIT_CRASH")
    $androidRuntime = @(Select-String -Path $logFile -Pattern "AndroidRuntime")

    $pidAfter = (Invoke-Adb @("shell", "pidof", $PackageName) | Out-String).Trim()

    $analysisLines = @(
        "fatalCrashForApp=$fatalCrash",
        "markCompleteReceiverMentions=$($receiverErrors.Count)",
        "habitCrashTagMentions=$($habitCrashTag.Count)",
        "androidRuntimeMentions=$($androidRuntime.Count)",
        "pidAfter=$pidAfter"
    )
    $analysisLines | Set-Content -LiteralPath $analysisFile

    $summary = [ordered]@{
        timestamp = (Get-Date).ToString("o")
        deviceSerial = $script:TargetSerial
        packageName = $PackageName
        launchActivity = $LaunchActivity
        apkPath = $apkFullPath
        fatalCrashForApp = $fatalCrash
        markCompleteReceiverMentions = $receiverErrors.Count
        habitCrashTagMentions = $habitCrashTag.Count
        androidRuntimeMentions = $androidRuntime.Count
        appPidAfter = $pidAfter
        outputDir = (Resolve-Path -LiteralPath $outputDir).Path
        logFile = (Resolve-Path -LiteralPath $logFile).Path
        analysisFile = (Resolve-Path -LiteralPath $analysisFile).Path
        verdict = if ($fatalCrash) { "FAIL" } else { "PASS" }
    }

    $summary | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath $summaryJson

    if ($RunConnectedTests) {
        Write-Host "Running connected instrumentation tests..."
        $connectedLog = Join-Path $outputDir "connectedDebugAndroidTest.txt"
        & .\gradlew.bat :app:connectedDebugAndroidTest --console=plain *>&1 | Tee-Object -FilePath $connectedLog
    }

    Write-Host ""
    Write-Host "Test verdict: $($summary.verdict)"
    Write-Host "Summary: $summaryJson"
    Write-Host "Logcat:  $logFile"
}
finally {
    Pop-Location
}
