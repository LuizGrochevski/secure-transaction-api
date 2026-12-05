# Diagrama de classes

## Domínio (entidades JPA)

```mermaid
classDiagram
    class User {
        -Long id
        -String email
        -String passwordHash
        -String mfaSecret
        -boolean mfaEnabled
        -Instant createdAt
    }
    class Account {
        -Long id
        -BigDecimal balance
        -String pixKey
    }
    class Transfer {
        -Long id
        -BigDecimal amount
        -TransferStatus status
        -String challengeId
        -Instant createdAt
    }
    class TransferStatus {
        <<enumeration>>
        PENDING_MFA
        COMPLETED
        FAILED
        CANCELLED
    }
    class AuditLog {
        -Long id
        -Long userId
        -String action
        -String resource
        -String details
        -String ipAddress
        -Instant createdAt
    }

    User "1" <-- "1" Account : user
    Account "1" <-- "0..*" Transfer : fromAccount
    Account "1" <-- "0..*" Transfer : toAccount
    Transfer --> TransferStatus
    AuditLog ..> User : userId, sem associação JPA
```

## Camadas da aplicação

```mermaid
classDiagram
    direction LR

    class AuthController {
        +register(RegisterRequest)
        +login(LoginRequest)
    }
    class AccountController {
        +me(AuthUser)
    }
    class MfaController {
        +setup(AuthUser)
        +enable(AuthUser, MfaEnableRequest)
    }
    class TransferController {
        +initiate(AuthUser, TransferRequest)
        +confirmMfa(AuthUser, ConfirmMfaRequest)
        +list(AuthUser)
    }

    class AuthService {
        +register(RegisterRequest, ip) TokenResponse
        +login(LoginRequest, ip) TokenResponse
    }
    class AccountService {
        +getMyAccount(userId) AccountResponse
    }
    class MfaEnrollmentService {
        +setup(userId, ip) MfaSetupResponse
        +enable(userId, code, ip)
    }
    class TransferService {
        +initiate(userId, request, ip) TransferResponse
        +confirmMfa(userId, request, ip) TransferResponse
        +listMyTransfers(userId) List~TransferView~
    }
    class MfaService {
        +generateSecret() String
        +verify(secret, code) boolean
        +buildOtpAuthUri(email, secret) String
    }
    class AuditService {
        +log(userId, action, resource, details, ip)
    }
    class JwtService {
        +generateAccessToken(userId, email) String
        +generateRefreshToken(userId, email) String
        +isValid(token) boolean
        +extractUserId(token) Long
        +extractEmail(token) String
    }
    class JwtAuthFilter {
        #doFilterInternal(request, response, chain)
    }

    class UserRepository {
        <<interface>>
    }
    class AccountRepository {
        <<interface>>
    }
    class TransferRepository {
        <<interface>>
    }
    class AuditLogRepository {
        <<interface>>
    }

    AuthController --> AuthService
    AccountController --> AccountService
    MfaController --> MfaEnrollmentService
    TransferController --> TransferService

    AuthService --> UserRepository
    AuthService --> AccountRepository
    AuthService --> JwtService
    AuthService --> AuditService
    AccountService --> AccountRepository
    MfaEnrollmentService --> UserRepository
    MfaEnrollmentService --> MfaService
    MfaEnrollmentService --> AuditService
    TransferService --> AccountRepository
    TransferService --> TransferRepository
    TransferService --> UserRepository
    TransferService --> MfaService
    TransferService --> AuditService
    AuditService --> AuditLogRepository
    JwtAuthFilter --> JwtService
```

Os objetos de entrada e saída são `record`s agrupados em `AuthDtos`, `AccountDtos`, `MfaDtos`, `TransferDtos` e `ApiError`. As exceções `NotFoundException`, `ConflictException`, `ForbiddenException` e `UnauthorizedException` são convertidas em respostas HTTP pelo `GlobalExceptionHandler`.
