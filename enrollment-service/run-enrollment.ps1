while ($true) {
    Write-Host 'Starting enrollment-service...'
    mvn spring-boot:run
    Write-Host 'enrollment-service crashed. Waiting 10 seconds before restart...'
    Start-Sleep -Seconds 10
}
