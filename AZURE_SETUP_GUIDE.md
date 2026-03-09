# Azure Deployment Setup Guide

This document outlines all recomended the steps taken to configure the Java Spring Boot application for Azure deployment with GitHub Actions CI/CD, Azure Blob Storage integration, and containerization.

---

## Overview

**Application**: Spring Boot 3.4.0 Java 21 REST API with document upload functionality
**Deployment Target**: Azure App Service (Linux, Java SE 21)
**Storage**: Azure Blob Storage for document persistence
**Messaging**: Azure Service Bus for async notifications
**Serverless**: Azure Function with Blob Trigger
**Authentication**: Azure AD (Microsoft Entra ID) with OAuth2
**CI/CD**: GitHub Actions with Service Principal authentication
**Container Registry**: Azure Container Registry (ACR)

---

## Architecture & Services

```
┌─────────────────────────────────────────────────────┐
│                 GitHub Repository                   │
│        (Java 21 Spring Boot Application)            │
└────────────────────┬────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────┐
│          GitHub Actions CI/CD Workflow              │
│  (Build, Test, Package, Deploy)                     │
│  Auth: Service Principal (AZURE_CREDENTIALS)        │
└────────────────────┬────────────────────────────────┘
                     │
         ┌───────────┴──────────┐
         ▼                      ▼
┌──────────────────┐   ┌──────────────────────┐
│  Azure Container │   │ Azure App Service    │
│  Registry (ACR)  │   │ (Java 21 runtime)    │
│  (demo-java img) │   │ (docprocessor-java)  │
└──────────────────┘   └──────────┬───────────┘
                                  │
                                  ▼
                        ┌──────────────────────┐
                        │ Azure Blob Storage   │
                        │ (files container)    │
                        │ (storjavaexample)    │
                        └──────────┬───────────┘
                                  │
                        ┌─────────┴─────────┐
                        │                   │
                        ▼                   ▼
              ┌──────────────────┐  ┌──────────────────┐
              │ Azure Function   │  │  Azure Service   │
              │ (Blob Trigger)   │──▶│  Bus Queue       │
              │ func-blob-       │  │  (blob-          │
              │ processor-       │  │  notifications)  │
              │ example          │  │                  │
              └──────────────────┘  └────────┬─────────┘
                                              │
                                              ▼
                                    ┌─────────────────────┐
                                    │  Spring Boot API    │
                                    │  (On-Demand Check)  │
                                    │  GET /api/          │
                                    │  notifications/     │
                                    │  check              │
                                    └─────────────────────┘
```

**Flow:**

1. User uploads file → Spring Boot → Azure Blob Storage
2. Blob trigger → Azure Function detects upload
3. Function sends notification → Service Bus Queue
4. Messages accumulate in queue
5. User calls `/api/notifications/check` → Spring Boot retrieves messages
6. Messages logged and removed from queue

---

## Step 1: Azure Resource Group Creation

**Service**: Azure Resource Group
**Role**: Container for all resources
**Status**: Created manually via Portal

1. Navigate to Azure Portal → Resource Groups
2. Click "Create"
3. Set name (e.g., `demo-rg`) and region (e.g., West Europe)
4. Click Create

---

## Step 2: Azure Storage Account & Blob Storage

**Service**: Azure Blob Storage
**Purpose**: Store uploaded documents from the application
**Authentication**: Connection String (Account Key-based)

### Steps:

1. In Resource Group, click "Create" → search "Storage Account"
2. **Basics**:
   - Account name: `storjavaexample`
   - Location: Same as resource group
   - Performance: Standard
   - Redundancy: LRS (for demo)
3. **Networking**: Default (Public endpoint)
4. Create storage account

### Container Setup:

1. Navigate to created storage account → Containers
2. Click "+" → New container
3. Name: `files`
4. Access level: Private
5. Create

### Get Connection String:

1. Storage Account → Access keys
2. Copy **Connection string** (Key 1)
3. Format: `DefaultEndpointsProtocol=https;AccountName=storjavaexample;AccountKey=...;EndpointSuffix=core.windows.net`

