# VertexCRM - Quick Setup Script for Windows PowerShell
# Run this script to set up the entire project

Write-Host "========================================" -ForegroundColor Green
Write-Host "VertexCRM - Complete Setup Script" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green

# Step 1: Create Database
Write-Host "`n[1/4] Creating PostgreSQL Database..." -ForegroundColor Yellow
Write-Host "Running: psql -U postgres -f database/setup.sql" -ForegroundColor Cyan

try {
    psql -U postgres -f database/setup.sql
    Write-Host "✅ Database created successfully!" -ForegroundColor Green
} catch {
    Write-Host "❌ Database creation failed!" -ForegroundColor Red
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}

# Step 2: Verify Database
Write-Host "`n[2/4] Verifying Database..." -ForegroundColor Yellow
Write-Host "Checking test user exists..." -ForegroundColor Cyan

try {
    $result = psql -U postgres -d vertexcrm -t -c "SELECT COUNT(*) FROM member WHERE email = 'admin@test.com';"
    if ($result -eq "1") {
        Write-Host "✅ Test user verified!" -ForegroundColor Green
    } else {
        Write-Host "⚠️  Test user not found. Database may need re-initialization." -ForegroundColor Yellow
    }
} catch {
    Write-Host "⚠️  Could not verify database" -ForegroundColor Yellow
}

# Step 3: Start Backend
Write-Host "`n[3/4] Starting Backend Server..." -ForegroundColor Yellow
Write-Host "Run in Terminal: mvn spring-boot:run" -ForegroundColor Cyan
Write-Host "Backend will start on: http://localhost:8090" -ForegroundColor Green

# Step 4: Start Frontend
Write-Host "`n[4/4] Starting Frontend Server..." -ForegroundColor Yellow
Write-Host "Run in New Terminal:" -ForegroundColor Cyan
Write-Host "  cd frontend" -ForegroundColor Cyan
Write-Host "  npm install" -ForegroundColor Cyan
Write-Host "  npm run dev" -ForegroundColor Cyan
Write-Host "Frontend will start on: http://localhost:3001" -ForegroundColor Green

Write-Host "`n========================================" -ForegroundColor Green
Write-Host "Setup Complete!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green

Write-Host "`n📋 Test Credentials:" -ForegroundColor Cyan
Write-Host "  Email: admin@test.com" -ForegroundColor Green
Write-Host "  Password: password123" -ForegroundColor Green

Write-Host "`n🔗 URLs:" -ForegroundColor Cyan
Write-Host "  Frontend: http://localhost:3001/login" -ForegroundColor Green
Write-Host "  Backend API: http://localhost:8090/api" -ForegroundColor Green

Write-Host "`n📖 Documentation:" -ForegroundColor Cyan
Write-Host "  - API_INTEGRATION_FIX_REPORT.md" -ForegroundColor Green
Write-Host "  - SETUP_AND_TESTING_GUIDE.md" -ForegroundColor Green
Write-Host "  - LOGIN_API_DEBUGGING_GUIDE.md" -ForegroundColor Green

Write-Host "`nPress Enter to exit..." -ForegroundColor Yellow
Read-Host
