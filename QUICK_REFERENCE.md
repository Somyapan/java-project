# 🚀 FoodVerse - Quick Reference Card

## ⚡ Quick Start Commands

```bash
# Start application
docker-compose up -d

# View logs
docker-compose logs -f backend

# Access application
open http://localhost:8080

# Stop application
docker-compose down

# Rebuild after code changes
docker-compose up --build -d
```

## 🔑 Important URLs

| Service | URL | Notes |
|---------|-----|-------|
| **Landing Page** | http://localhost:8080 | Public homepage |
| **Login** | http://localhost:8080/login | User authentication |
| **Register** | http://localhost:8080/register | New user signup |
| **Dashboard** | http://localhost:8080/dashboard | Analytics + real-time updates |
| **Food Submission** | http://localhost:8080/food | Submit with location & media |
| **Settings** | http://localhost:8080/settings | User profile |

## 📡 API Endpoints

### Authentication
```http
POST /login
POST /logout  # Revokes refresh tokens
POST /register
```

### Food Management
```http
GET  /food              # List all foods
POST /food              # Submit new food (lat/long/media)
POST /food/{id}/like    # Like food
```

### Media Upload
```http
POST   /api/media/upload      # Upload image/video
GET    /api/media/my-media    # Get user's media
DELETE /api/media/{id}        # Delete media
```

### WebSocket
```
WS /ws                  # Real-time updates
Topic: /topic/foods     # Subscribe for food events
```

## 🗃️ Database Quick Access

```bash
# Connect to database
docker-compose exec db psql -U postgres -d example

# Common queries
SELECT * FROM users;
SELECT * FROM foods WHERE latitude IS NOT NULL;
SELECT * FROM media WHERE type='image';
SELECT * FROM refresh_tokens WHERE revoked=false;

# Check indexes
\di

# Exit
\q
```

## 🔧 Common Configuration

### Google Maps API Key
**File:** `food.html` (line 9)
```html
<script src="https://maps.googleapis.com/maps/api/js?key=YOUR_KEY&libraries=places&callback=initMap"></script>
```

### File Upload Limits
**File:** `application.properties`
```properties
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=15MB
upload.path=/app/uploads
```

### Database Connection
**File:** `.env`
```env
POSTGRES_DB=example
POSTGRES_USER=postgres
DB_PASSWORD_FILE=./db/password.txt
```

## 🐛 Quick Troubleshooting

### Issue: Port 8080 already in use
```bash
# Find process using port
lsof -i :8080

# Kill process
kill -9 <PID>
```

### Issue: Database connection refused
```bash
# Check database status
docker-compose ps db

# Restart database
docker-compose restart db

# View database logs
docker-compose logs db
```

### Issue: Media upload fails
```bash
# Check upload directory permissions
docker-compose exec backend ls -la /app/uploads

# Create directory if missing
docker-compose exec backend mkdir -p /app/uploads
docker-compose exec backend chmod 755 /app/uploads
```

### Issue: WebSocket not connecting
```bash
# Check backend logs for WebSocket errors
docker-compose logs backend | grep -i websocket

# Verify libraries loaded in browser console
# Should see: SockJS, Stomp
```

## 📊 Key Features Checklist

- [x] Secure login/logout with token revocation
- [x] Google Maps location picker with autocomplete
- [x] Image/video upload with thumbnails
- [x] Real-time WebSocket dashboard updates
- [x] Country/State/City dropdowns with auto-detect
- [x] Persistent media storage (Docker volume)
- [x] OWASP security hardening
- [x] CI/CD pipeline with security scanning

## 🔐 Security Features

| Feature | Status | Location |
|---------|--------|----------|
| CSRF Protection | ✅ | SecurityConfig.java |
| HttpOnly Cookies | ✅ | application.properties |
| Token Revocation | ✅ | LogoutController.java |
| Rate Limiting | ✅ | RateLimitingFilter.java |
| Input Validation | ✅ | All entities with @Valid |
| File Type Validation | ✅ | MediaController.java |

## 📦 Backup & Restore

### Backup Database
```bash
docker-compose exec db pg_dump -U postgres example > backup.sql
```

### Restore Database
```bash
docker-compose exec -T db psql -U postgres example < backup.sql
```

### Backup Media Files
```bash
docker run --rm -v foodverse_uploads:/data -v $(pwd):/backup \
  alpine tar czf /backup/media-backup.tar.gz -C /data .
```

### Restore Media Files
```bash
docker run --rm -v foodverse_uploads:/data -v $(pwd):/backup \
  alpine tar xzf /backup/media-backup.tar.gz -C /data
```

## 🧪 Testing Quick Commands

### Unit Tests (Java 23)
```bash
cd backend
mvn test
```

### Run with Coverage
```bash
mvn test jacoco:report
open target/site/jacoco/index.html
```

### Verify Java 23
```bash
java -version  # Should show Java 23
mvn -version   # Should use Java 23
```

### Manual Test Flow
1. Start app: `docker-compose up -d`
2. Register user: http://localhost:8080/register
3. Submit food with location: http://localhost:8080/food
4. Upload media: Select files and click submit
5. Check dashboard updates: http://localhost:8080/dashboard
6. Test logout: Click logout and verify cannot access dashboard

## 📈 Performance Monitoring

### Check Container Stats
```bash
docker stats
```

### View Active Connections
```bash
docker-compose exec db psql -U postgres -c \
  "SELECT count(*) FROM pg_stat_activity;"
```

### Check Upload Volume Size
```bash
docker system df -v | grep foodverse_uploads
```

## 🎯 New Features Implementation Guide

### Adding a New Entity

1. **Create Entity Class**
   ```bash
   touch backend/src/main/java/com/company/project/entity/YourEntity.java
   ```

2. **Create Repository**
   ```bash
   touch backend/src/main/java/com/company/project/repository/YourEntityRepository.java
   ```

3. **Update schema.sql**
   ```sql
   CREATE TABLE your_entity (...);
   ```

4. **Create Controller**
   ```bash
   touch backend/src/main/java/com/company/project/controllers/YourEntityController.java
   ```

5. **Add Tests**
   ```bash
   touch backend/src/test/java/com/company/project/YourEntityTests.java
   ```

## 🔄 Git Workflow

```bash
# Create feature branch
git checkout -b feature/your-feature

# Make changes and commit
git add .
git commit -m "feat: add your feature"

# Push and create PR
git push origin feature/your-feature

# After PR merged, update main
git checkout main
git pull origin main
```

## 📞 Emergency Contacts

- **Technical Lead**: [Your Name]
- **DevOps**: [DevOps Team]
- **Database Admin**: [DBA Team]
- **Security Team**: [Security Contact]

## 🔗 Useful Links

- [Spring Boot Docs](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [Google Maps JS API](https://developers.google.com/maps/documentation/javascript)
- [Docker Compose Docs](https://docs.docker.com/compose/)
- [PostgreSQL Docs](https://www.postgresql.org/docs/)
- [GitHub Actions](https://docs.github.com/en/actions)

---

**💡 Pro Tips:**

1. Always run `docker-compose down -v` when changing database schema
2. Use `docker-compose logs -f backend` to debug issues in real-time
3. Enable debug logging: Set `logging.level.com.company.project=DEBUG` in application.properties
4. Clear browser cache when testing WebSocket changes
5. Use browser DevTools Network tab to debug API calls

---

**Last Updated:** December 2, 2025  
**Version:** 1.0.0  
**Status:** Production Ready ✅
