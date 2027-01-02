# Use a disposable Android TV AVD configured to open Home with a playable library.
[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [ValidatePattern('^emulator-[0-9]+$')]
    [string]$Serial,
    [ValidateRange(0, 50)]
    [int]$Launches = 5,
    [ValidateRange(0, 99999)]
    [int]$Channel = 0,
    [ValidateRange(0, 50)]
    [int]$Switches = 8,
    [switch]$HomeNavigation,
    [switch]$AlreadyPlaying
)

$ErrorActionPreference = 'Stop'
$package = 'com.rusty24h.vortixtv'
$component = "$package/com.example.MainActivity"
$adb = (Get-Command adb.exe -ErrorAction Stop).Source
function Invoke-TvCommand([string]$Command) {
    $result = & $adb -s $Serial shell $Command
    if ($LASTEXITCODE -ne 0) { throw "TV emulator command failed on $Serial" }
    return ($result -join "`n")
}
function Get-TimingLines([string]$ProcessId, [string]$Action) {
    & $adb -s $Serial logcat -d --pid=$ProcessId -s VortixTiming:D |
        Where-Object { $_ -match " $Action \d+ms" }
}
function Wait-Timing([string]$ProcessId, [string]$Action, [string]$Prior) {
    $limit = [System.Diagnostics.Stopwatch]::StartNew()
    do {
        Start-Sleep -Milliseconds 350
        $line = Get-TimingLines $ProcessId $Action | Select-Object -Last 1
        if ($line -and $line -ne $Prior -and $line -match " $Action (\d+)ms") { return [int]$Matches[1] }
    } while ($limit.Elapsed.TotalSeconds -lt 16)
    throw "No new $Action event for process $ProcessId. Check the source, player and build."
}
function Write-TimingResult($Action, $Run, $Duration, $LaunchType, $WindowMs, $ProcessId) {
    [pscustomobject]@{
        Action = $Action
        Run = $Run
        Milliseconds = $Duration
        LaunchState = $LaunchType
        WindowMs = $WindowMs
        ProcessId = $ProcessId
    }
}

for ($i = 1; $i -le $Launches; $i++) {
    $null = Invoke-TvCommand "am force-stop $package"
    Start-Sleep -Milliseconds 1200
    $started = Invoke-TvCommand "am start -W -n $component"
    if ($started -notmatch 'Status: ok') { throw $started }
    $processId = Invoke-TvCommand "pidof -s $package"
    $state = if ($started -match 'LaunchState: (\w+)') { $Matches[1] }
    $window = if ($started -match 'TotalTime: (\d+)') { [int]$Matches[1] }
    $elapsed = Wait-Timing $processId 'HOME_READY'
    Write-TimingResult 'HOME_READY' $i $elapsed $state $window $processId
    Start-Sleep -Seconds 4
}

if ($HomeNavigation) {
    $null = Invoke-TvCommand "dumpsys gfxinfo $package reset"
    $null = Invoke-TvCommand 'for key in 22 21 22 21 22 21 22 21 22 21 22 21; do input keyevent $key; sleep 0.45; done'
    $frames = Invoke-TvCommand "dumpsys gfxinfo $package"
    ($frames -split "`n") | Where-Object { $_ -match 'Janky frames:|Total frames rendered:|percentile:' } |
        Select-Object -First 8 | ForEach-Object { Write-Host $_ }
}

if ($Channel -gt 0 -or $AlreadyPlaying) {
    $processId = Invoke-TvCommand "pidof -s $package"
    if (!$AlreadyPlaying) {
        $prior = Get-TimingLines $processId 'FIRST_FRAME' | Select-Object -Last 1
        $digits = ([string]$Channel).ToCharArray() | ForEach-Object { 7 + [int][string]$_ }
        $null = Invoke-TvCommand "input keyevent $($digits -join ' ') 23"
        $elapsed = Wait-Timing $processId 'FIRST_FRAME' $prior
        Write-TimingResult 'FIRST_FRAME' 1 $elapsed $null $null $processId
    }
    for ($i = 1; $i -le $Switches; $i++) {
        Start-Sleep -Seconds 4
        $prior = Get-TimingLines $processId 'CHANNEL_CHANGE' | Select-Object -Last 1
        $key = if ($i % 2) { 166 } else { 167 }
        $null = Invoke-TvCommand "input keyevent $key"
        $elapsed = Wait-Timing $processId 'CHANNEL_CHANGE' $prior
        Write-TimingResult 'CHANNEL_CHANGE' $i $elapsed $null $null $processId
    }
}
