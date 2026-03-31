# Liveness Backend

Backend REST API para el servicio de detección de vida (liveness) facial. Verifica que un usuario es una persona real mediante desafíos de gestos faciales.

## Tecnologías

- **Java 21** + **Spring Boot 3.4.2**
- **MySQL 8.0** — persistencia de usuarios y API keys
- **Redis 7** — sesiones de desafío (TTL 120s)
- **JWT** (JJWT 0.12.3) — autenticación de sesiones y pruebas de vida
- **Spring Security** — autenticación por API key y JWT
- **Swagger / OpenAPI** — documentación interactiva en `/swagger-ui.html`

## Arquitectura

```
Cliente
  │
  ├─ POST /auth/**              →  Registro / Login (JWT de usuario, 24h)
  │
  ├─ POST /api/liveness/**      →  Desafío de vida  (requiere X-API-Key)
  │     ├─ /challenge           →  Genera secuencia de gestos
  │     └─ /verify              →  Verifica gestos → emite JWT de liveness (5min)
  │
  └─ /api/keys/**               →  Gestión de API keys (requiere JWT de usuario)
```

### Gestos disponibles

`BLINK` · `TURN_LEFT` · `TURN_RIGHT` · `OPEN_MOUTH` · `MOVE_CLOSER` · `TILT_UP` · `TILT_DOWN`

Cada desafío genera una secuencia aleatoria de **3 gestos únicos**.

## Endpoints

### Autenticación (público)

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/auth/register` | Registrar usuario |
| `POST` | `/auth/login` | Iniciar sesión → retorna JWT (24h) |

```json
// POST /auth/register
{ "username": "user1", "email": "user@example.com", "password": "secret123" }

// POST /auth/login
{ "username": "user1", "password": "secret123" }

// Respuesta
{ "userId": 1, "username": "user1", "token": "eyJ...", "tokenType": "Bearer", "expiresIn": 86400000 }
```

### Desafío de vida (requiere `X-API-Key`)

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/api/liveness/challenge` | Crear nueva sesión de desafío |
| `POST` | `/api/liveness/verify` | Verificar gestos → JWT de liveness (5min) |

```json
// POST /api/liveness/challenge
// Header: X-API-Key: lv_xxxxxxxxxxxx

// Respuesta
{ "sessionId": "abc-123", "gestureSequence": ["BLINK","TURN_LEFT","OPEN_MOUTH"], "remainingAttempts": 5, "expiresIn": 120000 }

// POST /api/liveness/verify
{
  "sessionId": "abc-123",
  "completedGestures": ["BLINK","TURN_LEFT","OPEN_MOUTH"],
  "confidenceScore": 0.92,
  "timestamp": 1711900000000
}

// Respuesta exitosa
{ "success": true, "token": "eyJ...", "expiresIn": 300 }
```

**Reglas de verificación:**
- Confidence score mínimo: `0.85`
- Máximo **5 intentos** por sesión
- Sesión expira en **120 segundos**

### Gestión de API Keys (requiere `Authorization: Bearer {token}`)

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/api/keys` | Crear API key (expira en 90 días) |
| `GET` | `/api/keys` | Listar mis API keys |
| `DELETE` | `/api/keys/{id}` | Revocar API key |

> La clave raw solo se muestra **una vez** al momento de creación.

## Configuración de entorno

| Variable | Default | Descripción |
|----------|---------|-------------|
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/liveness_db` | URL de MySQL |
| `SPRING_DATASOURCE_USERNAME` | `liveness_user` | Usuario MySQL |
| `SPRING_DATASOURCE_PASSWORD` | `liveness_pass` | Contraseña MySQL |
| `SPRING_DATA_REDIS_HOST` | `localhost` | Host Redis |
| `SPRING_DATA_REDIS_PORT` | `6379` | Puerto Redis |
| `JWT_SECRET` | *(cambiar en producción)* | Secreto JWT liveness |
| `USER_JWT_SECRET` | *(cambiar en producción)* | Secreto JWT usuario |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,*` | Orígenes CORS permitidos |

## Ejecución

### Con Docker Compose (recomendado)

```bash
docker-compose up --build
```

Levanta la aplicación, MySQL y Redis. Disponible en `http://localhost:8080`.

### Local con Gradle

Requiere MySQL y Redis corriendo localmente.

```bash
# Compilar
./gradlew build

# Ejecutar tests
./gradlew test --no-daemon

# Correr la aplicación
./gradlew bootRun
```

### Swagger UI

```
http://localhost:8080/swagger-ui.html
```

## CI/CD

El `Jenkinsfile` define el pipeline:

1. **Checkout** — clona el repositorio
2. **Test** — `./gradlew test` (requiere Docker para Testcontainers)
3. **Build** — `./gradlew bootJar`
4. **Docker Build** — construye imagen con tag `build-{number}` y `latest`

## Seguridad

- **API Keys**: generadas con 40 bytes aleatorios seguros, almacenadas como hash SHA-256, cacheadas en Redis (5min TTL)
- **Contraseñas**: BCrypt
- **JWT dual**: secretos distintos para sesiones de usuario (24h) y pruebas de liveness (5min)
- **Stateless**: sin sesiones en servidor (SessionCreationPolicy.STATELESS)
- **CSRF deshabilitado** (API REST)
