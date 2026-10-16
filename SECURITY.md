# CodeInsight Analyzer - Security Configuration

## 🔐 Security Status

### Current Status
- **Development Mode**: Security features disabled by default for ease of development
- **Authentication**: Bearer token/API Key support (disabled by default)
- **CORS**: Restricted to localhost and 127.0.0.1 only (no `anyHost()`)

---

## 🚀 Enabling Security for Production

### Step 1: Set Environment Variables

To enable API Key authentication, set the following environment variables:

```bash
# Enable security
set SECURITY_ENABLED=true

# (Optional) Set custom API keys (comma-separated)
set API_KEYS=your-api-key-1,your-api-key-2,your-api-key-3
```

If `API_KEYS` is not set, the default development key will be used:
- **Default API Key** (development only): `dev-key-12345`

### Step 2: Using API Keys

When security is enabled, all protected endpoints require Bearer token authentication:

```bash
# Example: Using curl with API key
curl -H "Authorization: Bearer your-api-key-1" http://localhost:8082/api/v1/info

# Example: Using fetch in JavaScript
fetch('http://localhost:8082/api/v1/analysis/start', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Authorization': 'Bearer your-api-key-1'
  },
  body: JSON.stringify({
    sourcePath: '/path/to/code'
  })
})
```

---

## 📋 Public Endpoints (No Authentication Required)

The following endpoints are always accessible:

- `GET /` - Root endpoint
- `GET /health` - Health check
- `GET /api/v1/info` - API information

---

## 🔒 Protected Endpoints (Require Authentication When Enabled)

When `SECURITY_ENABLED=true`, the following endpoints require Bearer token:

- `POST /api/v1/analysis/start` - Start code analysis
- `GET /api/v1/analysis/status/{id}` - Get analysis status
- `GET /api/v1/analysis/results/{id}` - Get analysis results
- All `/api/v1/reports/*` endpoints

---

## 🛡️ CORS Configuration

### Allowed Hosts
- `localhost:3000`
- `localhost:5173`
- `localhost:8080`
- `127.0.0.1:5173`
- `127.0.0.1:3000`

### Allowed Methods
- GET, POST, PUT, DELETE, OPTIONS

### Allowed Headers
- `Content-Type`
- `Authorization`

---

## 📊 Deployment Checklist

Before deploying to production:

- [ ] Set `SECURITY_ENABLED=true`
- [ ] Set custom `API_KEYS` with strong, random values
- [ ] Update CORS allowed hosts to your actual domain(s)
- [ ] Use HTTPS only (not HTTP)
- [ ] Implement rate limiting (consider using a reverse proxy like Nginx)
- [ ] Implement IP whitelisting if possible
- [ ] Enable logging and monitoring
- [ ] Regularly rotate API keys
- [ ] Use a secrets manager to store sensitive data

---

## 🔍 Monitoring & Logging

All security events are logged using SLF4J/Logback:

```
[Security] Authentication is ENABLED
[Security] ⚠️ Authentication and rate limiting are DISABLED for development
[API] Starting CodeInsight Analyzer API server...
```

To view logs, check:
- Console output during development
- Application log files in production

---

## ⚙️ Environment Variables

| Variable | Type | Default | Description |
|---|---|---|---|
| `SECURITY_ENABLED` | boolean | `false` | Enable/disable authentication |
| `API_KEYS` | string (comma-separated) | empty | Custom API keys (uses default if empty) |

---

## 🔑 Generating Secure API Keys

### Random Key Generation (Command Line)

**Linux/macOS:**
```bash
openssl rand -base64 32
```

**Windows (PowerShell):**
```powershell
[Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes((New-Guid).ToString()))
```

---

## 📝 Example: Starting Backend with Security

### Windows Batch
```batch
@echo off
set SECURITY_ENABLED=true
set API_KEYS=prod-key-abc123,prod-key-xyz789
cd /d %~dp0
call gradlew.bat :modules:api:run
```

### Linux/macOS
```bash
export SECURITY_ENABLED=true
export API_KEYS=prod-key-abc123,prod-key-xyz789
./gradlew :modules:api:run
```

---

## ❓ FAQ

**Q: How do I test with security enabled?**
A: Use Postman, curl, or your API client and add the header:
```
Authorization: Bearer dev-key-12345
```

**Q: Can I use different keys for different environments?**
A: Yes, set different `API_KEYS` environment variables for each environment.

**Q: What happens if I provide an invalid API key?**
A: The request will receive a `401 Unauthorized` response.

**Q: Should I use HTTPS in production?**
A: **Yes, absolutely.** Always use HTTPS with SSL/TLS certificates in production.

---

## 🚨 Security Best Practices

1. **Never commit secrets** to version control
2. **Use environment variables** or a secrets manager
3. **Rotate API keys** regularly
4. **Monitor unauthorized access** attempts
5. **Use HTTPS/TLS** always
6. **Implement rate limiting** at the proxy level
7. **Log all security events** for audit trails
8. **Test authentication** thoroughly before production

---

Last Updated: March 5, 2026
Version: 1.0.0
