# VertexCRM Login API Debugging Guide

## 📋 Overview

This guide provides comprehensive information about the login flow in VertexCRM and how to verify that the frontend is correctly calling the backend API.

---

## 🔄 Login Flow Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                    FRONTEND (React/Vite)                        │
│                     localhost:3001                              │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  User Input (Login.jsx)                                         │
│         ↓                                                        │
│  Form Validation → Email & Password                             │
│         ↓                                                        │
│  AuthContext.login() Called                                     │
│  (src/contexts/AuthContext.jsx)                                │
│         ↓                                                        │
│  API Call via axios                                             │
│  POST /auth/login                                               │
│  (resolved to: http://localhost:8090/api/auth/login)           │
│         ↓                                                        │
│  API Interceptor (src/services/api.js)                         │
│  - Adds Authorization header (if token exists)                 │
│  - Logs request details to console                             │
│         ↓                                                        │
│  HTTP Request sent                                              │
│         │                                                        │
│         │ (Network Traffic)                                     │
│         ↓                                                        │
└─────────────────────────────────────────────────────────────────┘
                         NETWORK
                            ↓
┌─────────────────────────────────────────────────────────────────┐
│                    BACKEND (Spring Boot)                        │
│                     localhost:8090                              │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  AuthController.authenticateUser()                             │
│  (src/main/java/com/crm/controller/AuthController.java)       │
│         ↓                                                        │
│  Request Validation:                                            │
│  - Email not null/empty                                         │
│  - Password not null/empty                                      │
│  - Email format validation                                      │
│  - Email normalization (trim + lowercase)                       │
│         ↓                                                        │
│  SimpleAuthService.authenticateUser()                          │
│  (src/main/java/com/crm/service/SimpleAuthService.java)       │
│         ↓                                                        │
│  1. Find member by email in database                           │
│  2. Verify password (BCrypt comparison)                         │
│  3. Generate JWT token                                          │
│  4. Return JwtResponse                                          │
│         ↓                                                        │
│  HTTP Response (200 OK)                                         │
│  {                                                              │
│    "token": "eyJ0eXAiOiJKV1QiLCJhbGc...",                      │
│    "memberId": 1,                                              │
│    "email": "admin@test.com",                                  │
│    "name": "Admin User",                                       │
│    "orgId": 1,                                                 │
│    "orgName": "Test Organization",                             │
│    "role": "Admin"                                             │
│  }                                                              │
│         ↓                                                        │
│  Response Interceptor (api.js)                                 │
│  - Logs response details                                        │
│  - Stores token in localStorage                                │
│         ↓                                                        │
│  AuthContext updates user state                                │
│         ↓                                                        │
│  Navigate to Dashboard (/)                                      │
│         ↓                                                        │
└─────────────────────────────────────────────────────────────────┘
```

---

## 🔌 API Endpoint Details

### Frontend Configuration

**File**: `frontend/src/services/api.js`

```javascript
// API Base URL Configuration
export const API_URL = (import.meta.env?.VITE_API_URL || 'http://localhost:8090/api')
  .replace(/\/$/, '');
```

**Environment Variable** (if needed):
- Set `VITE_API_URL` in `.env` file to override default

**Current Configuration**:
- Base URL: `http://localhost:8090/api`
- Login Endpoint: `POST /api/auth/login`
- Full URL: `http://localhost:8090/api/auth/login`

### Backend Configuration

**File**: `src/main/resources/application.yml`

```yaml
server:
  port: 8090

spring:
  application:
    name: multi-tenant-crm
  datasource:
    url: jdbc:postgresql://localhost:5432/vertexcrm
    username: postgres
    password: root
```

**Backend Endpoint**:
```java
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {
    
    @PostMapping("/login")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        // ... implementation
    }
}
```

---

## 🧪 Testing & Debugging Steps

### Step 1: Verify Backend is Running

```bash
# Check if backend is running on port 8090
curl -X GET http://localhost:8090/api/auth/debug

# Expected Response:
# Database Debug Info:
# Total Users: 1
# Total Organizations: 1
# Total Roles: 4
# Test User Exists: true
```

### Step 2: Test Login Endpoint Directly

```bash
# Test the login endpoint directly
curl -X POST http://localhost:8090/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "admin@test.com",
    "password": "password123"
  }'

# Expected Response (200 OK):
# {
#   "token": "eyJ0eXAiOiJKV1QiLCJhbGc...",
#   "memberId": 1,
#   "email": "admin@test.com",
#   "name": "Admin User",
#   "orgId": 1,
#   "orgName": "Test Organization",
#   "role": "Admin"
# }
```

### Step 3: Check Frontend - Browser DevTools

1. **Open Browser DevTools** (F12 or Ctrl+Shift+I)

2. **Go to Network Tab**:
   - Keep DevTools open
   - Navigate to `http://localhost:3001/login`
   - Enter email: `admin@test.com`
   - Enter password: `password123`
   - Click "Sign in" button

3. **Inspect Network Request**:
   - Look for request: `auth/login` or similar
   - Check **Headers**:
     - `Request Method`: POST
     - `Request URL`: `http://localhost:8090/api/auth/login`
     - `Content-Type`: application/json
   
4. **Check Request Payload** (Request Body):
   ```json
   {
     "email": "admin@test.com",
     "password": "password123"
   }
   ```

5. **Check Response**:
   - **Status**: 200 OK
   - **Response Body**: Should contain token, memberId, email, etc.

### Step 4: Console Logging

1. **Open Browser Console** (F12 → Console tab)

2. **Look for logs** (the api.js file has console.log statements):
   ```
   API Request: {
     method: "POST",
     url: "/auth/login",
     baseURL: "http://localhost:8090/api",
     fullURL: "http://localhost:8090/api/auth/login",
     headers: {...},
     data: {email: "admin@test.com", password: "password123"}
   }
   ```

3. **After successful login**, look for:
   ```
   API Response Success: {
     status: 200,
     statusText: "OK",
     url: "/auth/login",
     data: {token: "...", memberId: 1, ...}
   }
   ```

### Step 5: Check Server Logs

1. **In the terminal running Spring Boot**, look for:
   ```
   === LOGIN ATTEMPT ===
   Email: admin@test.com
   Password length: 11
   Email is blank: false
   Password is blank: false
   Email after trim: 'admin@test.com'
   Email contains @: true
   Request validation passed, proceeding with authentication for normalized email: admin@test.com
   Login successful for email: admin@test.com
   Generated token length: 427
   JWT Response details: memberId=1, name=Admin User, orgId=1, role=Admin
   ```

---

## 🐛 Common Issues & Troubleshooting

### Issue 1: Backend Not Running

**Symptoms**:
- Network error in browser console
- CORS error
- Connection refused

**Solution**:
```bash
# Navigate to project root
cd c:\Users\abhishek\Desktop\VertexCRM

# Run backend
mvn spring-boot:run

# Should see: Application started in X.XXX seconds
# Should see: Server listening on port 8090
```

### Issue 2: Database Connection Failed

**Symptoms**:
- Backend starts but login returns 500 error
- Server logs show: "Connection to localhost:5432 refused"

**Solution**:
```bash
# 1. Check PostgreSQL is running
# 2. Verify database exists
psql -U postgres -c "SELECT datname FROM pg_database WHERE datname = 'vertexcrm';"

# 3. If database doesn't exist, run the init script
psql -U postgres -f database/init_new.sql

# 4. Verify test user exists
psql -U postgres -d vertexcrm -c "SELECT * FROM member WHERE email = 'admin@test.com';"
```

### Issue 3: CORS Error

**Symptoms**:
- Browser console: "Access to XMLHttpRequest at 'http://localhost:8090/api/auth/login' from origin 'http://localhost:3001' has been blocked by CORS policy"

**Solution**:
- The backend has `@CrossOrigin(origins = "*")` which should allow all origins
- Verify backend is properly configured in `SecurityConfig.java`
- Clear browser cache and reload

### Issue 4: Invalid Email or Password

**Symptoms**:
- Response: "Authentication failed: Invalid password"
- Response: "User not found"

**Solution**:
```bash
# Verify test user credentials:
# Email: admin@test.com
# Password: password123

# If wrong, re-run database init script:
psql -U postgres -f database/init_new.sql
```

### Issue 5: Frontend Not Calling Backend

**Symptoms**:
- No network request visible in DevTools Network tab
- Console shows no API request logs

**Solution**:
1. Check if form validation is passing:
   - Verify email format is valid
   - Verify password is at least 6 characters
   
2. Check api.js is correctly configured:
   - `API_URL` should be `http://localhost:8090/api`
   - Vite proxy should be configured in `vite.config.js`

3. Check if frontend is actually running:
   ```bash
   cd frontend
   npm run dev
   # Should show: Local: http://127.0.0.1:3001/
   ```

---

## 📊 Request/Response Examples

### Successful Login Flow

**Request**:
```http
POST /api/auth/login HTTP/1.1
Host: localhost:8090
Content-Type: application/json

{
  "email": "admin@test.com",
  "password": "password123"
}
```

**Response (200 OK)**:
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "memberId": 1,
  "email": "admin@test.com",
  "name": "Admin User",
  "orgId": 1,
  "orgName": "Test Organization",
  "role": "Admin"
}
```

### Failed Login - Invalid Credentials

**Request**:
```http
POST /api/auth/login HTTP/1.1
Host: localhost:8090
Content-Type: application/json

