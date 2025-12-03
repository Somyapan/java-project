#!/bin/bash

##############################################################################
# Comprehensive Test Execution Script
# Runs all test categories with proper reporting
##############################################################################

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Test results directory
RESULTS_DIR="test-results-$(date +%Y%m%d-%H%M%S)"
mkdir -p "$RESULTS_DIR"

echo -e "${BLUE}╔════════════════════════════════════════════════════════╗${NC}"
echo -e "${BLUE}║     Java Spring Boot - Complete Test Suite            ║${NC}"
echo -e "${BLUE}╚════════════════════════════════════════════════════════╝${NC}"
echo ""

# Change to backend directory
cd backend

##############################################################################
# 1. SMOKE TESTS
##############################################################################
echo -e "${YELLOW}[1/10] Running Smoke Tests...${NC}"
mvn test -Dtest="ApplicationSmokeTest" > "$RESULTS_DIR/smoke-tests.log" 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Smoke Tests PASSED${NC}"
else
    echo -e "${RED}✗ Smoke Tests FAILED${NC}"
    cat "$RESULTS_DIR/smoke-tests.log"
    exit 1
fi

##############################################################################
# 2. UNIT TESTS
##############################################################################
echo -e "${YELLOW}[2/10] Running Unit Tests...${NC}"
mvn test -Dtest="*Test" -DfailIfNoTests=false > "$RESULTS_DIR/unit-tests.log" 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Unit Tests PASSED${NC}"
else
    echo -e "${RED}✗ Unit Tests FAILED${NC}"
    cat "$RESULTS_DIR/unit-tests.log"
fi

##############################################################################
# 3. INTEGRATION TESTS
##############################################################################
echo -e "${YELLOW}[3/10] Running Integration Tests...${NC}"
mvn verify -Dtest="*IntegrationTest,*IT" -DfailIfNoTests=false > "$RESULTS_DIR/integration-tests.log" 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Integration Tests PASSED${NC}"
else
    echo -e "${RED}✗ Integration Tests FAILED${NC}"
    cat "$RESULTS_DIR/integration-tests.log"
fi

##############################################################################
# 4. API TESTS
##############################################################################
echo -e "${YELLOW}[4/10] Running API Tests...${NC}"
mvn test -Dtest="ApiTest" > "$RESULTS_DIR/api-tests.log" 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ API Tests PASSED${NC}"
else
    echo -e "${RED}✗ API Tests FAILED${NC}"
    cat "$RESULTS_DIR/api-tests.log"
fi

##############################################################################
# 5. SECURITY TESTS
##############################################################################
echo -e "${YELLOW}[5/10] Running Security Tests (OWASP)...${NC}"
mvn test -Dtest="SecurityTest" > "$RESULTS_DIR/security-tests.log" 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Security Tests PASSED${NC}"
else
    echo -e "${RED}✗ Security Tests FAILED${NC}"
    cat "$RESULTS_DIR/security-tests.log"
fi

##############################################################################
# 6. E2E TESTS
##############################################################################
echo -e "${YELLOW}[6/10] Running End-to-End Tests...${NC}"
mvn test -Dtest="E2ETest" > "$RESULTS_DIR/e2e-tests.log" 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ E2E Tests PASSED${NC}"
else
    echo -e "${RED}✗ E2E Tests FAILED${NC}"
    cat "$RESULTS_DIR/e2e-tests.log"
fi

##############################################################################
# 7. PERFORMANCE TESTS
##############################################################################
echo -e "${YELLOW}[7/10] Running Performance Tests...${NC}"
mvn test -Dtest="PerformanceTest" > "$RESULTS_DIR/performance-tests.log" 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Performance Tests PASSED${NC}"
else
    echo -e "${RED}✗ Performance Tests FAILED${NC}"
    cat "$RESULTS_DIR/performance-tests.log"
fi

