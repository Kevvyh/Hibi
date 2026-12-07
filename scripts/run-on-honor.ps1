$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$sdkRoot = $env:ANDROID_HOME
if (-not $sdkRoot) { $sdkRoot = $env:ANDROID_SDK_ROOT }
if (-not $sdkRoot) { $sdkRoot = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$adb = Join-Path $sdkRoot 'platform-tools\adb.exe'
$apk = Join-Path $projectRoot 'app\build\outputs\apk\debug\app-debug.apk'

if (-not (Test-Path -LiteralPath $adb)) {
    throw "No encontré ADB en $adb. Instala Android SDK Platform Tools o configura ANDROID_HOME."
}
if (-not $env:JAVA_HOME) {
    $studioJbr = 'C:\Program Files\Android\Android Studio\jbr'
    if (Test-Path -LiteralPath (Join-Path $studioJbr 'bin\java.exe')) { $env:JAVA_HOME = $studioJbr }
}

$devices = & $adb devices -l
$honorLine = $devices | Where-Object { $_ -match 'model:DNY_NX9' -and $_ -match '\sdevice\s' } | Select-Object -First 1
if (-not $honorLine) {
    throw 'No encontré el Honor DNY-NX9 conectado y autorizado. Conéctalo por USB y acepta la depuración USB.'
}
$deviceId = ($honorLine -split '\s+')[0]

Push-Location $projectRoot
try {
    & .\gradlew.bat assembleDebug
    if ($LASTEXITCODE -ne 0) { throw 'La compilación falló.' }

    & $adb -s $deviceId install -r $apk
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo instalar Hibi en el Honor.' }

    & $adb -s $deviceId shell am force-stop com.kevvyh.lifeos
    & $adb -s $deviceId shell am start -n com.kevvyh.lifeos/com.kevvyh.hibi.MainActivity
    if ($LASTEXITCODE -ne 0) { throw 'La instalación terminó, pero no se pudo abrir Hibi.' }

    Write-Host "Hibi quedó abierta en el Honor ($deviceId)."
}
finally {
    Pop-Location
}
