# 🚀 Testing Quick Reference Card

## ⚡ Quick Commands

```bash
# Run ALL tests
./run-tests.sh

# Smoke test only (fastest)
cd backend && mvn test -Dtest="ApplicationSmokeTest"

# Unit tests
mvn test

# Integration tests
mvn verify

# Specific test
mvn test -Dtest="SecurityTest"

# With coverage
mvn clean verify jacoco:report

# View coverage
open backend/target/site/jacoco/index.html
```

## 📁 Test Structure

```
src/test/java/com/company/project/
├── ApplicationSmokeTest.java          # ⚡ Quick validation
├── api/ApiTest.java                   # 🌐 REST API tests
├── config/ConfigurationTest.java      # ⚙️ Config validation
├── controllers/                       # 🎮 Controller tests
├── e2e/E2ETest.java                   # 🔄 Complete workflows
├── integration/                       # 🔗 Database integration
├── performance/PerformanceTest.java   # 🏎️ Load testing
├── regression/RegressionTestSuite.java # 📋 Regression validation
├── security/SecurityTest.java         # 🔐 OWASP security
├── service/MediaServiceTest.java      # 🧩 Service logic
└── testutil/                          # 🛠️ Test helpers
```

## 🎯 Test by Purpose

| Need | Command | Time |
|------|---------|------|
| Quick check | `mvn test -Dtest="*Smoke*"` | 5s |
| Before commit | `mvn test` | 30s |
| Before PR | `mvn verify` | 2min |
| Full validation | `./run-tests.sh` | 3min |
| Coverage only | `mvn jacoco:report` | 10s |

## 🏷️ Test Annotations

```java
@SpringBootTest              // Full Spring context
@AutoConfigureMockMvc        // MockMvc for controllers
@ActiveProfiles("test")      // Use test profile
@Transactional              // Auto rollback
@ExtendWith(MockitoExtension.class)  // For @Mock
@TestMethodOrder(OrderAnnotation.class)  // For @Order
@DisplayName("Test Name")    // Readable test names
```

## 🧪 Common Patterns

### Unit Test (Mockito)
```java
@ExtendWith(MockitoExtension.class)
class ServiceTest {
    @Mock private Repository repo;
    @InjectMocks private Service service;
    
    @Test
    void shouldDoSomething() {
        // Given
        when(repo.find()).thenReturn(data);
        
        // When
        Result result = service.process();
        
        // Then
        assertThat(result).isNotNull();
        verify(repo).find();
    }
}
```

### Integration Test
```java
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ControllerTest {
    @Autowired private MockMvc mockMvc;
    
    @Test
    void shouldReturnData() throws Exception {
        mockMvc.perform(get("/api/endpoint"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").exists());
    }
}
```

### API Test (RestAssured)
```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@ActiveProfiles("test")
class ApiTest {
    @LocalServerPort private int port;
    
    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }
    
    @Test
    void shouldAuthenticate() {
        given()
            .contentType(JSON)
            .body(credentials)
        .when()
            .post("/api/auth/login")
        .then()
            .statusCode(200)
            .body("token", notNullValue());
    }
}
```

## 🛠️ Test Utilities

```java
// Create test user
User user = TestDataBuilder.createValidUser("testuser");

// Create multiple users
List<User> users = TestDataBuilder.createMultipleUsers(100);

// Authenticate in security context
SecurityTestUtil.authenticateUser("testuser", "USER");

// Create auth header
String header = SecurityTestUtil.createAuthHeader(token);
```

## 🎨 Assertions (AssertJ)

```java
// Basic
assertThat(value).isNotNull();
assertThat(user.getName()).isEqualTo("John");
assertThat(list).hasSize(5);

// Advanced
assertThat(user)
    .extracting(User::getEmail)
    .isEqualTo("test@example.com");

// Collections
assertThat(users)
    .hasSize(10)
    .extracting("username")
    .contains("user1", "user2");

// Exceptions
assertThatThrownBy(() -> service.doSomething())
    .isInstanceOf(IllegalArgumentException.class)
    .hasMessageContaining("invalid");
```

## 📊 Coverage Thresholds

- **Minimum**: 70% (enforced by JaCoCo)
- **Target**: 80%
- **Ideal**: 90%+

```bash
# Check current coverage
mvn jacoco:report
open target/site/jacoco/index.html
```

## 🔐 Security Checklist

- [ ] SQL Injection prevention
- [ ] XSS protection
- [ ] CSRF protection
- [ ] Authentication required
- [ ] Authorization checks
- [ ] Password complexity
- [ ] Secure headers
- [ ] Input validation
- [ ] File upload sanitization
- [ ] Rate limiting

## 🏃 CI/CD Pipeline

**Trigger**: Push to `main` or `develop`

**Stages**:
1. ✅ Multi-version testing (Java 17, 21, 23)
2. ✅ Unit tests
3. ✅ Integration tests
4. ✅ Code coverage
5. ✅ Static analysis
6. ✅ Security scan
7. ✅ SonarQube
8. ✅ Docker build

**View**: GitHub Actions → test-pipeline.yml

## 🐛 Debugging Tests

```bash
# Run with debug output
mvn test -X -Dtest="TestName"

# Skip tests temporarily
mvn clean package -DskipTests

# Run single test method
mvn test -Dtest="TestClass#methodName"

# With stack traces
mvn test -Dtest="TestName" -e

# Update snapshots (if using)
mvn test -DupdateSnapshots
```

## 📈 Performance Targets

| Metric | Target | Test |
|--------|--------|------|
| Response time | < 500ms | PerformanceTest |
| Bulk insert | < 5s for 100 | Performance |
| Concurrent reads | 50 threads OK | Performance |
| Memory | < 50MB for 1000 objects | Performance |

## 🔄 Before Committing

```bash
# 1. Run tests locally
mvn clean test

# 2. Check for errors
mvn verify

# 3. Review coverage
mvn jacoco:report

# 4. Static analysis
mvn checkstyle:check pmd:check

# 5. Commit if all pass
git add . && git commit -m "Your message"
```

## 📚 Documentation

- **Full Guide**: `TESTING_GUIDE.md`
- **Implementation**: `TEST_IMPLEMENTATION_SUMMARY.md`
- **This Card**: `TESTING_QUICK_REF.md`

## 🆘 Common Issues

### Issue: Tests pass locally but fail in CI
**Solution**: Check test isolation, use @Transactional

### Issue: Testcontainers timeout
**Solution**: Increase Docker memory, check Docker daemon

### Issue: Coverage too low
**Solution**: Add more unit tests, focus on business logic

### Issue: Flaky tests
**Solution**: Add Awaitility for async, fix timing assumptions

### Issue: Slow tests
**Solution**: Use H2 instead of Testcontainers for unit tests

## 💡 Pro Tips

1. **Write tests first** (TDD)
2. **Keep tests fast** (< 100ms for unit)
3. **One assertion per test** (mostly)
4. **Use descriptive names** (@DisplayName)
5. **Mock external dependencies**
6. **Test edge cases**
7. **Don't test Spring Boot** (trust the framework)
8. **Clean test data** (@BeforeEach)
9. **Avoid test interdependence**
10. **Review coverage regularly**

## 🎯 Test Pyramid

```
       E2E Tests (10%)
     /              \
    Integration (30%)
   /                  \
  Unit Tests (60%)
```

**Focus**: More unit tests, fewer E2E tests

---

**Need help?** Check `TESTING_GUIDE.md` for detailed documentation.

**Quick start**: `./run-tests.sh`