##############################################################################
# 8. REGRESSION TESTS
##############################################################################
echo -e "${YELLOW}[8/10] Running Regression Test Suite...${NC}"
mvn test -Dtest="RegressionTestSuite" > "$RESULTS_DIR/regression-tests.log" 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Regression Tests PASSED${NC}"
else
    echo -e "${RED}✗ Regression Tests FAILED${NC}"
    cat "$RESULTS_DIR/regression-tests.log"
fi

##############################################################################
# 9. CODE COVERAGE
##############################################################################
echo -e "${YELLOW}[9/10] Generating Code Coverage Report...${NC}"
mvn jacoco:report > "$RESULTS_DIR/coverage.log" 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Coverage Report Generated${NC}"
    # Extract coverage percentage
    if [ -f "target/site/jacoco/index.html" ]; then
        COVERAGE=$(grep -oP 'Total.*?<td>\K[0-9]+%' target/site/jacoco/index.html | head -1)
        echo -e "  Coverage: ${BLUE}${COVERAGE}${NC}"
    fi
else
    echo -e "${RED}✗ Coverage Report FAILED${NC}"
fi

##############################################################################
# 10. STATIC CODE ANALYSIS
##############################################################################
echo -e "${YELLOW}[10/10] Running Static Code Analysis...${NC}"

# Checkstyle
echo "  - Checkstyle..."
mvn checkstyle:check > "$RESULTS_DIR/checkstyle.log" 2>&1 || true

# PMD
echo "  - PMD..."
mvn pmd:check > "$RESULTS_DIR/pmd.log" 2>&1 || true

# SpotBugs
echo "  - SpotBugs..."
mvn spotbugs:check > "$RESULTS_DIR/spotbugs.log" 2>&1 || true

echo -e "${GREEN}✓ Static Analysis Complete${NC}"

##############################################################################
# SUMMARY
##############################################################################
echo ""
echo -e "${BLUE}╔════════════════════════════════════════════════════════╗${NC}"
echo -e "${BLUE}║                   TEST SUMMARY                         ║${NC}"
echo -e "${BLUE}╚════════════════════════════════════════════════════════╝${NC}"
echo ""

# Count test results
TOTAL_TESTS=$(find target/surefire-reports -name "TEST-*.xml" 2>/dev/null | xargs grep -h "tests=" | grep -oP 'tests="\K[0-9]+' | awk '{s+=$1} END {print s}' || echo "0")
FAILED_TESTS=$(find target/surefire-reports -name "TEST-*.xml" 2>/dev/null | xargs grep -h "failures=" | grep -oP 'failures="\K[0-9]+' | awk '{s+=$1} END {print s}' || echo "0")
PASSED_TESTS=$((TOTAL_TESTS - FAILED_TESTS))

echo "Total Tests Run: ${TOTAL_TESTS}"
echo -e "Tests Passed: ${GREEN}${PASSED_TESTS}${NC}"
echo -e "Tests Failed: ${RED}${FAILED_TESTS}${NC}"
echo ""

# Reports location
echo -e "${BLUE}Reports Location:${NC}"
echo "  • Test Results: ../$RESULTS_DIR/"
echo "  • Coverage: target/site/jacoco/index.html"
echo "  • Surefire: target/surefire-reports/"
echo "  • Checkstyle: target/site/checkstyle.html"
echo ""

# Exit with appropriate code
if [ "$FAILED_TESTS" -eq 0 ]; then
    echo -e "${GREEN}╔════════════════════════════════════════════════════════╗${NC}"
    echo -e "${GREEN}║         ALL TESTS PASSED SUCCESSFULLY! ✓               ║${NC}"
    echo -e "${GREEN}╚════════════════════════════════════════════════════════╝${NC}"
    exit 0
else
    echo -e "${RED}╔════════════════════════════════════════════════════════╗${NC}"
    echo -e "${RED}║            SOME TESTS FAILED! ✗                        ║${NC}"
    echo -e "${RED}╚════════════════════════════════════════════════════════╝${NC}"
    exit 1
fi
