# Demo Java Spring Boot Application

Spring Boot 4.0.0 application with Azure Blob Storage and Service Bus integration.

## Architecture

```
File Upload → Azure Blob Storage → Azure Function (Blob Trigger)
                                          ↓
                                   Service Bus Queue
                                          ↓
                              Spring Boot API (On-Demand Check)
```

## Features

- **File Upload**: Upload files to Azure Blob Storage
- **Blob Listing**: View all uploaded files with comments
- **Comments**: Add comments to specific files (stored locally)
- **Notifications**: Azure Function detects blob uploads and sends notifications to Service Bus
- **On-Demand Check**: Manually retrieve notifications from Service Bus queue

## Tech Stack

- Spring Boot 4.0.0
- Java 21
- Azure Blob Storage SDK 12.21.0
- Azure Service Bus SDK 7.15.0
- Thymeleaf
- GitHub Actions (CI/CD)

## Azure Resources

- **App Service**: `docprocessor-java` (Linux)
- **Storage Account**: `storjavaexample` (container: `files`)
- **Function App**: `func-blob-processor-example`
- **Service Bus**: `sb-java-demo` (queue: `blob-notifications`)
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

### Application Settings (Azure Portal)

Required settings in App Service Configuration:

```
AZURE_STORAGE_CONNECTION_STRING=<storage-connection-string>
azure.storage.container=files
AZURE_SERVICEBUS_CONNECTION_STRING=<service-bus-connection-string>
```

### Local Development

Create `application.properties`:

```properties
AZURE_STORAGE_CONNECTION_STRING=<your-connection-string>
azure.storage.container=files
AZURE_SERVICEBUS_CONNECTION_STRING=<your-connection-string>
server.port=8080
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
