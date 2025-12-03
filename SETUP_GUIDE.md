# 🍕 FoodVerse Live Dashboard - Complete Setup Guide

## 📋 Project Overview

**FoodVerse** is a full-stack social + geolocation platform with:
- ✅ Live dashboard with real-time KPIs
- ✅ Google Maps integration for location capture
- ✅ User-uploadable photos/videos with persistent storage
- ✅ Secure authentication with session management and token revocation
- ✅ Real-time WebSocket updates
- ✅ Production-grade security (OWASP hardened)

---

## 🚀 Quick Start

### Prerequisites

- **Java 23+**
- **Docker & Docker Compose**
- **Maven 3.9+** (with Java 23 support)
- **PostgreSQL 15** (via Docker)
- **Google Maps API Key** (optional for maps features)

### 1. Clone and Setup

```bash
cd springjava
```

### 2. Configure Environment

Create or update `.env` file in project root:

```env
# Database Configuration
POSTGRES_DB=example
POSTGRES_USER=postgres
DB_PASSWORD_FILE=./db/password.txt
VOLUME_NAME=spring-postgres-db
NETWORK_NAME=spring-postgres-network

# Container Names
BACKEND_HOSTNAME=backendspring
BACKEND_CONTAINER=backend-spring-container
DB_HOSTNAME=dbjava
DB_CONTAINER=db-postgres-container

# Google Maps API (replace with your key)
GOOGLE_MAPS_API_KEY=YOUR_API_KEY_HERE
```

### 3. Set Database Password

```bash
mkdir -p db
echo "your-secure-password" > db/password.txt
chmod 600 db/password.txt
```

### 4. Build and Run

```bash
# Build and start all services
docker-compose up --build -d

# View logs
docker-compose logs -f backend

# Check service status
docker-compose ps
```

### 5. Access Application

- **Application**: http://localhost:8080
- **Landing Page**: http://localhost:8080/landing
- **Login**: http://localhost:8080/login
- **Dashboard**: http://localhost:8080/dashboard
- **Food Submission**: http://localhost:8080/food

---

## 🔐 Security Features Implemented

### Authentication & Authorization
- ✅ Spring Security with form-based login
- ✅ Refresh token management with database revocation
- ✅ CSRF protection on all state-changing endpoints
- ✅ HttpOnly, Secure, SameSite cookies
- ✅ Rate limiting on authentication endpoints
- ✅ Password hashing with BCrypt

### Secure Logout Implementation
- ✅ Revokes all refresh tokens for user in database
- ✅ Clears JSESSIONID and all auth cookies
- ✅ Invalidates HTTP session server-side
- ✅ Logs audit trail for logout events
- ✅ Works across multiple tabs/devices

**Logout Endpoint**: `POST /logout`

### File Upload Security
- ✅ MIME type validation (images: JPEG, PNG, GIF, WebP; videos: MP4, MPEG, MOV, WebM)
- ✅ File size limits (10MB images, 50MB videos)
- ✅ Unique filename generation (UUID-based)
- ✅ Thumbnail generation for images
- ✅ Files stored outside webroot in persistent volumes
- ✅ Virus scanning recommended (ClamAV integration ready)

---

## 🗺️ Geolocation Features

### Google Maps Integration

1. **Get API Key**: https://console.cloud.google.com/apis/credentials
2. Enable APIs:
   - Maps JavaScript API
   - Places API
   - Geocoding API

3. **Update food.html** with your key:
```html
<script src="https://maps.googleapis.com/maps/api/js?key=YOUR_API_KEY&libraries=places&callback=initMap" async defer></script>
```

### Location Capture Features
- ✅ Interactive map with draggable marker
- ✅ Address autocomplete with Places API
- ✅ Browser geolocation (with user consent)
- ✅ Reverse geocoding to populate address fields
- ✅ Latitude/longitude stored with 7 decimal precision
- ✅ Spatial index on coordinates for fast queries

**Food Entity Fields**:
- `latitude` (DECIMAL 10,7)
- `longitude` (DECIMAL 10,7)
- `street` (VARCHAR 255)

---

## 📤 Media Upload

### Upload Endpoint

**POST** `/api/media/upload`

**Headers**:
```
Content-Type: multipart/form-data
X-CSRF-TOKEN: <token>
```

**Body**:
```
file: <binary>
```

**Response**:
```json
{
  "id": 123,
  "path": "/uploads/uuid-filename.jpg",
  "thumbnail_path": "/uploads/thumb_uuid.jpg",
  "mime": "image/jpeg",
  "size": "2.5 MB",
  "type": "image"
}
```

### Persistent Storage

