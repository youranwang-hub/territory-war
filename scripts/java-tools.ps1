# Prefer JAVA_HOME, then a real JDK on PATH (Oracle's forwarding stubs may be stale).
if (-not $JdkHome) {
    $compiler = Get-Command javac -All -ErrorAction SilentlyContinue |
        Where-Object { $_.Source -match '[\\/]bin[\\/]javac.exe$' } | Select-Object -First 1
    if ($compiler) { $JdkHome = Split-Path (Split-Path $compiler.Source -Parent) -Parent }
}
if ($JdkHome) {
    $javac = Join-Path $JdkHome 'bin/javac.exe'
    $java = Join-Path $JdkHome 'bin/java.exe'
} else { $javac = 'javac'; $java = 'java' }
