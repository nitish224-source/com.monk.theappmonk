[CmdletBinding()]
param(
    [string]$JavaHome = "",
    [switch]$SkipLint,
    [switch]$SkipBundle
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$outputDir = Join-Path $repoRoot "test-artifacts\playstore-release\$timestamp"
New-Item -ItemType Directory -Force -Path $outputDir | Out-Null

function Resolve-JavaHome {
    param([string]$RequestedJavaHome)

    if ($RequestedJavaHome -and (Test-Path $RequestedJavaHome)) {
        return $RequestedJavaHome
    }

    if ($env:JAVA_HOME -and (Test-Path $env:JAVA_HOME)) {
        return $env:JAVA_HOME
    }

    $bundledJdk = Join-Path $repoRoot "jdk-17.0.10+7"
    if (Test-Path $bundledJdk) {
        return $bundledJdk
    }

    throw "JAVA_HOME was not provided and no bundled JDK was found."
}

function Invoke-GradleTask {
    param(
        [string]$TaskName,
        [string[]]$Arguments = @()
    )

    $logPath = Join-Path $outputDir (($TaskName -replace '[: ]', '_') + ".log")
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    $argList = @($TaskName, "--console=plain") + $Arguments
    $stdoutPath = "$logPath.stdout"
    $stderrPath = "$logPath.stderr"

    Push-Location $repoRoot
    try {
        $process = Start-Process `
            -FilePath "$repoRoot\gradlew.bat" `
            -ArgumentList $argList `
            -WorkingDirectory $repoRoot `
            -NoNewWindow `
            -Wait `
            -PassThru `
            -RedirectStandardOutput $stdoutPath `
            -RedirectStandardError $stderrPath
        $exitCode = $process.ExitCode
    } finally {
        Pop-Location
    }

    $sw.Stop()
    $combinedLog = @()
    if (Test-Path $stdoutPath) {
        $combinedLog += Get-Content $stdoutPath
    }
    if (Test-Path $stderrPath) {
        $combinedLog += Get-Content $stderrPath
    }
    $combinedLog | Set-Content -Path $logPath -Encoding UTF8
    Remove-Item $stdoutPath, $stderrPath -ErrorAction SilentlyContinue

    [pscustomobject]@{
        task = $TaskName
        arguments = $Arguments
        passed = ($exitCode -eq 0)
        exitCode = $exitCode
        durationSeconds = [math]::Round($sw.Elapsed.TotalSeconds, 1)
        log = $logPath
    }
}

$resolvedJavaHome = Resolve-JavaHome -RequestedJavaHome $JavaHome
$env:JAVA_HOME = $resolvedJavaHome
$env:Path = "$resolvedJavaHome\bin;$env:Path"

$keystorePath = Join-Path $repoRoot "keystore.properties"
$hasKeystore = Test-Path $keystorePath

$results = @()
$results += Invoke-GradleTask -TaskName ":app:testDebugUnitTest"
$results += Invoke-GradleTask -TaskName ":app:assembleDebug"
$results += Invoke-GradleTask -TaskName ":app:assembleDebugAndroidTest"

if (-not $SkipLint) {
    $results += Invoke-GradleTask -TaskName ":app:lintDebug"
}

if (-not $SkipBundle) {
    $results += Invoke-GradleTask -TaskName ":app:bundleRelease"
}

$summary = [pscustomobject]@{
    generatedAt = (Get-Date).ToString("s")
    javaHome = $resolvedJavaHome
    keystorePropertiesPresent = $hasKeystore
    tasks = $results
}

$summaryJson = Join-Path $outputDir "summary.json"
$summaryTxt = Join-Path $outputDir "summary.txt"
$summary | ConvertTo-Json -Depth 5 | Set-Content -Path $summaryJson -Encoding UTF8

$lines = @()
$lines += "Play Store release verification"
$lines += "Generated at: $($summary.generatedAt)"
$lines += "JAVA_HOME: $resolvedJavaHome"
$lines += "keystore.properties present: $hasKeystore"
$lines += ""
foreach ($result in $results) {
    $status = if ($result.passed) { "PASS" } else { "FAIL" }
    $lines += "{0}  {1}  ({2}s)" -f $status, $result.task, $result.durationSeconds
    $lines += "Log: $($result.log)"
}
$lines | Set-Content -Path $summaryTxt -Encoding UTF8

$summaryTxt