---

## Step 3: App Service (Java 21)

**Service**: Azure App Service
**Purpose**: Host the Spring Boot application
**Runtime**: Java SE 21, Linux

### Steps:

1. In Resource Group, click "Create" → search "App Service"
2. **Basics**:
   - Name: `docprocessor-java`
   - Publish: Code
   - Runtime stack: Java 21
   - Operating System: Linux
   - App Service Plan: Create new (S1 recommended for demo)
3. Create

### Configuration:

1. Navigate to App Service → Configuration
2. Add app settings:
   - Name: `AZURE_STORAGE_CONNECTION_STRING`
   - Value: (Paste connection string from Step 2)
   - Name: `azure.storage.container`
   - Value: `files`
   - Name: `AZURE_SERVICEBUS_CONNECTION_STRING`
   - Value: (Service Bus connection string from Step 4)
   - Name: `server.port`
   - Value: `8080`
3. Save

---

## Step 4: Azure Service Bus

**Service**: Azure Service Bus
**Purpose**: Queue for blob upload notifications
**Authentication**: Connection String

### Steps:

1. In Resource Group, click "Create" → search "Service Bus"
2. **Basics**:
   - Name: `sb-java-demo`
   - Pricing tier: Basic (sufficient for queues)
   - Location: Same as resource group
3. Create

### Queue Setup:

1. Navigate to Service Bus → Queues
2. Click "+ Queue"
3. Name: `blob-notifications`
4. Max delivery count: 10
5. Message time to live: 14 days
6. Create

### Get Connection String:

1. Service Bus → Shared access policies
2. Click "RootManageSharedAccessKey"
3. Copy **Primary Connection String**
4. Format: `Endpoint=sb://sb-java-demo.servicebus.windows.net/;SharedAccessKeyName=RootManageSharedAccessKey;SharedAccessKey=...`

---

## Step 5: Azure Function App

**Service**: Azure Function App
**Purpose**: Detect blob uploads and send notifications to Service Bus
**Runtime**: Java 21
**Trigger**: Blob Storage

### Steps:

1. In Resource Group, click "Create" → search "Function App"
2. **Basics**:
   - Name: `func-blob-processor-example`
   - Publish: Code
   - Runtime stack: Java
   - Version: 21
   - Operating System: Windows (better for Java functions)
   - Plan: Consumption (pay per execution)
3. **Storage**: Use existing storage account `storjavaexample`
4. Create

### Configuration:

1. Navigate to Function App → Configuration
2. Add app settings:
   - Name: `AzureWebJobsStorage`
   - Value: (Storage connection string from Step 2)
   - Name: `AZURE_SERVICEBUS_CONNECTION_STRING`
   - Value: (Service Bus connection string from Step 4)
3. Save

### Function Code:

Deploy from local project at `C:\Projects\J\demo-function`:

```bash
cd C:\Projects\J\demo-function
mvn clean package
mvn azure-functions:deploy
```

**BlobTriggerFunction.java** (already created):

- Monitors `files` container
- Sends JSON notification to `blob-notifications` queue
- Message format: `{"fileName":"...", "fileSize":..., "timestamp":"..."}`

---

## Step 6: Azure Container Registry (ACR)

**Service**: Azure Container Registry
**Purpose**: Store Docker images for containerized deployment
**Authentication**: RBAC (Role-based Access Control)

### Steps:

1. In Resource Group, click "Create" → search "Container Registry"
2. **Basics**:
   - Name: `acrdemojava` (must be globally unique, lowercase alphanumeric)
   - Location: Same as resource group
   - SKU: Basic (~$5/month)
3. **Encryption**: Default
4. Click Create

### Get Login Server:

1. Navigate to Container Registry → Overview
2. Copy **Login server** (e.g., `acrdemojava.azurecr.io`)
3. Go to Access keys → Note username (registry name) and regenerate password if needed

---

## Step 7: Azure AD App Registration (Authentication)

