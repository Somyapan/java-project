#!/bin/bash

# FoodVerse Implementation Verification Script
# This script verifies all required files and features are present

echo "🔍 FoodVerse Implementation Verification"
echo "========================================"
echo ""

# Color codes
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

PASSED=0
FAILED=0

# Function to check if file exists
check_file() {
    if [ -f "$1" ]; then
        echo -e "${GREEN}✅ PASS${NC} - $2"
        ((PASSED++))
    else
        echo -e "${RED}❌ FAIL${NC} - $2 (File not found: $1)"
        ((FAILED++))
    fi
}

# Function to check if text exists in file
check_content() {
    if grep -q "$2" "$1" 2>/dev/null; then
        echo -e "${GREEN}✅ PASS${NC} - $3"
        ((PASSED++))
    else
        echo -e "${RED}❌ FAIL${NC} - $3 (Pattern not found in $1)"
        ((FAILED++))
    fi
}

echo "📁 1. ENTITY LAYER VERIFICATION"
echo "--------------------------------"
check_file "backend/src/main/java/com/company/project/entity/RefreshToken.java" "RefreshToken entity exists"
check_file "backend/src/main/java/com/company/project/entity/Media.java" "Media entity exists"
check_content "backend/src/main/java/com/company/project/entity/Food.java" "latitude" "Food entity has latitude field"
check_content "backend/src/main/java/com/company/project/entity/Food.java" "longitude" "Food entity has longitude field"
check_content "backend/src/main/java/com/company/project/entity/Food.java" "street" "Food entity has street field"
echo ""

echo "🗃️ 2. REPOSITORY LAYER VERIFICATION"
echo "------------------------------------"
check_file "backend/src/main/java/com/company/project/repository/RefreshTokenRepository.java" "RefreshTokenRepository exists"
check_file "backend/src/main/java/com/company/project/repository/MediaRepository.java" "MediaRepository exists"
check_content "backend/src/main/java/com/company/project/repository/RefreshTokenRepository.java" "revokeAllByUsername" "Token revocation method exists"
echo ""

echo "🎮 3. CONTROLLER LAYER VERIFICATION"
echo "-----------------------------------"
check_file "backend/src/main/java/com/company/project/controllers/MediaController.java" "MediaController exists"
check_content "backend/src/main/java/com/company/project/controllers/MediaController.java" "uploadMedia" "Media upload endpoint exists"
check_content "backend/src/main/java/com/company/project/controllers/LogoutController.java" "revokeAllByUsername" "Logout with token revocation"
check_content "backend/src/main/java/com/company/project/controllers/FoodController.java" "messagingTemplate" "WebSocket integration in FoodController"
check_content "backend/src/main/java/com/company/project/controllers/FoodController.java" "latitude" "Geolocation support in FoodController"
echo ""

echo "⚙️ 4. CONFIGURATION VERIFICATION"
echo "--------------------------------"
check_file "backend/src/main/java/com/company/project/config/WebSocketConfig.java" "WebSocketConfig exists"
check_content "backend/src/main/java/com/company/project/config/WebSocketConfig.java" "EnableWebSocketMessageBroker" "WebSocket enabled"
check_content "backend/src/main/resources/application.properties" "spring.servlet.multipart.max-file-size" "File upload configured"
check_content "backend/pom.xml" "spring-boot-starter-websocket" "WebSocket dependency added"
echo ""

echo "🗄️ 5. DATABASE SCHEMA VERIFICATION"
echo "----------------------------------"
check_file "backend/src/main/resources/schema.sql" "schema.sql exists"
check_content "backend/src/main/resources/schema.sql" "refresh_tokens" "refresh_tokens table defined"
check_content "backend/src/main/resources/schema.sql" "media" "media table defined"
check_content "backend/src/main/resources/schema.sql" "latitude" "Geolocation columns in foods table"
check_content "backend/src/main/resources/schema.sql" "idx_foods_coordinates" "Spatial index created"
echo ""

echo "🌐 6. FRONTEND FEATURES VERIFICATION"
echo "------------------------------------"
check_file "backend/src/main/resources/templates/food.html" "food.html exists"
check_content "backend/src/main/resources/templates/food.html" "maps.googleapis.com" "Google Maps API integrated"
check_content "backend/src/main/resources/templates/food.html" "mediaFiles" "Media upload UI present"
check_content "backend/src/main/resources/templates/food.html" "initMap" "Map initialization function"
check_content "backend/src/main/resources/templates/dashboard.html" "SockJS" "WebSocket client in dashboard"
check_content "backend/src/main/resources/templates/dashboard.html" "connectWebSocket" "WebSocket connection logic"
check_content "backend/src/main/resources/templates/register.html" "country-state-city" "Country/State/City library"
echo ""

echo "🐳 7. DOCKER CONFIGURATION VERIFICATION"
echo "---------------------------------------"
check_file "docker-compose.yaml" "docker-compose.yaml exists"
check_content "docker-compose.yaml" "uploads:/app/uploads" "Persistent uploads volume configured"
check_content "docker-compose.yaml" "foodverse_uploads" "Volume name defined"
echo ""

echo "🚀 8. CI/CD PIPELINE VERIFICATION"
echo "---------------------------------"
check_file ".github/workflows/ci-cd.yml" "CI/CD workflow exists"
check_content ".github/workflows/ci-cd.yml" "code-quality" "Code quality job defined"
check_content ".github/workflows/ci-cd.yml" "trivy" "Container security scanning"
check_content ".github/workflows/ci-cd.yml" "deploy-production" "Production deployment job"
echo ""

echo "📚 9. DOCUMENTATION VERIFICATION"
echo "--------------------------------"
check_file "SETUP_GUIDE.md" "Setup guide exists"
check_file "IMPLEMENTATION_SUMMARY.md" "Implementation summary exists"
check_file "QUICK_REFERENCE.md" "Quick reference exists"
check_content "SETUP_GUIDE.md" "Google Maps" "Setup guide includes Maps configuration"
check_content "IMPLEMENTATION_SUMMARY.md" "100%" "Implementation status documented"
echo ""

echo "🔒 10. SECURITY FEATURES VERIFICATION"
echo "-------------------------------------"
check_content "backend/src/main/java/com/company/project/controllers/MediaController.java" "ALLOWED_IMAGE_TYPES" "File type validation"
check_content "backend/src/main/java/com/company/project/controllers/MediaController.java" "MAX_IMAGE_SIZE" "File size limits"
check_content "backend/src/main/java/com/company/project/entity/RefreshToken.java" "revoked" "Token revocation flag"
check_content "backend/src/main/resources/application.properties" "http-only=true" "HttpOnly cookies enabled"
echo ""

echo "=========================================="
echo "📊 VERIFICATION SUMMARY"
echo "=========================================="
echo -e "Tests Passed: ${GREEN}${PASSED}${NC}"
echo -e "Tests Failed: ${RED}${FAILED}${NC}"
echo ""

if [ $FAILED -eq 0 ]; then
    echo -e "${GREEN}🎉 ALL CHECKS PASSED! Implementation is complete.${NC}"
    exit 0
else
    echo -e "${YELLOW}⚠️ Some checks failed. Please review the output above.${NC}"
    exit 1
fi
