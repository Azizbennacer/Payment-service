# Charge les variables du fichier .env puis demarre le payment-service.
# Usage:  .\run.ps1

$ErrorActionPreference = "Stop"
Set-Location -Path $PSScriptRoot

$envFile = Join-Path $PSScriptRoot ".env"
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
            $key, $value = $line.Split("=", 2)
            [Environment]::SetEnvironmentVariable($key.Trim(), $value.Trim(), "Process")
        }
    }
    Write-Host "Variables chargees depuis .env" -ForegroundColor Green
} else {
    Write-Host "Aucun fichier .env trouve - les fournisseurs ne seront pas configures." -ForegroundColor Yellow
}

$env:JAVA_HOME = "C:\Users\mabennaceur\AppData\Local\jdks\jdk-21.0.10"
.\mvnw.cmd spring-boot:run
