param([switch]$DisposableDb)
$ErrorActionPreference = 'Stop'
if (!$DisposableDb) { throw 'Pass -DisposableDb. This script uses only webloa_redesign_verify at loopback13316.' }
$project = Split-Path $PSScriptRoot -Parent
$classes = Join-Path $project 'build/bot-tests'
New-Item -ItemType Directory -Force -Path $classes | Out-Null
$cp = "C:/xampp/tomcat/lib/servlet-api.jar;$project/web/WEB-INF/lib/mysql-connector-j-8.3.0.jar"
$sources = @(Get-ChildItem -LiteralPath "$project/src/java" -Recurse -Filter '*.java' | ForEach-Object FullName)
& javac --release 17 -encoding UTF-8 -cp $cp -d $classes ($sources + @("$project/test/ShopBotTests.java", "$project/test/ShopBotIT.java"))
if ($LASTEXITCODE -ne 0) { throw 'Bot test compilation failed.' }
& java -cp "$classes;$cp" model.ShopBotTests
if ($LASTEXITCODE -ne 0) { throw 'Bot unit tests failed.' }
$env:DB_URL = 'jdbc:mysql://127.0.0.1:13316/webloa_redesign_verify?useUnicode=true&characterEncoding=UTF-8'
$env:DB_USER = 'root'
$env:DB_PASSWORD = ''
$env:SHOP_BOT_ENABLED = 'true'
& java -cp "$classes;$cp" model.ShopBotIT
if ($LASTEXITCODE -ne 0) { throw 'Bot integration tests failed.' }
