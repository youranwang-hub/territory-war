param([string]$JdkHome = $env:JAVA_HOME, [ValidateSet('local','server','client')][string]$Mode = 'local', [int]$Port = 5050, [string]$Database)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
. (Join-Path $PSScriptRoot 'java-tools.ps1')
$output = Join-Path $root 'build/classes'
New-Item -ItemType Directory -Force -Path $output | Out-Null
& (Join-Path $PSScriptRoot 'setup.ps1')
$sources = @(Get-ChildItem -LiteralPath (Join-Path $root 'src/main/java') -Recurse -Filter '*.java' | ForEach-Object FullName)
& $javac --release 17 -encoding UTF-8 -cp (Join-Path $root 'lib/*') -d $output $sources
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
Copy-Item -Path (Join-Path $root 'src/main/resources/*') -Destination $output -Force
if ($Mode -ne 'local') { & (Join-Path $PSScriptRoot 'setup.ps1') }
$classPath = $output + [IO.Path]::PathSeparator + (Join-Path $root 'lib/*')
if (-not $Database) { $Database = Join-Path $root 'data/territory-war.db' }
switch ($Mode) {
    'local' { & $java -cp $classPath territory.client.PrototypeApp }
    'server' { & $java "-Dterritory.db=$Database" -cp $classPath territory.net.GameServer $Port }
    'client' { & $java -cp $classPath territory.client.NetworkApp }
}
if ($LASTEXITCODE -ne 0) { throw 'Application exited with an error' }
