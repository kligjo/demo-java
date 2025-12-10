param(
  [string]$ResourceGroup = $env:AZURE_RESOURCE_GROUP,
  [string]$WebAppName = $env:AZURE_WEBAPP_NAME,
  [string]$Artifact = "target/demo-0.0.1-SNAPSHOT.jar"
)

if (-not $ResourceGroup -or -not $WebAppName) {
  Write-Error "AZURE_RESOURCE_GROUP and AZURE_WEBAPP_NAME must be set (or passed as parameters)."
  exit 1
}

Write-Host "Building artifact..."
& .\mvnw.cmd -DskipTests package
if ($LASTEXITCODE -ne 0) {
  Write-Error "Build failed; aborting deploy."
  exit $LASTEXITCODE
}

if (-not (Test-Path $Artifact)) {
  Write-Error "Artifact not found: $Artifact"
  exit 1
}

Write-Host "Deploying $Artifact to webapp '$WebAppName' in resource group '$ResourceGroup'..."
az webapp deploy --resource-group $ResourceGroup --name $WebAppName --src-path $Artifact --type jar
if ($LASTEXITCODE -ne 0) {
  Write-Error "az webapp deploy failed (exit $LASTEXITCODE)."
  exit $LASTEXITCODE
}

Write-Host "Deployment finished. Open https://$WebAppName.azurewebsites.net to verify."