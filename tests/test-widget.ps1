param(
    [switch]$Full,
    [string]$Maven = 'mvn.cmd',
    [string]$Repository = (Join-Path $HOME '.m2/repository')
)

$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
$env:JAVA_HOME = (Get-ChildItem tools -Directory -Filter 'jdk*' | Select-Object -First 1).FullName
$bin = Join-Path $env:JAVA_HOME 'bin'
$android = 'tools/android/platforms/android-35/android.jar'
$check = Join-Path $PWD 'build/widget-check'
$lib = Join-Path $check 'lib'
$classes = Join-Path $check 'classes'
$repo = [System.IO.Path]::GetFullPath($Repository)

if (!(Test-Path 'build/classes/com/dailybloons/widget/WidgetCard.class')) {
    throw 'Build the APK with build.ps1 first.'
}
New-Item -ItemType Directory -Force $lib, "$classes/com/android/tools", "$check/screens" | Out-Null
& $Maven -q -f tests/pom.xml "-Dmaven.repo.local=$repo" org.apache.maven.plugins:maven-dependency-plugin:3.7.0:copy-dependencies "-DoutputDirectory=$lib"
if ($LASTEXITCODE) { throw 'Test dependency resolution failed.' }

# The two AndroidX dependencies are AAR files. Load their Java classes on the test classpath.
Add-Type -AssemblyName System.IO.Compression.FileSystem
foreach ($aar in Get-ChildItem $lib -Filter '*.aar') {
    $archive = [System.IO.Compression.ZipFile]::OpenRead($aar.FullName)
    try {
        $entry = $archive.GetEntry('classes.jar')
        if ($entry) {
            [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, "$lib/$($aar.BaseName).jar", $true)
        }
    } finally { $archive.Dispose() }
}

# Load resources from the same package the launcher receives.
$root = $PWD.Path.Replace('\','/')
$config = @"
android_merged_manifest=$root/app/src/main/AndroidManifest.xml
android_merged_resources=$root/app/src/main/res
android_merged_assets=$root/app/src/main/assets
android_resource_apk=$root/DailyBloons.apk
android_custom_package=com.dailybloons.widget
"@
[System.IO.File]::WriteAllText("$classes/com/android/tools/test_config.properties", $config)
$cp = "$classes;build/classes;$lib/*;$android"
& "$bin/javac.exe" -encoding UTF-8 -classpath $cp -d $classes tests/WidgetCheck.java tests/LessonCheck.java
if ($LASTEXITCODE) { throw 'Test compilation failed.' }
$mode = if ($Full) { 'full' } else { 'sample' }
& "$bin/java.exe" -Xmx1600m "-Dmode=$mode" "-Dmaven.repo.local=$repo" '-Drobolectric.dependency.repo.url=https://repo.maven.apache.org/maven2' -cp $cp org.junit.runner.JUnitCore com.dailybloons.widget.WidgetCheck com.dailybloons.widget.LessonCheck
if ($LASTEXITCODE) { throw 'Widget checks failed.' }
