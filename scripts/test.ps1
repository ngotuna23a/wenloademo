param([Parameter(Mandatory = $true)][string]$TomcatHome)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$servletApi = Join-Path $TomcatHome 'lib/servlet-api.jar'
if (!(Test-Path -LiteralPath $servletApi)) { throw 'Missing Servlet API jar.' }
$output = Join-Path ([IO.Path]::GetTempPath()) ('webbanloa-tests-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $output | Out-Null
$sources = @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'src/java') -Recurse -Filter '*.java' | ForEach-Object FullName)
$tests = @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'test') -Recurse -Filter '*.java' | ForEach-Object FullName)
if ($tests.Count -eq 0) { throw 'No tests found.' }
& javac --release 17 -encoding UTF-8 -Xlint:unchecked -cp $servletApi -d $output ($sources + $tests)
if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed.' }
& java -cp "$output;$servletApi" controller.RegressionTests
if ($LASTEXITCODE -ne 0) { throw 'Regression tests failed.' }
& java -cp "$output;$servletApi" model.ShopBotTests
if ($LASTEXITCODE -ne 0) { throw 'Shop bot tests failed.' }
& java -cp "$output;$servletApi" model.BotQualityTests
if ($LASTEXITCODE -ne 0) { throw 'Bot quality corpus failed.' }
& java -cp "$output;$servletApi" model.BotIntentTests
if ($LASTEXITCODE -ne 0) { throw 'Bot intent tests failed.' }
& java -cp "$output;$servletApi" model.ColdConnectionTests
if ($LASTEXITCODE -ne 0) { throw 'Cold connection tests failed.' }
$previousServerless = $env:SHOP_SERVERLESS
try {
    $env:SHOP_SERVERLESS = 'true'
    & java -cp "$output;$servletApi" controller.ServerlessTests
    if ($LASTEXITCODE -ne 0) { throw 'Serverless tests failed.' }
} finally { $env:SHOP_SERVERLESS = $previousServerless }
