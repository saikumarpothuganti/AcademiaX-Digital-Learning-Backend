while ($true) {
    Write-Host 'Starting course-service...'
    mvn spring-boot:run
    Write-Host 'course-service crashed. Waiting 10 seconds before restart...'
    Start-Sleep -Seconds 10
}
