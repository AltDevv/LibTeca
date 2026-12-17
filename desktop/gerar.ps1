param([switch]$Offline)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
Set-Location $root
$jdk = Split-Path (Get-Command jlink.exe).Source
$env:JAVA_HOME = Split-Path $jdk
$work = Join-Path $PSScriptRoot ("target\" + [guid]::NewGuid().ToString("N"))
$inputDir = "$work\input"
New-Item -ItemType Directory -Path $inputDir,"$work\backend\src\main\java\com\libteca\desktop" | Out-Null

# Compile only the tracked sources in a fresh directory, never the developer's target or data.
$files = git -c core.quotepath=false ls-files -- backend/mvnw.cmd backend/.mvn/wrapper/maven-wrapper.properties backend/pom.xml backend/src/main/java backend/src/main/resources/db backend/src/main/resources/application-web.properties backend/src/main/resources/application-sqlite.properties backend/src/main/resources/application-mysql.properties frontEnd
if ($LASTEXITCODE -ne 0 -or !$files) { throw 'Execute em um clone Git do LibTeca.' }
foreach ($file in $files) {
    if ($file -like 'frontEnd/tests/*') { continue }
    $dest = Join-Path $work $file
    [IO.Directory]::CreateDirectory((Split-Path $dest)) | Out-Null
    Copy-Item -LiteralPath $file -Destination $dest
}
Copy-Item backend/src/main/resources/application-example.properties "$work\backend\src\main\resources\application.properties"
Copy-Item "$PSScriptRoot\DesktopApp.java" "$work\backend\src\main\java\com\libteca\desktop"
Push-Location "$work\backend"
try {
    $options = @('-q','-Dmaven.test.skip=true','-Dstart-class=com.libteca.desktop.DesktopApp','package')
    if ($Offline) { $options += '-o' }
    & .\mvnw.cmd @options
    if ($LASTEXITCODE) { throw 'Falha no Maven.' }
    Copy-Item target/backend-*.jar "$inputDir\libteca.jar"
} finally { Pop-Location }
$manifest = tar.exe -xOf "$inputDir\libteca.jar" META-INF/MANIFEST.MF
if ($manifest -notcontains 'Start-Class: com.libteca.desktop.DesktopApp') { throw 'Entrada desktop ausente.' }

$dist = "$work\dist\LibTeca"
New-Item -ItemType Directory -Path "$dist\app" | Out-Null
Copy-Item "$inputDir\libteca.jar" "$dist\app"
$net = "$env:windir\Microsoft.NET\Framework64\v4.0.30319"
& "$net\csc.exe" /nologo /target:winexe /platform:x64 /optimize+ "/out:$dist\LibTeca.exe" "/win32icon:$PSScriptRoot\LibTeca.ico" "/resource:$PSScriptRoot\Painel.xaml,Painel.xaml" "/reference:$net\WPF\PresentationFramework.dll" "/reference:$net\WPF\PresentationCore.dll" "/reference:$net\WPF\WindowsBase.dll" "/reference:$net\System.Xaml.dll" "$PSScriptRoot\Painel.cs"
if ($LASTEXITCODE) { throw 'Falha ao compilar o painel WPF.' }
& "$jdk\jlink.exe" --output "$dist\runtime" --strip-debug --no-header-files --no-man-pages --add-modules java.se,jdk.unsupported,jdk.crypto.ec,jdk.charsets,jdk.localedata,jdk.zipfs,jdk.naming.dns,jdk.management,jdk.security.auth
if ($LASTEXITCODE) { throw 'Falha no jlink.' }
Copy-Item "$PSScriptRoot\LEIA-ME.txt" "$work\dist\LibTeca"
Copy-Item banco/schema-mysql.sql "$work\dist\LibTeca"
$zip = "$PSScriptRoot\target\LibTeca-Windows.zip"
tar.exe -a -cf "$work\LibTeca-Windows.zip" -C "$work\dist" LibTeca
if ($LASTEXITCODE) { throw 'Falha ao compactar.' }
Move-Item -LiteralPath "$work\LibTeca-Windows.zip" -Destination $zip -Force
Write-Host "Aplicativo: $work\dist\LibTeca\LibTeca.exe"
Write-Host "ZIP: $zip"
('#define Build "target\' + (Split-Path $work -Leaf) + '"') | Set-Content "$PSScriptRoot\target\pacote.iss" -Encoding ascii
$compiler = Get-ChildItem 'C:\Program Files*\Inno Setup *\ISCC.exe',"$env:LOCALAPPDATA\Programs\Inno Setup *\ISCC.exe" -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1
if ($compiler) {
    & $compiler.FullName /Q "$PSScriptRoot\LibTeca.iss"
    if ($LASTEXITCODE) { throw 'Falha no Inno Setup.' }
    Write-Host "Instalador: $PSScriptRoot\target\LibTeca-Setup.exe"
} else {
    Write-Warning 'Para gerar o instalador, abra desktop\LibTeca.iss no Inno Setup e pressione Ctrl+F9.'
}
