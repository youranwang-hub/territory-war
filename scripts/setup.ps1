$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$libraryRoot = Join-Path $projectRoot 'lib'
New-Item -ItemType Directory -Force -Path $libraryRoot | Out-Null
$artifacts = @(
    @{ File = 'sqlite-jdbc-3.54.1.0.jar'; Maven = 'org/xerial/sqlite-jdbc/3.54.1.0'; Hash = 'F8DCE420A6016278497F4F0560F65602B9DB858DE141B541CF91A4644EBE4639' },
    @{ File = 'slf4j-api-1.7.36.jar'; Maven = 'org/slf4j/slf4j-api/1.7.36'; Hash = 'D3EF575E3E4979678DC01BF1DCCE51021493B4D11FB7F1BE8AD982877C16A1C0' },
    @{ File = 'slf4j-nop-1.7.36.jar'; Maven = 'org/slf4j/slf4j-nop/1.7.36'; Hash = 'C214958B07816CB4412B30C7BDBD4308FFDC6BA2A83767B8F3A9229CBD9274D6' },
    @{ File = 'pdfbox-3.0.8.jar'; Maven = 'org/apache/pdfbox/pdfbox/3.0.8'; Hash = '97647CFBDE61EBCFC06B4CF8C9B0FFCAAEE073396ECEB4A7F6836A9B9128903C' },
    @{ File = 'fontbox-3.0.8.jar'; Maven = 'org/apache/pdfbox/fontbox/3.0.8'; Hash = 'A1915C24E3EDBE0ECEC93896DFBF6D41427810B663ADE97BD4E8BAE86EC3FDAB' },
    @{ File = 'pdfbox-io-3.0.8.jar'; Maven = 'org/apache/pdfbox/pdfbox-io/3.0.8'; Hash = '36A0E04001010B4C764857817412B96339930B19755E728959805CC0352061B2' },
    @{ File = 'commons-logging-1.3.5.jar'; Maven = 'commons-logging/commons-logging/1.3.5'; Hash = '6D7A744E4027649FBB50895DF9497D109F98C766A637062FE8D2EABBB3140BA4' }
)
foreach ($artifact in $artifacts) {
    $destination = Join-Path $libraryRoot $artifact.File
    if ((Test-Path -LiteralPath $destination) -and (Get-FileHash -LiteralPath $destination -Algorithm SHA256).Hash -eq $artifact.Hash) { continue }
    $download = "$destination.download"
    $url = 'https://repo.maven.apache.org/maven2/' + $artifact.Maven + '/' + $artifact.File
    Write-Host ('Downloading ' + $artifact.File)
    Invoke-WebRequest -Uri $url -OutFile $download -TimeoutSec 60
    if ((Get-FileHash -LiteralPath $download -Algorithm SHA256).Hash -ne $artifact.Hash) { throw ('Dependency checksum mismatch: ' + $artifact.File) }
    Move-Item -LiteralPath $download -Destination $destination -Force
}