**Service**: Microsoft Entra ID (Azure AD)
**Purpose**: OAuth2 authentication for application users
**Type**: Web application with OAuth2/OpenID Connect

### Steps:

1. Azure Portal → Microsoft Entra ID → App registrations
2. Click "New registration"
3. **Name**: `demo-java-app` (or your preferred name)
4. **Supported account types**: Accounts in this organizational directory only (Single tenant)
5. **Redirect URIs**:
   - Type: Web
   - URI: `https://docprocessor-java.azurewebsites.net/login/oauth2/code/azure`
   - Add another: `http://localhost:8080/login/oauth2/code/azure` (for local testing)
6. Click "Register"

### Create Client Secret:

1. In the registered app → Certificates & secrets
2. Click "New client secret"
3. Description: `demo-app-secret`
4. Expires: 24 months (or your preference)
5. Click "Add"
6. **Copy the Value immediately** (won't be shown again!)

### Get Configuration Values:

Navigate to Overview page and note:

- **Application (client) ID**: e.g., `ef4fa9d0-c8fd-468a-a0ae-c728c4efcc9a`
- **Directory (tenant) ID**: e.g., `0b722856-3c5d-4872-aa6f-bb7d45bee5e4`
- **Client Secret Value**: The value you just copied

---

## Step 8: Azure Service Principal for CI/CD

**Service**: Azure Active Directory (Microsoft Entra ID)
**Purpose**: Authenticate GitHub Actions to Azure resources
**Roles**: Contributor on Resource Group

### Steps:

1. Azure Portal → Microsoft Entra ID → App registrations
2. Click "New registration"
3. Name: `demo-github-actions`
4. Supported account types: Single tenant
5. Register
6. Navigate to Certificates & secrets → Client secrets
7. Click "New client secret"
8. Description: `github-actions-secret`
9. Copy the **Value** (secret, not ID)

### Grant Permissions:

1. Resource Group → Access Control (IAM)
2. Click "Add" → Add role assignment
3. Role: Contributor
4. Assign to: Service Principal
5. Select `demo-github-actions`
6. Assign

### Create AZURE_CREDENTIALS Secret:

Format JSON with:

```json
{
  "clientId": "<app-registration-id>",
  "clientSecret": "<secret-value>",
  "subscriptionId": "<subscription-id>",
  "tenantId": "<tenant-id>"
}
```

---

## Step 9: GitHub Repository Secrets

**Service**: GitHub Secrets
**Purpose**: Store sensitive values for CI/CD pipeline

### Secrets Required:

1. **AZURE_CREDENTIALS** (JSON format, see Step 8)
2. **AZURE_RESOURCE_GROUP** = `rg-az-Java-example`
3. **AZURE_WEBAPP_NAME** = `docprocessor-java`
4. **AZURE_STORAGE_CONNECTION_STRING** = (from Step 2)

**Note**: Service Bus and Azure AD credentials are now set directly in Azure Portal, not in GitHub Secrets

### Steps:

1. GitHub repo → Settings → Secrets and variables → Actions
2. Click "New repository secret"
3. Add each secret above

---9: Application Code Changes

### 9ep 7: Application Code Changes

### 7.1 Java Version Upgrade (pom.xml)

````xml
<java.version>21</java.version>

<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-compiler-plugin</artifactId>
  <version>3.11.0</version>
  <configuration>
    <release>21</release>
  </configuration>
</plugin>
```9.2 Azure Dependencies (pom.xml)

```xml
<!-- Azure Blob Storage SDK -->
<dependency>
  <groupId>com.azure</groupId>
  <artifactId>azure-storage-blob</artifactId>
  <version>12.21.0</version>
</dependency>

<!-- Azure Service Bus SDK -->
<dependency>
  <groupId>com.azure</groupId>
  <artifactId>azure-messaging-servicebus</artifactId>
  <version>7.15.0</version>
  <exclusions>
    <exclusion>
      <groupId>com.azure</groupId>
      <artifactId>azure-core</artifactId>
    </exclusion>
  </exclusions>
</dependency>

<!--9.4 BlobNotificationController Class

Created `src/main/java/com/example/demo/BlobNotificationController.java`

**Key Features**:
- On-demand notification retrieval from Service Bus queue
- GET endpoint at `/api/notifications/check`
- Configurable max messages and timeout
- Uses Service Bus Receiver Client (not continuous poller)
- Logs notifications and returns them as JSON array
- Messages are completed (removed from queue) after retrieval

AZURE_STORAGE_CONNECTION_STRING=<your-connection-string>
azure.storage.container=files

# Server port for Linux App Service
server.port=8080
````

**Note**: Service Bus connection string is set in Azure Portal Application Settings, not in properties file.

---

## Step 10icit Logback dependency -->

<dependency>
  <groupId>ch.qos.logback</groupId>
  <artifactId>logback-classic</artifactId>
</dependency>
```

### 9

### 7.3 AzureBlobStorageService Class

Created `src/main/java/com/example/demo/AzureBlobStorageService.java`

**Key Design Decision**:

- `@ConditionalOnProperty` annotation ensures the bean is only created if `AZURE_STORAGE_CONNECTION_STRING` exists
- During tests (without env var), the bean won't be created, tests pass
- In Azure, GitHub Actions injects the connection string before deployment
- Handles document upload to Azure Blob Storage with proper headers and container management

### 7.4 SimpleDocumentProcessor Integration

Modified to inject and use `AzureBlobStorageService` to store uploaded documents in Blob Storage and return the blob URL in the response.

### 7.5 Application Properties

`src/main/resources/application.properties`:

```properties
spring.application.name=demo

# Azure Storage - configured via environment variable in production
# Configuration step removed - settings now managed directly in Azure Portal
```

**Important Change**: The workflow no longer sets application settings during deployment. All configuration is managed directly in Azure Portal to avoid overriding manually configured values.

---

## Step 11

## Step 8: GitHub Actions CI/CD Workflow

**File**: `.github/workflows/ci-cd.yml`

### Workflow Structure:

#### Job 1: build-and-test

- **Runs on**: ubuntu-latest
- **Steps**:
  1. Checkout code
  2. Make mvnw executable (`chmod +x mvnw`)
  3. Setup JDK 21
  4. Build and run tests (passes `AZURE_STORAGE_CONNECTION_STRING` secret)
  5. Package JAR
  6. Upload artifact

#### Job 2: deploy

- **Runs on**: ubuntu-latest
- **Depends on**: build-and-test
- **Steps**:
  1. Checkout code
  2. Login to Azure using Service Principal (`AZURE_CREDENTIALS` secret)
  3. Download JAR artifact
  4. Set App Service configuration (inject `AZURE_STORAGE_CONNECTION_STRING` as app setting)
  5. Deploy JAR to App Service

### Key Configuration:

```yaml
- name: Build and run tests
  run: ./mvnw -B test -DAZURE_STORAGE_CONNECTION_STRING="${{ secrets.AZURE_STORAGE_CONNECTION_STRING }}"

- name: Configure storage connection string on App Service
  run: |
    az webapp config appsettings set --resource-group "$AZURE_RESOURCE_GROUP" --name "$AZURE_WEBAPP_NAME" --settings AZURE_STORAGE_CONNECTION_STRING="${{ secrets.AZURE_STORAGE_CONNECTION_STRING }}" azure.storage.container=documents
```

---

## Step 9: Dockerfile (Containerization)

**File**: `Dockerfile`

```dockerfile
# Build stage
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -q -B -e -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# Run stage
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/target/demo-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENV JAVA_OPTS=""
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

**Key Features**:

- Multi-stage build (smaller final image)
- Maven 3.9 with JDK 21 for compilation
- eclipse-temurin:21-jre for runtime (lightweight JRE)
- Exposes port 8080
- Supports `JAVA_OPTS` environment variable for JVM tuning

### Build & Push to ACR:

```powershell
# Build locally`
  -e AZURE_STORAGE_CONNECTION_STRING="<connection-string>" `
  -e AZURE_SERVICEBUS_CONNECTION_STRING="<servicebus-connection-string>" `
  demo-java
```

---

## Step 12: API Endpoints

### Document Upload

```http
POST /api/documents
Content-Type: multipart/form-data

file: <binary>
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

### Check Notifications (On-Demand)

```http
GET /api/notifications/check?maxMessages=10&timeoutSeconds=5
```

**Parameters:**

- `maxMessages` (optional, default: 10) - Maximum messages to retrieve
- `timeoutSeconds` (optional, default: 5) - Wait time for messages

**Returns**: JSON array of notificfiles`

- `AZURE_SERVICEBUS_CONNECTION_STRING` = your service bus connection string
- `server.port` = `8080sages from Service Bus queue

**Note**: This endpoint retrieves messages on-demand. Messages accumulate in the queue until explicitly checked, avoiding continuous polling and saving resources.

---

## Step 13

# Login to ACR

az acr login --name acrdemojava

# Push to ACR

docker push acrdemojava.azurecr.io/demo-java:latest

````

### Run Locally:

```powershell
docker run -p 8080:8080 -e AZURE_STORAGE_CONNECTION_STRING="<connection-string>" demo-java
```s:

```powershell
$env:AZURE_STORAGE_CONNECTION_STRING="DefaultEndpointsProtocol=https;AccountName=storjavaexample;AccountKey=...;EndpointSuffix=core.windows.net"
$env:AZURE_SERVICEBUS_CONNECTION_STRING="Endpoint=sb://sb-java-demo.servicebus.windows.net/;SharedAccessKeyName=RootManageSharedAccessKey;SharedAccessKey=...
## Step 10: Create a New Container App Service (manual, Portal)

**Goal**: Run the ACR image on a new Linux App Service using managed identity to pull from ACR.

1. Portal → "Create a resource" → **Web App**
2. Basics:
   - Publish: **Docker Container**
   - OS: **Linux**
   - Plan/SKU: **B1 or higher** (avoid F1 for containers)
3. Container tab:
   - Image Source: **Azure Container Registry**
   - Registry: `acrdemojava`
   - Authentication: **Managed identity**
   - Identity: select the new system-assigned entry (e.g., `(New) ua-id-…`)
   - Image: `demo-java`
   - Tag: `latest`
   - Port: **8080**
   - Startup command: leave blank
4. Review + Create → Create
5. After creation, set app settings (App Service → Configuration → Application settings):
   - `AZURE_STORAGE_CONNECTION_STRING` = your connection string
   - `azure.storage.container` = `documents`
     Save and Restart.
6. If image pull fails: enable System-assigned Managed Identity (Identity tab), then in ACR → Access control (IAM) → Add role assignment → Role **AcrPull** → assign to this App Service identity.

---

## Local Development Setup

### Prerequisites:

1. Java 21 (from VS Code extensions or local JDK)
2. Maven 3.9+
3. Azure CLI
4. └─ Deploy JAR to App Service (settings managed in Portal)
   │
5. App Service starts with:
   ├─ Spring Boot 4.0.0 (Java 21)
   ├─ DocumentController (REST API)
   ├─ AzureBlobStorageService (Blob Storage integration)
   ├─ BlobNotificationController (On-demand notification check)
   ├─ CommentService (Local file storage)
   └─ BlobViewController (UI for blobs and comments)
   │
6. Azure Function (separate deployment):
   ├─ BlobTriggerFunction monitors "files" container
   ├─ On blob upload: sends notification to Service Bus
   └─ Message format: {"fileName":"...", "fileSize":..., "timestamp":"..."}
   │
7. Notification Flow:
   ├─ File uploaded → Blob Storage
   ├─ Function detects → Sends to Service Bus queue
   ├─ Messages accumulate in queue
   └─ User calls /api/notifications/check → Retrieves & logs messages
$env:AZURE_STORAGE_CONNECTION_STRING="DefaultEndpointsProtocol=https;AccountName=storjavaexample;AccountKey=...;EndpointSuffix=core.windows.net"
````

Then run:
Function Monitoring**: Add Application Insights to Function App for better diagnostics 2. **Managed Identity**: Replace connection strings with Managed Identity for Service Bus 3. **Dead Letter Queue**: Configure dead letter queue for failed message processing 4. **Scaling**: Configure auto-scale rules for App Service and Function App 5. **Alerts**: Set up alerts for queue depth and Function failures 6. **Persistent Comments\*\*: Move comments from local file to Cosmos DB or Blob Storage

---

## Summary

| Component        | Service                  | Configuration                                        |
| ---------------- | ------------------------ | ---------------------------------------------------- |
| Application      | Spring Boot 4.0.0        | Java 21, REST API with Blob Storage integration      |
| Hosting          | Azure App Service        | Linux, Java SE 21, B1 SKU, docprocessor-java         |
| Storage          | Azure Blob Storage       | Connection string auth, files container              |
| Messaging        | Azure Service Bus        | Basic tier, blob-notifications queue                 |
| Serverless       | Azure Function App       | Java 21, Blob trigger, func-blob-processor-example   |
| Registry         | Azure Container Registry | Basic SKU, acrdemojava.azurecr.io                    |
| CI/CD            | GitHub Actions           | Service Principal auth, automated build/deploy       |
| Secrets          | GitHub Secrets           | AZURE_CREDENTIALS, connection strings                |
| Authentication   | Azure AD/Entra           | Service Principal with Contributor role              |
| Notification API | On-Demand Endpoint       | GET /api/notifications/check (no continuous polling) |

---

\_Last Updated: 2025-12-14
├─ Checkout code
├─ Setup JDK 21
├─ Run tests (with AZURE_STORAGE_CONNECTION_STRING injected)
├─ Package JAR
└─ Upload artifact
│ 4. Deploy Job:
├─ Download artifact
├─ Login to Azure (Service Principal)
├─ Set App Service configuration (inject connection string)
└─ Deploy JAR to App Service
│ 5. App Service starts with:
├─ Spring Boot 4.0.0 (Java 21)
├─ DocumentController (REST API)
├─ AzureBlobStorageService (bean created because AZURE_STORAGE_CONNECTION_STRING is set)
└─ DocumentProcessor (processes uploads and stores in Blob Storage)

```

---

## Security Best Practices Implemented

1. **Service Principal**: Uses Service Principal instead of user credentials for CI/CD
2. **Secrets Management**: All sensitive values (connection strings, credentials) stored in GitHub Secrets
3. **RBAC**: Service Principal granted minimal required role (Contributor on resource group)
4. **Environment Isolation**: Connection string injected at deployment time, not baked into JAR
5. **Conditional Bean Creation**: Storage service only created when connection string available

---

## Next Steps

1. **Container Deployment**: Update GitHub Actions workflow to push image to ACR and deploy from ACR instead of JAR
2. **Managed Identity**: Replace Service Principal with System-assigned Managed Identity on App Service (more secure)
3. **Monitoring**: Add Application Insights for application diagnostics
4. **Scaling**: Configure auto-scale rules based on CPU/memory
5. **Custom Domain**: Configure custom domain and SSL certificate

---

## Summary

| Component      | Service                  | Configuration                                       |
| -------------- | ------------------------ | --------------------------------------------------- |
| Application    | Spring Boot 4.0.0        | Java 21, REST API with Blob Storage integration     |
| Hosting        | Azure App Service        | Linux, Java SE 21, S1 SKU                           |
| Storage        | Azure Blob Storage       | Connection string auth, documents container         |
| Registry       | Azure Container Registry | Basic SKU, acrdemojava.azurecr.io                   |
| CI/CD          | GitHub Actions           | Service Principal auth, automated build/test/deploy |
| Secrets        | GitHub Secrets           | AZURE_CREDENTIALS, connection strings               |
| Authentication | Azure AD/Entra           | Service Principal with Contributor role             |

---

_Last Updated: 2025-12-10_
```
