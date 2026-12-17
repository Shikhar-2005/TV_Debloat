# Builds inputs-launcher.apk without Gradle or Android Studio.
# Needs: a JDK (javac, keytool) on PATH, plus Google's
#   build-tools  (https://dl.google.com/android/repository/build-tools_r34-windows.zip)
#   platform 28  (https://dl.google.com/android/repository/platform-28_r06.zip)
# unzipped into $Tools (default: ..\..\tools, outside the repo).
#
# Usage:  powershell -ExecutionPolicy Bypass -File build.ps1 [-Tools <dir>]
param([string]$Tools = (Join-Path $PSScriptRoot "..\..\tools"))
$ErrorActionPreference = "Stop"
$Tools = (Resolve-Path $Tools).Path

$bt = Get-ChildItem $Tools -Directory | Where-Object { Test-Path (Join-Path $_.FullName "aapt2.exe") } | Select-Object -First 1
$plat = Get-ChildItem $Tools -Directory | Where-Object { Test-Path (Join-Path $_.FullName "android.jar") } | Select-Object -First 1
if (-not $bt -or -not $plat) { throw "build-tools or platform not found in $Tools" }
$androidJar = Join-Path $plat.FullName "android.jar"

$src = $PSScriptRoot
$out = Join-Path $src "build"
if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force "$out\classes", "$out\dex" | Out-Null

Write-Host "1/5 manifest"
& "$($bt.FullName)\aapt2.exe" link -o "$out\base.apk" -I $androidJar --manifest "$src\AndroidManifest.xml" --min-sdk-version 28 --target-sdk-version 28
if ($LASTEXITCODE) { throw "aapt2 failed" }

Write-Host "2/5 compile"
$java = Get-ChildItem "$src\src" -Recurse -Filter *.java | ForEach-Object { $_.FullName }
& javac --release 8 -classpath $androidJar -d "$out\classes" -Xlint:-options $java
if ($LASTEXITCODE) { throw "javac failed" }

Write-Host "3/5 dex"
$classes = Get-ChildItem "$out\classes" -Recurse -Filter *.class | ForEach-Object { $_.FullName }
& "$($bt.FullName)\d8.bat" --release --min-api 28 --lib $androidJar --output "$out\dex" $classes
if ($LASTEXITCODE) { throw "d8 failed" }

Write-Host "4/5 package"
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$out\base.apk", "Update")
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, "$out\dex\classes.dex", "classes.dex") | Out-Null
$zip.Dispose()
& "$($bt.FullName)\zipalign.exe" -f -p 4 "$out\base.apk" "$out\aligned.apk"
if ($LASTEXITCODE) { throw "zipalign failed" }

Write-Host "5/5 sign"
$ks = Join-Path $Tools "inputs-launcher.keystore"   # kept outside the repo
if (-not (Test-Path $ks)) {
  $keytool = (Get-Command keytool -ErrorAction SilentlyContinue).Source
  if (-not $keytool) {   # JDK installers often only put java/javac on PATH
    $javaHome = ((cmd /c "java -XshowSettings:properties -version 2>&1") -match 'java.home' | Out-String).Split('=')[1].Trim()
    $keytool = Join-Path $javaHome "bin\keytool.exe"
  }
  & $keytool -genkeypair -keystore $ks -storepass android -keypass android -alias inputs `
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Inputs Launcher" | Out-Null
}
& "$($bt.FullName)\apksigner.bat" sign --ks $ks --ks-pass pass:android --ks-key-alias inputs `
  --out "$src\inputs-launcher.apk" "$out\aligned.apk"
if ($LASTEXITCODE) { throw "apksigner failed" }
Write-Host "Built: $src\inputs-launcher.apk"
