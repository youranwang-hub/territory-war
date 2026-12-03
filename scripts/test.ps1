param([string]$JdkHome = $env:JAVA_HOME)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
. (Join-Path $PSScriptRoot 'java-tools.ps1')
& (Join-Path $PSScriptRoot 'setup.ps1')
$output = Join-Path $root 'build/classes'
New-Item -ItemType Directory -Force -Path $output | Out-Null
$sources = @(Get-ChildItem -LiteralPath (Join-Path $root 'src') -Recurse -Filter '*.java' | ForEach-Object FullName)
& $javac --release 17 -encoding UTF-8 -cp (Join-Path $root 'lib/*') -d $output $sources
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
Copy-Item -Path (Join-Path $root 'src/main/resources/*') -Destination $output -Force
$classPath = $output + [IO.Path]::PathSeparator + (Join-Path $root 'lib/*')
& $java -cp $output territory.core.CoreTest
if ($LASTEXITCODE -ne 0) { throw 'Core tests failed' }
& $java -cp $output territory.core.EngineTest
if ($LASTEXITCODE -ne 0) { throw 'Engine tests failed' }
& $java -cp ($output + [IO.Path]::PathSeparator + (Join-Path $root 'lib/*')) territory.core.MapGenerationTest
if ($LASTEXITCODE -ne 0) { throw 'Map generation tests failed' }
& $java -cp $output territory.core.BoostTest
if ($LASTEXITCODE -ne 0) { throw "Boost tests failed" }
& $java -cp $output territory.core.TacticsTest
if ($LASTEXITCODE -ne 0) { throw 'Tactics tests failed' }
& $java '-Djava.awt.headless=true' -cp $output territory.client.HoldInputTest
if ($LASTEXITCODE -ne 0) { throw "Hold input tests failed" }
& $java '-Djava.awt.headless=true' -cp $output territory.client.InputTest
if ($LASTEXITCODE -ne 0) { throw 'Input tests failed' }
& $java '-Djava.awt.headless=true' -cp $output territory.client.UiFlowTest
if ($LASTEXITCODE -ne 0) { throw 'UI flow tests failed' }
& $java '-Djava.awt.headless=true' -cp $output territory.client.PolishTest
if ($LASTEXITCODE -ne 0) { throw 'Polish tests failed' }
& $java '-Djava.awt.headless=true' -cp $output territory.client.ShopPolishTest
if ($LASTEXITCODE -ne 0) { throw 'Shop polish tests failed' }
& $java '-Djava.awt.headless=true' -cp $output territory.client.V3UiTest
if ($LASTEXITCODE -ne 0) { throw 'V3 UI tests failed' }
& $java -cp $classPath territory.account.ShopTest
if ($LASTEXITCODE -ne 0) { throw 'Shop tests failed' }
& $java -cp $classPath territory.account.EconomyTest
if ($LASTEXITCODE -ne 0) { throw 'Economy tests failed' }
& $java -cp $classPath territory.account.RepositoryTest
if ($LASTEXITCODE -ne 0) { throw 'Repository tests failed' }
Push-Location $root
try {
    & $java '-Djava.awt.headless=true' -cp $classPath territory.analysis.AnalysisTest
    if ($LASTEXITCODE -ne 0) { throw 'Analysis/export tests failed' }
} finally { Pop-Location }
& $java -cp $classPath territory.net.ShopNetworkTest
if ($LASTEXITCODE -ne 0) { throw 'Shop network tests failed' }
& $java -cp $classPath territory.net.NetworkTest
if ($LASTEXITCODE -ne 0) { throw 'Network tests failed' }
& $java '-Djava.awt.headless=true' -cp $classPath territory.client.NetworkUiTest
if ($LASTEXITCODE -ne 0) { throw 'Network UI tests failed' }
& $java -cp $classPath territory.net.MatchLoopTest
if ($LASTEXITCODE -ne 0) { throw 'Match loop tests failed' }
& $java -cp $classPath territory.net.ReconnectTest
if ($LASTEXITCODE -ne 0) { throw 'Reconnect tests failed' }
Push-Location $root
try {
    & $java '-Djava.awt.headless=true' -cp $classPath territory.client.RenderTest
    if ($LASTEXITCODE -ne 0) { throw 'Render tests failed' }
    & $java '-Djava.awt.headless=true' -cp $classPath territory.client.ArcadeVisualTest
    if ($LASTEXITCODE -ne 0) { throw 'Arcade layout tests failed' }
} finally { Pop-Location }
