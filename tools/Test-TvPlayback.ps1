# Run while a test stream is playing on the emulator. Only read app health data.
[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [ValidatePattern('^emulator-[0-9]+$')]
    [string]$Serial,
    [ValidateRange(1, 86400)]
    [int]$DurationSeconds = 120,
    [ValidateRange(1, 600)]
    [int]$IntervalSeconds = 30,
    [switch]$RequireVideo
)

$ErrorActionPreference = 'Stop'
$package = 'com.rusty24h.vortixtv'
$adb = (Get-Command adb.exe -ErrorAction Stop).Source
function Get-EmulatorReport {
    param([string[]]$Arguments)
    $result = & $adb -s $Serial shell @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Emulator command failed on $Serial" }
    return ($result -join "`n")
}
function Get-ReportNumber {
    param([string]$Report, [string]$Pattern)
    if ($Report -match $Pattern) { return [long]$Matches[1] }
    return $null
}

# Android 16 exposes the last ~2 seconds of SurfaceView presentations. These
# short samples complement the continuous decoder counters, which include
# frames handed to the compositor that might never reach the display.
function Get-VideoSurfaceSample {
    $layers = Get-EmulatorReport @('dumpsys', 'SurfaceFlinger', '--list')
    $pattern = '([0-9a-fA-F]+ SurfaceView\[' + [regex]::Escape($package) + '/com\.example\.MainActivity\]\(BLAST\)#\d+)'
    if ($layers -notmatch $pattern) { return }
    $layer = '"' + $Matches[1] + '"'
    $stats = Get-EmulatorReport @('dumpsys', 'SurfaceFlinger', '--latency', $layer)
    $times = @(foreach ($line in ($stats -split "`n")) {
        if ($line -match '^\d+\s+(\d+)\s+\d+') {
            $value = [long]$Matches[1]
            if ($value -gt 0 -and $value -lt [long]::MaxValue) { $value }
        }
    })
    if ($times.Count -lt 2 -or $times[-1] -le $times[0]) { return }
    $gaps = 0
    for ($i = 1; $i -lt $times.Count; $i++) {
        if ($times[$i] - $times[$i-1] -gt 25000000) { $gaps++ }
    }
    [pscustomobject]@{
        Fps = [Math]::Round(1e9 * ($times.Count - 1) / ($times[-1] - $times[0]), 3)
        Gaps = $gaps
        Intervals = $times.Count - 1
    }
}

$timer = [System.Diagnostics.Stopwatch]::StartNew()
$initialProcess = Get-EmulatorReport @('pidof', '-s', $package)
if (!$initialProcess) { throw 'Launch VortixTV and start a test stream first.' }
if ($RequireVideo -and ($IntervalSeconds -le 10 -or $DurationSeconds % $IntervalSeconds -ne 0)) {
    throw 'Use a sample interval above ten seconds and a duration divisible by that interval.'
}
$previous = $null
while ($true) {
    $elapsed = [int]$timer.Elapsed.TotalSeconds
    $process = Get-EmulatorReport @('pidof', '-s', $package)
    if ($process -ne $initialProcess) { throw 'VortixTV stopped or restarted during playback.' }
    # Read the presentation timestamps before the more expensive memory dump.
    $surface = Get-VideoSurfaceSample
    $memory = Get-EmulatorReport @('dumpsys', 'meminfo', $package)
    $frames = Get-EmulatorReport @('dumpsys', 'gfxinfo', $package)
    $window = Get-EmulatorReport @('dumpsys', 'window')
    $video = & $adb -s $Serial logcat -d --pid=$process -s VortixVideo:D | Select-Object -Last 1
    $stamp = Get-ReportNumber $video 'at=(\d+)'
    $rendered = Get-ReportNumber $video 'rendered=(\d+)'
    $dropped = Get-ReportNumber $video 'dropped=(\d+)'
    $rate = $null
    if ($previous -and $stamp -gt $previous.Time -and $rendered -ge $previous.Frames) {
        $rate = [Math]::Round(1000.0 * ($rendered - $previous.Frames) / ($stamp - $previous.Time), 3)
    }
    if ($RequireVideo -and (!$stamp -or $video -notmatch 'playing=true' -or
        ($previous -and ($stamp -le $previous.Time -or $rendered -le $previous.Frames)))) {
        throw "Video stopped or counters unavailable at $elapsed seconds. Use a benchmark build and intervals above 10 seconds."
    }
    $previous = @{Time=$stamp; Frames=$rendered}
    # Do not print media metadata, channel information or other apps' windows.
    [pscustomobject]@{
        ElapsedSeconds = $elapsed
        Focused = $window -match ('mCurrentFocus=[^\n]*' + [regex]::Escape($package))
        PssKiB = Get-ReportNumber $memory 'TOTAL PSS:\s*(\d+)'
        JavaKiB = Get-ReportNumber $memory 'Java Heap:\s*(\d+)'
        UiFrames = Get-ReportNumber $frames 'Total frames rendered:\s*(\d+)'
        JankyUiFrames = Get-ReportNumber $frames 'Janky frames:\s*(\d+)'
        SampleMs = $stamp
        PositionMs = Get-ReportNumber $video 'position=(\d+)'
        Playing = $video -match 'playing=true'
        Rendered = $rendered
        Dropped = $dropped
        Skipped = Get-ReportNumber $video 'skipped=(\d+)'
        VideoFps = $rate
        SurfaceFps = $surface.Fps
        SurfaceGapsOver25ms = $surface.Gaps
        SurfaceIntervals = $surface.Intervals
    }
    if ($elapsed -ge $DurationSeconds) { break }
    $remaining = $DurationSeconds - $timer.Elapsed.TotalSeconds
    if ($remaining -gt 0) {
        $next = [Math]::Min($DurationSeconds, $elapsed + $IntervalSeconds)
        $delay = [Math]::Max(0.0, $next - $timer.Elapsed.TotalSeconds)
        Start-Sleep -Milliseconds ([int](1000 * $delay))
    }
}
