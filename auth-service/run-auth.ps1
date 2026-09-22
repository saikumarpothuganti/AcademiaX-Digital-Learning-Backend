while ($true) {
    Write-Host 'Starting auth-service...'
    mvn spring-boot:run
    Write-Host 'auth-service crashed. Waiting 10 seconds before restart...'
    Start-Sleep -Seconds 10
}
