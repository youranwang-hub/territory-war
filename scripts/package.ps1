param([string]$Output = 'output/territory-war-source.zip')
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$destination = if ([IO.Path]::IsPathRooted($Output)) { $Output } else { Join-Path $root $Output }
New-Item -ItemType Directory -Force -Path (Split-Path $destination -Parent) | Out-Null
$paths = @('src','scripts','docs','lib','README.md','.gitignore','课程项目报告模版.docx') | ForEach-Object { Join-Path $root $_ }
# Deliberately select source/dependencies only: never include accounts, tokens or test databases.
Compress-Archive -LiteralPath $paths -DestinationPath $destination -Force
Write-Output $destination
