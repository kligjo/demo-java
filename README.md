# Demo Java Spring Boot Application

Spring Boot 3.4.0 application with Azure Blob Storage, Service Bus, and Azure AD authentication.

## Architecture

```
File Upload → Azure Blob Storage → Azure Function (Blob Trigger)
                                          ↓
                                   Service Bus Queue
                                          ↓
                              Spring Boot API (On-Demand Check)
                                          ↑
                                  Azure AD Authentication
```

## Features

- **Azure AD Authentication**: OAuth2 login with Microsoft Entra ID
- **File Upload**: Upload files to Azure Blob Storage
- **Blob Listing**: View all uploaded files with comments
- **Comments**: Add comments to specific files (stored locally)
- **Notifications**: Azure Function detects blob uploads and sends notifications to Service Bus
- **On-Demand Check**: Manually retrieve notifications from Service Bus queue

## Tech Stack

- Spring Boot 3.4.0
- Java 21
- Azure Blob Storage SDK 12.21.0
- Azure Service Bus SDK 7.15.0
- Azure AD Spring Cloud Starter 5.18.0
- Spring Security with OAuth2
- Thymeleaf
- GitHub Actions (CI/CD)

## Azure Resources

- **App Service**: `docprocessor-java` (Linux)
- **Storage Account**: `storjavaexample` (container: `files`)
- **Function App**: `func-blob-processor-example`
- **Service Bus**: `sb-java-demo` (queue: `blob-notifications`)
- **App Registration**: Azure AD OAuth2 app
- **Resource Group**: `rg-az-Java-example`
- **Region**: `westeurope`

## API Endpoints

### Document Upload

```http
POST /api/documents
Content-Type: multipart/form-data

file: <binary>
```

### Health Check

```http
GET /api/documents/health
```

### List Blobs (UI)

```http
GET /blobs
```

### Add Comment

```http
POST /blobs/comment
Content-Type: application/x-www-form-urlencoded

fileName=<filename>&comment=<comment>
```

### Check Notifications

```http
GET /api/notifications/check?maxMessages=10&timeoutSeconds=5
```

Retrieves pending notifications from Service Bus queue.

**Parameters:**

- `maxMessages` (optional, default: 10) - Maximum number of messages to retrieve
- `timeoutSeconds` (optional, default: 5) - Timeout for receiving messages

**Returns:** JSON array of notification messages

## Configuration

### Azure AD Authentication

1. **Azure Portal → Microsoft Entra ID → App registrations**

   - Create new app registration
   - Add redirect URIs:
     - `http://localhost:8080/login/oauth2/code/azure` (local)
     - `https://docprocessor-java.azurewebsites.net/login/oauth2/code/azure` (production)
   - Create client secret
   - Note: Client ID, Tenant ID, Client Secret

2. **App Service Configuration** (Azure Portal):

   ```
   AZURE_CLIENT_ID=<your-client-id>
   AZURE_TENANT_ID=<your-tenant-id>
   AZURE_CLIENT_SECRET=<your-client-secret>
   ```

3. **To disable authentication**, set in application.properties:
   ```properties
   spring.cloud.azure.active-directory.enabled=false
   ```

### Application Settings (Azure Portal)

Required settings in App Service Configuration:

```
AZURE_STORAGE_CONNECTION_STRING=<storage-connection-string>
azure.storage.container=files
AZURE_SERVICEBUS_CONNECTION_STRING=<service-bus-connection-string>
AZURE_CLIENT_ID=<azure-ad-client-id>
AZURE_TENANT_ID=<azure-ad-tenant-id>
AZURE_CLIENT_SECRET=<azure-ad-client-secret>
```

### Local Development

Create `application.properties`:

```properties
AZURE_STORAGE_CONNECTION_STRING=<your-connection-string>
azure.storage.container=files
AZURE_SERVICEBUS_CONNECTION_STRING=<your-connection-string>
server.port=8080

# Azure AD Authentication (for local testing)
spring.cloud.azure.active-directory.enabled=true
spring.cloud.azure.active-directory.profile.tenant-id=<your-tenant-id>
spring.cloud.azure.active-directory.credential.client-id=<your-client-id>
spring.cloud.azure.active-directory.credential.client-secret=<your-client-secret>
```

## Build & Run

### Local

```bash
./mvnw clean package
./mvnw spring-boot:run
```

### Deploy

Push to `main` branch - GitHub Actions automatically builds and deploys to Azure.

## Workflow

1. Upload file via `/api/documents` or directly to Blob Storage
2. Azure Function (blob trigger) detects upload
3. Function sends notification to Service Bus queue `blob-notifications`
4. Messages accumulate in queue
5. Call `/api/notifications/check` to retrieve and process notifications
6. Messages are removed from queue after successful retrieval

## Notes

- Comments are stored locally in `blob-comments.txt` (not persistent across deployments)
- Notifications are pulled on-demand, not continuously polled
- Service Bus messages persist until explicitly retrieved
- Function App must be running for blob trigger to work
