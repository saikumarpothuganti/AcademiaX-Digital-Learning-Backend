while ($true) {
    Write-Host 'Starting payment-service...'
    mvn spring-boot:run
    Write-Host 'payment-service crashed. Waiting 10 seconds before restart...'
    Start-Sleep -Seconds 10
}