{
  "email": "admin@test.com",
  "password": "wrongpassword"
}
```

**Response (400 Bad Request)**:
```
Authentication failed: Invalid password
```

### Failed Login - User Not Found

**Request**:
```http
POST /api/auth/login HTTP/1.1
Host: localhost:8090
Content-Type: application/json

{
  "email": "nonexistent@test.com",
  "password": "password123"
}
```

**Response (400 Bad Request)**:
```
Authentication failed: User not found
```

---

## 🔐 Security Notes

### JWT Token Structure

The JWT token contains:
- **Header**: Algorithm (HS256)
- **Payload**: 
  - `memberId`: User ID
  - `email`: User email
  - `name`: User name
  - `orgId`: Organization ID
  - `role`: User role
  - `exp`: Token expiration (24 hours)
- **Signature**: Signed with secret key

### Token Storage

- Stored in `localStorage` as key `token`
- Retrieved in subsequent API calls via Authorization header:
  ```
  Authorization: Bearer <token>
  ```

### Password Hashing

- Passwords are hashed using BCrypt
- Test password `password123` is hashed as:
  ```
  $2a$10$1I6.slKPw7j/2/Qm7c6h..GS.cJ5/ZVUbN7l4qI3K0kC9fZMQsL.W
  ```

---

## 📝 Database Setup

### Create New Database

```bash
# Using PostgreSQL
psql -U postgres

