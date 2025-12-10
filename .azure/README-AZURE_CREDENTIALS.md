How to create `AZURE_CREDENTIALS` secret for GitHub Actions

1. Create the client secret in the Azure Portal

   - Go to Azure Active Directory -> App registrations -> select your app (e.g., `jwebdemo`).
   - Certificates & secrets -> New client secret -> create and copy the _Value_ (this is `clientSecret`).

2. Collect the other values

   - `clientId`: Application (client) ID from App registration -> Overview
   - `tenantId`: Directory (tenant) ID from App registration -> Overview
   - `subscriptionId`: from Subscriptions in the Portal

3. Fill the example JSON file `.azure/azure-credentials.example.json` with the four values above.

4. Add the JSON as the `AZURE_CREDENTIALS` secret in GitHub

   - Repo -> Settings -> Secrets and variables -> Actions -> New repository secret
   - Name: `AZURE_CREDENTIALS`
   - Value: paste the entire JSON contents (no extra characters)

5. Add these extra repository secrets as well:
   - `AZURE_RESOURCE_GROUP` = your resource group name
   - `AZURE_WEBAPP_NAME` = your App Service name

Security notes

- Do not commit the filled JSON to the repository. Commit only the example file with placeholders.
- Rotate client secrets periodically. Remove unused service principals and secrets.

Quick local test (optional)

- With the filled JSON file, you can test locally with `az` CLI:

```powershell
$json = Get-Content .\.azure\azure-credentials.example.json -Raw | ConvertFrom-Json
az login --service-principal --username $json.clientId --password $json.clientSecret --tenant $json.tenantId
az account show --query "{name:name, id:id, tenantId:tenantId}" -o json
```

If the `az login` step succeeds, your SP credentials are valid and can be used by GitHub Actions.
