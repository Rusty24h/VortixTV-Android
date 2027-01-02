# Run .\dev-env.ps1 to configure the current PowerShell session.
$javaHome = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { 'D:\Andriod-Emu\jbr' }
$sdkHome = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { 'D:\Android\Sdk' }
if (!(Test-Path "$javaHome\bin\javac.exe")) {
    throw 'Set JAVA_HOME to the JDK installation directory.'
}
if (!(Test-Path "$sdkHome\platform-tools\adb.exe")) {
    throw 'Set ANDROID_HOME to the Android SDK directory containing platform-tools.'
}
$env:JAVA_HOME = $javaHome
$env:ANDROID_HOME = $sdkHome
$tools = @("$javaHome\bin", "$sdkHome\platform-tools", "$sdkHome\emulator")
$env:Path = ($tools + ($env:Path -split ';' | Where-Object { $_ -notin $tools })) -join ';'