# In psql console:
CREATE DATABASE vertexcrm;
\c vertexcrm;
```

### Initialize with Test Data

```bash
# Run the initialization script
psql -U postgres -f database/init_new.sql

# Verify
psql -U postgres -d vertexcrm
SELECT * FROM role;
SELECT * FROM organization;
SELECT * FROM member;
```

### Test User Credentials

| Field | Value |
|-------|-------|
| Email | admin@test.com |
| Password | password123 |
| Role | Admin |
| Organization | Test Organization |

---

## 🚀 Quick Start Checklist

- [ ] PostgreSQL is installed and running
- [ ] Database `vertexcrm` is created
- [ ] Database initialized with `init_new.sql` script
- [ ] Backend runs on `http://localhost:8090`
- [ ] Frontend runs on `http://localhost:3001`
- [ ] Test user exists in database
- [ ] Login page loads without errors
- [ ] Network request appears in DevTools Network tab
- [ ] Response contains JWT token
- [ ] User is logged in and redirected to dashboard

---

## 🔍 Advanced Debugging

### Enable Debug Logging in Backend

Edit `application.yml`:
```yaml
logging:
  level:
    com.crm: DEBUG
    org.springframework.security: DEBUG
```

### Enable Debug Logging in Frontend

Add to `AuthContext.jsx` or `api.js`:
```javascript
console.log('Detailed request/response information');
```

### Monitor Network with Proxy

Use Fiddler or Charles Proxy to intercept and debug HTTP traffic between frontend and backend.

---

## 📞 Support

If you encounter issues:

1. Check server logs for error messages
2. Check browser console for JavaScript errors
3. Verify network request in DevTools
4. Check database for test user
5. Verify all services are running on correct ports
6. Try clearing localStorage: `localStorage.clear()` in console