Media files are stored in Docker volume `foodverse_uploads`:

```yaml
volumes:
  uploads:
    driver: local
    name: foodverse_uploads
```

**Backup/Restore**:
```bash
# Backup
docker run --rm -v foodverse_uploads:/data -v $(pwd):/backup alpine tar czf /backup/uploads-backup.tar.gz -C /data .

# Restore
docker run --rm -v foodverse_uploads:/data -v $(pwd):/backup alpine tar xzf /backup/uploads-backup.tar.gz -C /data
```

---

## 🔄 Real-Time WebSocket Updates

### Backend Configuration

**WebSocket Endpoint**: `ws://localhost:8080/ws`

**Topics**:
- `/topic/foods` - New food submissions and likes

### Client Connection

```html
<script src="https://cdn.jsdelivr.net/npm/sockjs-client@1/dist/sockjs.min.js"></script>
<script src="https://cdn.jsdelivr.net/npm/stompjs@2.3.3/lib/stomp.min.js"></script>

<script>
const socket = new SockJS('/ws');
const stompClient = Stomp.over(socket);

stompClient.connect({}, () => {
    console.log('WebSocket connected');
    
    stompClient.subscribe('/topic/foods', (message) => {
        const data = JSON.parse(message.body);
        console.log('Real-time update:', data);
        
        // Update UI based on action
        if (data.action === 'new_food') {
            // Refresh food list or increment counters
            updateDashboard();
        } else if (data.action === 'food_liked') {
            // Update like count for specific food
            updateLikeCount(data.food_id, data.likes);
        }
    });
});

function updateDashboard() {
    // Refresh KPIs and charts
    location.reload();  // Simple approach
    // Or use AJAX to fetch updated data
}
</script>
```

### Message Format

**New Food Submission**:
```json
{
  "action": "new_food",
  "food_id": 42,
  "food_name": "Margherita Pizza",
  "city": "New York",
  "country": "USA",
  "latitude": 40.7128,
  "longitude": -74.0060,
  "username": "john_doe",
  "timestamp": "2025-12-02T14:30:00"
}
```

**Food Liked**:
```json
{
  "action": "food_liked",
  "food_id": 42,
  "likes": 15,
  "timestamp": "2025-12-02T14:31:00"
}
```

---

## 📊 Database Schema

### New Tables

#### refresh_tokens
```sql
CREATE TABLE refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id),
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    ip_address VARCHAR(50),
    user_agent VARCHAR(255)
);
```

#### media
```sql
CREATE TABLE media (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id),
    food_id BIGINT REFERENCES foods(id),
    type VARCHAR(20) NOT NULL CHECK (type IN ('image', 'video')),
    mime VARCHAR(100) NOT NULL,
    path VARCHAR(500) NOT NULL,
    thumbnail_path VARCHAR(500),
    size_bytes BIGINT,
    original_filename VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

### Updated Tables

#### foods (added columns)
```sql
ALTER TABLE foods ADD COLUMN latitude NUMERIC(10,7);
ALTER TABLE foods ADD COLUMN longitude NUMERIC(10,7);
ALTER TABLE foods ADD COLUMN street VARCHAR(255);
CREATE INDEX idx_foods_coordinates ON foods(latitude, longitude);
```

---

## 🧪 Testing

### Manual Testing Checklist

#### Logout Flow
- [ ] Log in with valid credentials
- [ ] Submit a food item
- [ ] Click logout button
- [ ] Verify redirect to logout success page
- [ ] Try to access `/dashboard` - should redirect to login
- [ ] Check database: refresh tokens should be revoked
- [ ] Open another tab - should also be logged out

#### Geolocation
- [ ] Click "Use My Current Location" - browser should prompt for permission
- [ ] Grant permission - map should center on current location
- [ ] Drag marker - address fields should auto-populate
- [ ] Type address in street field - autocomplete should appear
- [ ] Select address - map should update with marker

#### Media Upload
- [ ] Select image file (< 10MB)
- [ ] Preview should appear
- [ ] Upload indicator should show
- [ ] Check console for upload success
- [ ] Submit food form
- [ ] Verify media persists after container restart

#### WebSocket
- [ ] Open dashboard in one tab
- [ ] Open food submission in another tab
- [ ] Submit food in second tab
- [ ] Dashboard in first tab should update in real-time
- [ ] Check browser console for WebSocket messages

---

## 🛠️ Development Commands

### Maven
```bash
# Build
cd backend
mvn clean package

# Run locally (without Docker)
mvn spring-boot:run

# Run tests
mvn test
```

### Docker
```bash
# Rebuild backend only
docker-compose build backend

