$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$env:JAVA_HOME=(Get-ChildItem tools -Directory -Filter 'jdk*' | Select-Object -First 1).FullName
$java=Join-Path $env:JAVA_HOME 'bin'
$sdk=(Resolve-Path tools/android).Path
$bt=Join-Path $sdk 'build-tools/35.0.0'
$android=Join-Path $sdk 'platforms/android-35/android.jar'
New-Item -ItemType Directory -Force build,build/generated,build/classes,build/dex | Out-Null
function Check { if($LASTEXITCODE -ne 0){throw "Build failed with exit $LASTEXITCODE"} }
& "$bt/aapt2.exe" compile --dir app/src/main/res -o build/resources.zip; Check
& "$bt/aapt2.exe" link -I $android --manifest app/src/main/AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 34 --version-code 8 --version-name 1.7 --java build/generated -A app/src/main/assets -o build/unsigned.apk build/resources.zip; Check
$sources=@(Get-ChildItem app/src/main/java,build/generated -Recurse -Filter '*.java' | ForEach-Object FullName)
& "$java/javac.exe" -encoding UTF-8 -source 8 -target 8 -classpath $android -d build/classes $sources; Check
& "$java/jar.exe" cf build/classes.jar -C build/classes .; Check
& "$bt/d8.bat" --lib $android --min-api 26 --output build/dex build/classes.jar; Check
& "$java/jar.exe" uf build/unsigned.apk -C build/dex classes.dex; Check
& "$bt/zipalign.exe" -f 4 build/unsigned.apk build/aligned.apk; Check
if(!(Test-Path build/debug.keystore)){ & "$java/keytool.exe" -genkeypair -keystore build/debug.keystore -storepass android -keypass android -alias dailybloons -dname 'CN=Daily Bloons' -keyalg RSA -keysize 2048 -validity 10000; Check }
& "$bt/apksigner.bat" sign --ks build/debug.keystore --ks-pass pass:android --key-pass pass:android --out DailyBloons.apk build/aligned.apk; Check
& "$bt/apksigner.bat" verify --verbose DailyBloons.apk; Check








