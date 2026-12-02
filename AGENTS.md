# AGENTS.md — ddm-message-payload-storage

> Global code style, Javadoc rules, environment config policy, Git conventions,
> and prohibited operations are defined in the Global CLAUDE.md.
> This file covers only what is specific to this library.

## Build & Test Commands

```shell
# Full build: compile + unit tests
mvn verify

# Build without tests
mvn package -DskipTests

# Unit tests only
mvn test

# Run a single unit test class
mvn test -Dtest=MessagePayloadStorageServiceImplTest

# Run a single test method
mvn test -Dtest=MessagePayloadStorageServiceImplTest#shouldPutStartMessagePayload
```

> Note: There is no Checkstyle plugin configured in pom.xml and no JaCoCo plugin.
> Coverage exclusions are declared only for SonarQube via `<sonar.coverage.exclusions>`.

## Architecture

This is a **library** (not a standalone Spring Boot application). It is consumed by other
services via Maven dependency. It provides message payload storage with multiple backend options
(Ceph S3, external context service).

### Module Structure

Single-module Maven project (`com.epam.digital.data.platform.storage.message`).

Sub-packages:
- `config/` — Plain `@Data` POJOs for `@ConfigurationProperties` binding by consumers
- `dto/` — Data Transfer Objects (`MessagePayloadDto`)
- `repository/` — Interfaces + implementations (Ceph, External Context)
- `service/` — Service interfaces and implementations

### Request Flow

```
MessagePayloadAutoConfiguration
    └── MessagePayloadStorageService (interface)
            ├── MessagePayloadStorageServiceImpl → CephMessagePayloadRepository  → CephService (S3)
            └── ExternalContextMessagePayloadStorageService → External Context API (Feign)

Storage entry points:
  - putStartMessagePayload(processDefinitionKey, uuid, content) → generated key
  - getMessagePayload(processDefinitionKey, key) → Optional<MessagePayloadDto>
  - deleteMessagePayload(processDefinitionKey, key)

Key generation:
  - Start form: process-definition/{processDefinitionKey}/start-form/{uuid}
  - Dynamic: based on processDefinitionKey and request context
```

### Key Design Patterns

- **Template Method** in repository base classes: `execute(Supplier<T>)` and `execute(Runnable)`
  methods catch infrastructure exceptions and re-wrap them as domain exceptions.
- **`MessagePayloadKeyProvider`** — stateless key-generation utility injected into services/repositories.
- **Auto-Configuration** via `MessagePayloadAutoConfiguration` — beans conditionally created based on
  active Spring profiles (Ceph, External Context).
- Multi-backend support: repositories implement `MessagePayloadRepository` and `MessagePayloadKeyValueRepository`.

### External Integrations

- **Ceph S3** via internal `ddm-ceph-client` (`CephService`) — object storage
- **IDM** via internal `ddm-idm-client` (`IdmService`) — fetches client access tokens
- **External Context Service** via Feign client `ExternalContextService`
  (`application-external-context-client`) — HTTP at `/v1alpha/applications/{id}/vars|steps`

## Security Configuration

This library has **no Spring Security**. Authentication is handled by callers.
The `IdmService.getClientAccessToken()` is called internally to obtain a bearer token
passed to Feign clients. `MessagePayloadDto` carries an optional `accessToken` field.

## Testing Conventions

- **Unit tests**: `src/test/java/`, named `*Test.java`, JUnit 5 + Mockito, **no Spring context**.
- **Key test patterns**:
  - Mock external dependencies (Ceph, Feign clients)
  - Use `@BeforeEach` to set up service instances with mocked dependencies
  - Follow `shouldXxxWhenYyy` naming convention for test methods
  - Use `given-when-then` structure for test readability
- **Coverage excludes (SonarQube)**: `dto/`, `config/`, `factory/`, `model/`.

### Unit Test Structure Pattern

```java
@ExtendWith(MockitoExtension.class)
class SomeServiceTest {

  @Mock
  private SomeDependency dependency;

  private SomeService service;

  @BeforeEach
  void setUp() {
    service = SomeService.builder().dependency(dependency).build();
  }

  @Test
  void shouldReturnMessagePayloadWhenKeyExists() {
    // given
    var key = "process-definition/my-process/start-form/uuid-123";
    var expected = new MessagePayloadDto();
    when(dependency.get(key)).thenReturn(Optional.of(expected));
    
    // when
    var result = service.getMessagePayload("my-process", key);
    
    // then
    assertThat(result).contains(expected);
  }
}
```

## Code Style

### Lombok

| Annotation | When to use |
|---|---|
| `@Data` | Config POJOs, simple model classes |
| `@Builder` + `@NoArgsConstructor` + `@AllArgsConstructor` | DTOs |
| `@RequiredArgsConstructor` | Repository impls with `final` fields |
| `@Slf4j` | Any class that logs |
| `@SneakyThrows` | **Tests only** — never in production code |

### Exception Handling

- Custom exceptions extend `RuntimeException` with `(String message, Throwable cause)` constructors.
- Use `@NonNull`/`@Nullable` (from `org.springframework.lang`) on constructor parameters.
- Never throw checked exceptions from public API — wrap them in domain exceptions.
- Infrastructure exceptions are caught and re-wrapped in repository base classes.

### DTOs and Models

- `MessagePayloadDto` uses `@JsonInclude(NON_NULL)` and `@JsonProperty` for non-standard JSON field names.
- Use `LinkedHashMap<String, Object>` for the `data` field to preserve insertion order.

### Local Variables

Use `var` for local variable type inference throughout — this is the established pattern.

### Configuration Classes

- Config POJOs are plain `@Data` classes — **no default values** for environment-specific fields.
- Fields must be `null` by default; Spring must fail fast if binding is missing.
- Test profiles may have hardcoded values in `application-*.yml`.

### Javadoc

- **All** public and package-private classes and methods require `/** */` Javadoc.
- Use `{@link}`, `{@code}`, `@param`, `@return`, `@throws` tags.
- Use `//` only for short inline clarifications inside method bodies.
- **Never** use `//` to describe what a class or method does.

### Naming

- Test methods: `shouldXxxWhenYyy` (e.g., `shouldThrowRepositoryCommunicationException`)
- Constants: `public static final String KEY_PREFIX = "process-definition/"` (UPPER_SNAKE_CASE)
- Key prefixes stored as constants in the implementing class