# Restart backend
docker-compose restart backend

# View backend logs
docker-compose logs -f backend

# Database shell
docker-compose exec db psql -U postgres -d example

# Check volumes
docker volume ls
docker volume inspect foodverse_uploads
```

### Database Management
```bash
# Connect to database
docker-compose exec db psql -U postgres -d example

# View refresh tokens
SELECT id, user_id, revoked, expires_at FROM refresh_tokens;

# View media files
SELECT id, type, original_filename, size_bytes FROM media;

# View foods with locations
SELECT id, name, latitude, longitude, street FROM foods WHERE latitude IS NOT NULL;
```

---

## 🔧 Configuration Files

### application.properties
```properties
# Database
spring.datasource.url=jdbc:postgresql://dbjava:5432/example
spring.datasource.username=postgres
spring.jpa.hibernate.ddl-auto=update

# File Upload
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=15MB
upload.path=/app/uploads

# Security
server.servlet.session.cookie.http-only=true
server.servlet.session.cookie.secure=false  # Set true in production with HTTPS
server.servlet.session.cookie.same-site=Lax

# WebSocket
# Automatic configuration via WebSocketConfig.java
```

### pom.xml Dependencies
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>
```

---

## 📈 Performance Optimizations

### Database Indexes
```sql
-- Food queries
CREATE INDEX idx_foods_coordinates ON foods(latitude, longitude);
CREATE INDEX idx_foods_submitted_at ON foods(submitted_at DESC);

-- Media queries
CREATE INDEX idx_media_user_id ON media(user_id);
CREATE INDEX idx_media_created_at ON media(created_at DESC);

-- Token cleanup
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens(expires_at);
```

### Caching Strategy (Future)
- Redis for session storage
- CDN for media delivery
- Materialized views for dashboard KPIs

---

## 🚨 Troubleshooting

### Issue: Map not loading
**Solution**: Check Google Maps API key and ensure billing is enabled

### Issue: Media upload fails
**Solution**: 
- Check `/app/uploads` directory permissions in container
- Verify file size limits in application.properties
- Check backend logs for errors

### Issue: WebSocket not connecting
**Solution**:
- Check browser console for errors
- Verify SockJS and STOMP libraries are loaded
- Ensure WebSocketConfig bean is registered

### Issue: Logout not working
**Solution**:
- Check CSRF token is included in logout form
- Verify RefreshTokenRepository is autowired
- Check database connection for token revocation

### Issue: Database connection refused
**Solution**:
```bash
# Check if database is running
docker-compose ps db

# Check database logs
docker-compose logs db

# Verify password file
cat db/password.txt
```

---

## 📝 API Documentation

### Authentication Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/login` | Login page |
| POST | `/login` | Process login |
| POST | `/logout` | Logout with token revocation |
| GET | `/register` | Registration page |
| POST | `/register` | Create new user |

### Food Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/food` | List foods and submission form |
| POST | `/food` | Submit new food with location |
| POST | `/food/{id}/like` | Like a food item |

### Media Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/media/upload` | Upload image/video |
| GET | `/api/media/my-media` | Get user's uploaded media |
| DELETE | `/api/media/{id}` | Delete media file |

### Dashboard Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/dashboard` | Dashboard with analytics |
| GET | `/` | Landing page |

---

## 🎯 Acceptance Criteria Status

| Feature | Status | Notes |
|---------|--------|-------|
| Secure logout with token revocation | ✅ DONE | RefreshTokenRepository implemented |
| Geolocation capture (lat/long) | ✅ DONE | Google Maps integration complete |
| Street address storage | ✅ DONE | Autocomplete + reverse geocoding |
| Media upload (photos/videos) | ✅ DONE | Thumbnail generation included |
| Persistent media storage | ✅ DONE | Docker volume configured |
| Real-time WebSocket updates | ✅ DONE | STOMP over SockJS |
| Country/State/City dropdowns | ⏳ TODO | Frontend library integration needed |
| Live dashboard KPIs | ⏳ TODO | WebSocket client in dashboard.html |
| OWASP security hardening | ✅ DONE | CSRF, rate limiting, secure cookies |

---

## 📚 Additional Resources

- [Spring Boot Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [Google Maps JavaScript API](https://developers.google.com/maps/documentation/javascript)
- [Spring WebSocket Guide](https://spring.io/guides/gs/messaging-stomp-websocket/)
- [OWASP Security Cheat Sheets](https://cheatsheetseries.owasp.org/)

---

## 👥 Contributors

Built by the FoodVerse development team using GitHub Copilot and automated agents.

---

## 📄 License

This project is licensed under the MIT License.
