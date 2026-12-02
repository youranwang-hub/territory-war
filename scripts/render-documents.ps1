param([Parameter(Mandatory=$true)][string[]]$Documents, [Parameter(Mandatory=$true)][string]$OutputDirectory)
$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force -Path $OutputDirectory | Out-Null
$outputRoot = (Resolve-Path -LiteralPath $OutputDirectory).Path
$renderWord = $null
try {
    $renderWord = New-Object -ComObject Word.Application
    $renderWord.Visible = $false
    $renderWord.DisplayAlerts = 0
    $renderWord.AutomationSecurity = 3
    foreach ($source in $Documents) {
        $inputDocument = $null
        try {
            $sourcePath = (Resolve-Path -LiteralPath $source).Path
            $pdfPath = Join-Path $outputRoot (([IO.Path]::GetFileNameWithoutExtension($sourcePath)) + '.pdf')
            $inputDocument = $renderWord.Documents.Open($sourcePath, $false, $true)
            $inputDocument.ExportAsFixedFormat($pdfPath, 17)
            Write-Output $pdfPath
        } finally { if ($inputDocument) { $inputDocument.Close(0) } }
    }
} finally { if ($renderWord) { $renderWord.Quit() } }
