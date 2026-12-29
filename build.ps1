$ErrorActionPreference='Stop'
$bt='C:\Android\Sdk\build-tools\34.0.0'
$jar='C:\Android\Sdk\platforms\android-34\android.jar'
function Assert-BuildSuccess {if ($LASTEXITCODE -ne 0){throw "Build failed"}}
New-Item -ItemType Directory -Force build/classes,Distribution | Out-Null
& "$bt\aapt2.exe" compile --dir res -o build/res.zip
Assert-BuildSuccess
& "$bt\aapt2.exe" link -I $jar --manifest AndroidManifest.xml --java build -o build/base.apk build/res.zip
Assert-BuildSuccess
javac -encoding UTF-8 --release 8 -classpath $jar -d build/classes build/com/ghanem/chargeme/R.java src/*.java
Assert-BuildSuccess
jar cf build/code.jar -C build/classes .
Assert-BuildSuccess
& "$bt\d8.bat" --lib $jar --min-api 26 --output build build/code.jar
Assert-BuildSuccess
jar uf build/base.apk -C build classes.dex
Assert-BuildSuccess
& "$bt\zipalign.exe" -f 4 build/base.apk build/aligned.apk
Assert-BuildSuccess
if(!(Test-Path build/test.jks)){
keytool -genkeypair -keystore build/test.jks -alias charge -storepass android -keypass android -keyalg RSA -validity 10000 -dname "CN=Charge Me Test"
Assert-BuildSuccess
}
& "$bt\apksigner.bat" sign --ks build/test.jks --ks-pass pass:android --out Distribution/ChargeMe-1.0.apk build/aligned.apk
Assert-BuildSuccess
& "$bt\apksigner.bat" verify --verbose Distribution/ChargeMe-1.0.apk
Assert-BuildSuccess
Compress-Archive -Path src,res,AndroidManifest.xml,build.ps1 -DestinationPath Distribution/ChargeMe-source-1.0.zip -Force
