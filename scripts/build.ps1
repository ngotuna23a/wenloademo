param(
    [Parameter(Mandatory = $true)][string]$TomcatHome,
    [string]$JdbcJar,
    [string]$OutputDirectory = 'dist'
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$servletApi = Join-Path $TomcatHome 'lib/servlet-api.jar'
if (!(Test-Path -LiteralPath $servletApi)) { throw 'Missing Servlet API. Use a javax.servlet compatible Tomcat installation.' }
if (!$JdbcJar) {
    $JdbcJar = Join-Path $projectRoot 'web/WEB-INF/lib/mysql-connector-j-8.3.0.jar'
    if (!(Test-Path -LiteralPath $JdbcJar)) {
        $JdbcJar = Join-Path $projectRoot 'build/web/WEB-INF/lib/mysql-connector-j-8.3.0.jar'
    }
}
if (!(Test-Path -LiteralPath $JdbcJar)) { throw 'Provide -JdbcJar with the existing MySQL Connector/J jar.' }
$stage = Join-Path ([IO.Path]::GetTempPath()) ('webbanloa-build-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $stage | Out-Null
Copy-Item -Path (Join-Path $projectRoot 'web/*') -Destination $stage -Recurse
$classes = Join-Path $stage 'WEB-INF/classes'
$lib = Join-Path $stage 'WEB-INF/lib'
New-Item -ItemType Directory -Force -Path $classes, $lib | Out-Null
$sources = @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'src/java') -Recurse -Filter '*.java' | ForEach-Object FullName)
& javac --release 17 -encoding UTF-8 -Xlint:unchecked -cp $servletApi -d $classes $sources
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed.' }
Copy-Item -LiteralPath $JdbcJar -Destination (Join-Path $lib 'mysql-connector-j-8.3.0.jar')
if (![IO.Path]::IsPathRooted($OutputDirectory)) { $OutputDirectory = Join-Path $projectRoot $OutputDirectory }
New-Item -ItemType Directory -Force -Path $OutputDirectory | Out-Null
$war = Join-Path $OutputDirectory 'Webbanloa.war'
& jar --create --file $war -C $stage .
if ($LASTEXITCODE -ne 0) { throw 'WAR packaging failed.' }
Write-Output "WAR: $war"
Write-Output "Staging: $stage"
