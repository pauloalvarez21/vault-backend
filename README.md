# Vault - Banking API

API RESTful de banca virtual construida con **Spring Boot 4.0.5** y **Java 21**.

## 📋 Tabla de Contenidos

- [Características](#-características)
- [Arquitectura](#-arquitectura)
- [Requisitos](#-requisitos)
- [Configuración](#-configuración)
- [Ejecución](#-ejecución)
- [API Endpoints](#-api-endpoints)
- [Base de Datos](#-base-de-datos)
- [Seguridad](#-seguridad)
- [Tests](#-tests)
- [Variables de Entorno](#-variables-de-entorno)
- [Desarrollo](#-desarrollo)

---

## ✨ Características

### 🔐 Autenticación y Seguridad

- Registro de usuarios con verificación por email
- Autenticación JWT (Access Token + Refresh Token)
- Verificación de email con código de 6 dígitos
- Recuperación de contraseña por email
- Token blacklist para logout seguro
- BCrypt para hashing de contraseñas

### 🏦 Operaciones Bancarias

- Creación automática de cuenta al registrarse
- Depósitos y retiros
- Transferencias entre cuentas
- Historial de transacciones con paginación
- Resumen de cuenta con información de contraparte

### 📧 Email

- Envío de códigos de verificación (Brevo SMTP)
- Recuperación de contraseña por email
- Rate limiting de reenvío (3/hora)

---

## 🏗️ Arquitectura

```
┌─────────────────────────────────────────────┐
│              Controllers                     │
│  AuthController, UserController,            │
│  AccountController, EmailVerificationCtrl    │
├─────────────────────────────────────────────┤
│                Services                      │
│  AuthService, UserService, TransferService,  │
│  TransactionService, EmailService, etc.      │
├─────────────────────────────────────────────┤
│              Repositories                    │
│  UserRepository, AccountRepository,          │
│  TransactionRepository, RefreshTokenRepo     │
├─────────────────────────────────────────────┤
│              Database (H2)                   │
│  users, accounts, transactions, tokens       │
└─────────────────────────────────────────────┘
```

### Modelo de Datos

```
User (1) ─── (1) Account
                  │
                  └── (N) Transaction

User (1) ─── (N) RefreshToken
```

| Entidad          | Campos principales                                                                     |
| ---------------- | -------------------------------------------------------------------------------------- |
| **User**         | id, fullName, email, passwordHash, role, emailVerified, deviceId, deviceName, deviceOs |
| **Account**      | id, accountNumber, balance, status, userId                                             |
| **Transaction**  | id, accountId, type (CREDIT/DEBIT), amount, balanceAfter, description                  |
| **RefreshToken** | id, token, userId, expiryDate, revoked                                                 |

---

## 📦 Requisitos

- **Java 21+** (OpenJDK, Adoptium, etc.)
- **Maven 3.9+**
- **Conexión a internet** (para dependencias y SMTP)

---

## ⚙️ Configuración

### 1. Clona el repositorio

```bash
git clone <repo-url>
cd vault
```

### 2. Configura las variables de entorno

**Importante:** Las credenciales **NO** están en el código. Debes configurarlas mediante variables de entorno.

```bash
# Copia el archivo de ejemplo
cp .env.example .env

# Edita el archivo .env con tus valores reales
# (El archivo .env está ignorado por .gitignore - NUNCA lo comitees)
```

**Variables requeridas:**

| Variable                 | Requerida | Default (solo dev)         | Descripción                                |
| ------------------------ | --------- | -------------------------- | ------------------------------------------ |
| `JWT_SECRET`             | ✅ Prod   | `DefaultVault...`          | Clave para firmar JWT (mín. 32 caracteres) |
| `BREVO_SMTP_USER`        | ✅ Prod   | Configurado                | Usuario SMTP de Brevo                      |
| `BREVO_SMTP_PASSWORD`    | ✅ Prod   | Configurado                | Password/API Key SMTP de Brevo             |
| `BREVO_SENDER_EMAIL`     | Opcional  | Configurado                | Email remitente                            |
| `SPRING_PROFILES_ACTIVE` | No        | `dev`                      | Perfil: `dev` o `prod`                     |
| `CORS_ALLOWED_ORIGINS`   | No        | `localhost:3000,5173,4200` | Orígenes CORS separados por coma           |
| `SERVER_PORT`            | No        | `8082`                     | Puerto del servidor                        |

**Generar JWT_SECRET seguro:**

```bash
# Linux/Mac
openssl rand -base64 64

# Windows PowerShell
[Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes((New-Guid).ToString() + (New-Guid).ToString()))
```

### 3. Ejecuta la aplicación

### Desarrollo

```bash
# Perfil por defecto (dev)
mvnw.cmd spring-boot:run

# O explícitamente
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```

La aplicación arrancará en **http://localhost:8082**

### Producción

```bash
# Compilar
mvnw.cmd clean package -q

# Ejecutar con perfil prod y variables de entorno
SPRING_PROFILES_ACTIVE=prod \
JWT_SECRET=TuClaveSegura... \
BREVO_SMTP_USER=tu_usuario@smtp-brevo.com \
BREVO_SMTP_PASSWORD=tu_api_key \
java -jar target\vault-0.0.1-SNAPSHOT.jar
```

### Validación de Entorno

Al iniciar, la aplicación **valida automáticamente** las variables de entorno:

- ✅ **Perfil dev**: Muestra warnings si faltan variables, pero inicia
- ❌ **Perfil prod**: Falla si faltan variables críticas (JWT_SECRET, SMTP)

---

## 🔌 API Endpoints

### Autenticación

| Método | Endpoint           | Descripción               | Auth |
| ------ | ------------------ | ------------------------- | ---- |
| `POST` | `/api/v1/register` | Registrar nuevo usuario   | ❌   |
| `POST` | `/api/v1/login`    | Iniciar sesión            | ❌   |
| `POST` | `/api/v1/refresh`  | Refrescar token de acceso | ❌   |
| `POST` | `/api/v1/logout`   | Cerrar sesión             | ✅   |
| `GET`  | `/api/v1/me`       | Obtener perfil actual     | ✅   |

### Verificación de Email

| Método | Endpoint                  | Descripción                     | Auth |
| ------ | ------------------------- | ------------------------------- | ---- |
| `POST` | `/api/v1/verify-email`    | Verificar email con código      | ❌   |
| `POST` | `/api/v1/resend-code`     | Reenviar código de verificación | ❌   |
| `POST` | `/api/v1/forgot-password` | Solicitar código de reset       | ❌   |
| `POST` | `/api/v1/reset-password`  | Restablecer contraseña          | ❌   |

### Cuentas y Transacciones

| Método | Endpoint                                      | Descripción             | Auth |
| ------ | --------------------------------------------- | ----------------------- | ---- |
| `POST` | `/api/v1/accounts/{id}/transactions`          | Crear transacción       | ✅   |
| `GET`  | `/api/v1/accounts/{id}/transactions`          | Listar transacciones    | ✅   |
| `GET`  | `/api/v1/accounts/{id}/transactions/paged`    | Transacciones paginadas | ✅   |
| `GET`  | `/api/v1/accounts/{id}/transactions/search`   | Búsqueda con filtros    | ✅   |
| `GET`  | `/api/v1/accounts/{id}/transactions/detailed` | Con info de contraparte | ✅   |
| `GET`  | `/api/v1/accounts/{id}/statement/pdf`         | Exportar extracto PDF   | ✅   |
| `GET`  | `/api/v1/accounts/{id}/statement/csv`         | Exportar extracto CSV   | ✅   |
| `POST` | `/api/v1/accounts/{id}/transfer`              | Transferir fondos       | ✅   |
| `GET`  | `/api/v1/accounts/{id}/summary`               | Resumen de cuenta       | ✅   |

### Perfil de Usuario

| Método | Endpoint                          | Descripción        | Auth |
| ------ | --------------------------------- | ------------------ | ---- |
| `PUT`  | `/api/v1/profile/name`            | Actualizar nombre  | ✅   |
| `PUT`  | `/api/v1/profile/password`        | Cambiar contraseña | ✅   |
| `GET`  | `/api/v1/profile/transfer-limits` | Consultar límites  | ✅   |

### Imágenes (estático)

| Método | Endpoint                  | Descripción                 | Auth |
| ------ | ------------------------- | --------------------------- | ---- |
| `GET`  | `/api/v1/imagen/{nombre}` | Obtener imagen              | ❌   |
| `GET`  | `/api/v1/imagenes`        | Listar imágenes disponibles | ❌   |

### Ejemplos de Uso

#### Registrar usuario

```bash
curl -X POST http://localhost:8082/api/v1/register \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "Juan Pérez",
    "email": "juan@example.com",
    "password": "miPassword123",
    "deviceId": "device-abc123",
    "deviceName": "iPhone 15",
    "deviceOs": "iOS 17"
  }'
```

#### Login

```bash
curl -X POST http://localhost:8082/api/v1/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "juan@example.com",
    "password": "miPassword123"
  }'
```

**Respuesta:**

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "uuid-here..."
}
```

#### Crear transacción (depósito)

```bash
curl -X POST http://localhost:8082/api/v1/accounts/1/transactions \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ACCESS_TOKEN>" \
  -d '{
    "type": "CREDIT",
    "amount": 500.00,
    "description": "Depósito por nómina"
  }'
```

#### Transferir fondos

```bash
curl -X POST http://localhost:8082/api/v1/accounts/1/transfer \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ACCESS_TOKEN>" \
  -d '{
    "destinationAccountNumber": "123456789012",
    "amount": 100.00,
    "description": "Pago de restaurante"
  }'
```

---

## 🗄️ Base de Datos

### Desarrollo (H2)

- **URL de consola:** http://localhost:8082/h2-console
- **JDBC URL:** `jdbc:h2:mem:vaultdb`
- **Usuario:** `sa`
- **Password:** _(vacío)_

### Datos de prueba

La aplicación crea automáticamente 2 usuarios al iniciar:

| Email           | Password | Balance   |
| --------------- | -------- | --------- |
| carlos@test.com | 123456   | $2,500.75 |
| ana@test.com    | 123456   | $150.00   |

---

## 🔒 Seguridad

### JWT

- **Algoritmo:** HMAC-SHA256
- **Access Token:** 1 hora de expiración
- **Refresh Token:** 7 días de expiración
- **Payload:** userId, email, fullName, role

### Flujo de Autenticación

```
1. POST /login → accessToken + refreshToken
2. Usar accessToken en header Authorization: Bearer <token>
3. Cuando expire, POST /refresh → nuevo accessToken
4. POST /logout → invalidar tokens
```

### Endpoints Públicos vs Protegidos

**Públicos** (no requieren autenticación):

- `/api/v1/register`
- `/api/v1/login`
- `/api/v1/refresh`
- `/api/v1/logout`
- `/api/v1/verify-email`
- `/api/v1/resend-code`
- `/api/v1/forgot-password`
- `/api/v1/reset-password`
- `/api/v1/imagen/**`
- `/api/v1/imagenes`
- `/h2-console/**`

**Protegidos** (requieren JWT):

- `/api/v1/me`
- `/api/v1/accounts/**`
- `/api/v1/profile/**`

---

## 🧪 Tests

### Ejecutar todos los tests

```bash
mvn test
```

### Tests incluidos

| Categoría     | Archivos                                                                                                                                  | Cobertura                          |
| ------------- | ----------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------- |
| **Servicios** | `AuthServiceTest`, `UserServiceTest`, `EmailServiceTest`, `EmailVerificationServiceTest`, `RefreshTokenServiceTest`, `AccountServiceTest` | Unit tests con mocks               |
| **Seguridad** | `JwtTokenProviderTest`, `TokenBlacklistServiceTest`                                                                                       | Generación y validación de tokens  |
| **Contexto**  | `VaultApplicationTests`                                                                                                                   | Inicialización del contexto Spring |

### Ejecutar con cobertura

```bash
mvn clean test jacoco:report
# Reporte en target/site/jacoco/index.html
```

---

## 🔧 Variables de Entorno

| Variable              | Requerida | Default                 | Descripción                                   |
| --------------------- | --------- | ----------------------- | --------------------------------------------- |
| `JWT_SECRET`          | ✅ (prod) | `DefaultVaultSecret...` | Clave secreta para firmar JWT (mín. 32 chars) |
| `BREVO_SMTP_USER`     | ✅ (prod) | Configurado             | Usuario SMTP de Brevo                         |
| `BREVO_SMTP_PASSWORD` | ✅ (prod) | Configurado             | Password SMTP de Brevo                        |

---

## 💻 Desarrollo

### Estructura del Proyecto

```
src/
├── main/java/com/gaelectronica/vault/
│   ├── config/           # Configuración y DataInitializer
│   ├── controller/       # Endpoints REST
│   ├── dto/              # Objetos de transferencia
│   ├── exception/        # Excepciones y manejo de errores
│   ├── model/            # Entidades JPA
│   ├── repository/       # Interfaces de datos
│   ├── security/         # JWT, filtros, blacklist
│   └── service/          # Lógica de negocio
├── main/resources/
│   ├── application.properties
│   └── static/images/    # Recursos estáticos
└── test/java/            # Tests unitarios
```

### Agregar nueva funcionalidad

1. **Nuevo endpoint:** Crear controller + service
2. **Nueva entidad:** Crear model + repository
3. **DTO:** Crear clase en `dto/` con validaciones (`@NotBlank`, `@Email`, etc.)
4. **Tests:** Agregar tests unitarios en `test/java/`

### Log de Auditoría

La aplicación registra automáticamente todas las acciones críticas en una tabla de auditoría (`audit_logs`).

**Acciones registradas:**

| Categoría         | Acciones                                                  |
| ----------------- | --------------------------------------------------------- |
| **Autenticación** | LOGIN_SUCCESS, LOGIN_FAILED, LOGOUT, TOKEN_REFRESHED      |
| **Registro**      | USER_REGISTERED, EMAIL_VERIFIED, PASSWORD_RESET_COMPLETED |
| **Perfil**        | PROFILE_UPDATED, PASSWORD_CHANGED                         |
| **Transacciones** | TRANSACTION_CREATED, TRANSFER_EXECUTED                    |
| **Seguridad**     | RATE_LIMIT_EXCEEDED, ACCOUNT_LOCKED                       |

**Datos registrados por acción:**

- 👤 **User**: Usuario que realizó la acción
- 🎯 **Action**: Tipo de acción (enum)
- 📦 **Entity**: Entidad afectada (Account, Transaction, etc.)
- 📝 **Details**: Descripción detallada
- 🌐 **IP Address**: IP del usuario (incluyendo X-Forwarded-For)
- 💻 **User-Agent**: Navegador/dispositivo del usuario
- ⏰ **Timestamp**: Fecha y hora exacta

**Tabla de base de datos:**

```sql
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT REFERENCES users(id),
    action VARCHAR(50) NOT NULL,
    entity_type VARCHAR(100),
    entity_id BIGINT,
    details VARCHAR(1000),
    ip_address VARCHAR(50),
    user_agent VARCHAR(255),
    timestamp TIMESTAMP NOT NULL
);
```

**Transacción independiente:**

Los logs se guardan en una transacción separada (`REQUIRES_NEW`) para asegurar que se persistan incluso si la transacción principal hace rollback.

### Actualización de Perfil

Los usuarios autenticados pueden actualizar su nombre y cambiar su contraseña.

**Endpoints:**

| Método | Endpoint                   | Descripción        | Body                                               |
| ------ | -------------------------- | ------------------ | -------------------------------------------------- |
| `PUT`  | `/api/v1/profile/name`     | Actualizar nombre  | `{"fullName": "Nuevo Nombre"}`                     |
| `PUT`  | `/api/v1/profile/password` | Cambiar contraseña | `{"currentPassword": "...", "newPassword": "..."}` |

**Ejemplo - Cambiar nombre:**

```bash
curl -X PUT http://localhost:8082/api/v1/profile/name \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"fullName": "Juan Pérez Actualizado"}'
```

**Ejemplo - Cambiar contraseña:**

```bash
curl -X PUT http://localhost:8082/api/v1/profile/password \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "currentPassword": "password123",
    "newPassword": "newPassword456"
  }'
```

**Consultar límites de transferencia:**

```bash
curl http://localhost:8082/api/v1/profile/transfer-limits \
  -H "Authorization: Bearer <TOKEN>"
```

### Límites de Transferencia

La aplicación incluye un sistema de límites de transferencia para prevenir fraudes. **Cada usuario tiene 3 límites configurables:**

| Límite              | Valor por defecto | Descripción                         |
| ------------------- | ----------------- | ----------------------------------- |
| **Por transacción** | $2,000.00         | Máximo por transferencia individual |
| **Diario**          | $5,000.00         | Máximo acumulado por día            |
| **Mensual**         | $50,000.00        | Máximo acumulado por mes            |

**Comportamiento:**

- ✅ Verificación automática al ejecutar transferencias
- ✅ Si se excede un límite → HTTP 400 con mensaje descriptivo
- ✅ Los límites se crean automáticamente al registrar un usuario
- ✅ Solo se cuentan transferencias, no depósitos/retiros

**Error cuando se excede un límite:**

```json
{
  "status": 400,
  "message": "Límite de transferencia excedido: Límite por transacción. Monto: 2500.00, Límite: 2000.00",
  "timestamp": "2026-04-09T18:30:00"
}
```

### Swagger / OpenAPI

La aplicación incluye documentación OpenAPI/Swagger interactiva.

**Acceso:**

| Entorno          | URL                                   |
| ---------------- | ------------------------------------- |
| **Swagger UI**   | http://localhost:8082/swagger-ui.html |
| **OpenAPI JSON** | http://localhost:8082/api-docs        |

**Características:**

- ✅ Documentación de todos los endpoints
- ✅ Esquemas de request/response
- ✅ Autenticación JWT integrada (botón "Authorize")
- ✅ Ejemplos de requests
- ✅ "Try it out" para probar endpoints directamente
- ✅ Descripciones detalladas de cada endpoint

**En producción, Swagger se deshabilita automáticamente** por seguridad.

### Búsqueda de Transacciones

El endpoint `/api/v1/accounts/{id}/transactions/search` permite filtrar transacciones con múltiples criterios. **Todos los filtros son opcionales** - solo se aplican los que se proporcionan.

**Parámetros de filtro:**

| Parámetro     | Tipo                | Descripción                   | Ejemplo                         |
| ------------- | ------------------- | ----------------------------- | ------------------------------- |
| `type`        | `CREDIT` \| `DEBIT` | Tipo de transacción           | `type=CREDIT`                   |
| `startDate`   | ISO datetime        | Fecha inicio (inclusive)      | `startDate=2026-01-01T00:00:00` |
| `endDate`     | ISO datetime        | Fecha fin (inclusive)         | `endDate=2026-12-31T23:59:59`   |
| `minAmount`   | Decimal             | Monto mínimo                  | `minAmount=100`                 |
| `maxAmount`   | Decimal             | Monto máximo                  | `maxAmount=1000`                |
| `description` | String              | Buscar en descripción (like)  | `description=transferencia`     |
| `page`        | int                 | Página (default 0)            | `page=0`                        |
| `size`        | int                 | Tamaño de página (default 20) | `size=10`                       |

**Ejemplos de uso:**

```bash
# Filtrar solo por tipo (créditos)
GET /api/v1/accounts/1/transactions/search?type=CREDIT

# Filtrar por rango de fechas
GET /api/v1/accounts/1/transactions/search?startDate=2026-01-01T00:00:00&endDate=2026-03-31T23:59:59

# Filtrar por rango de montos
GET /api/v1/accounts/1/transactions/search?minAmount=50&maxAmount=500

# Filtrar por descripción
GET /api/v1/accounts/1/transactions/search?description=transferencia

# Filtros combinados (paginados)
GET /api/v1/accounts/1/transactions/search?type=DEBIT&startDate=2026-01-01T00:00:00&minAmount=100&page=0&size=10
```

**Respuesta:**

```json
{
  "content": [
    {
      "id": 1,
      "type": "CREDIT",
      "amount": 500.0,
      "balanceAfter": 3000.75,
      "createdAt": "2026-04-09T10:30:00",
      "description": "Depósito por nómina"
    }
  ],
  "totalElements": 15,
  "totalPages": 2,
  "size": 10,
  "number": 0
}
```

### Exportar Extractos (PDF/CSV)

La aplicación permite generar extractos de cuenta en formato **PDF** (documento profesional) y **CSV** (hoja de cálculo).

**Endpoints:**

| Método | Endpoint                              | Descripción              |
| ------ | ------------------------------------- | ------------------------ |
| `GET`  | `/api/v1/accounts/{id}/statement/pdf` | Generar PDF del extracto |
| `GET`  | `/api/v1/accounts/{id}/statement/csv` | Generar CSV del extracto |

**Parámetros opcionales:**

| Parámetro   | Tipo         | Descripción              | Ejemplo                         |
| ----------- | ------------ | ------------------------ | ------------------------------- |
| `startDate` | ISO datetime | Fecha inicio del período | `startDate=2026-01-01T00:00:00` |
| `endDate`   | ISO datetime | Fecha fin del período    | `endDate=2026-03-31T23:59:59`   |

**Ejemplos:**

```bash
# Descargar PDF completo (todas las transacciones)
curl -o extracto.pdf http://localhost:8082/api/v1/accounts/1/statement/pdf \
  -H "Authorization: Bearer <TOKEN>"

# Descargar PDF con filtro de fechas
curl -o extracto.pdf "http://localhost:8082/api/v1/accounts/1/statement/pdf?startDate=2026-01-01T00:00:00&endDate=2026-03-31T23:59:59" \
  -H "Authorization: Bearer <TOKEN>"

# Descargar CSV
curl -o extracto.csv http://localhost:8082/api/v1/accounts/1/statement/csv \
  -H "Authorization: Bearer <TOKEN>"
```

**Contenido del PDF:**

- Logo y título "Extracto de Cuenta"
- Información del titular y número de cuenta
- Período del extracto
- Tabla con todas las transacciones (fecha, tipo, descripción, monto, saldo)
- Resumen de totales (créditos vs débitos)
- Saldo actual

**Contenido del CSV:**

- Headers con información de la cuenta
- Columnas: Fecha, Tipo, Descripción, Monto, Saldo
- Sección de resumen con totales

### Rate Limiting (Protección contra fuerza bruta)

La aplicación limita los intentos de login por IP para prevenir ataques de fuerza bruta.

**Configuración por defecto:**

| Perfil   | Máx. intentos | Ventana de tiempo |
| -------- | ------------- | ----------------- |
| **dev**  | 5             | 5 minutos         |
| **prod** | 3             | 10 minutos        |

**Comportamiento:**

- Cada intento fallido de login incrementa el contador para esa IP
- Al exceder el límite, se retorna **HTTP 429 Too Many Requests**
- El header `Retry-After` indica cuántos segundos esperar
- Un login exitoso **resetea** el contador de intentos
- IPs diferentes se tratan de forma independiente

**Respuesta cuando se excede el límite:**

```json
{
  "status": 429,
  "message": "Demasiados intentos de login. Intente nuevamente en 287 segundos.",
  "timestamp": "2026-04-09T15:30:00"
}
```

**Headers:**

```
HTTP/1.1 429 Too Many Requests
Retry-After: 287
```

**Configurar límites personalizados:**

```bash
# Variables de entorno
export LOGIN_MAX_ATTEMPTS=10
export LOGIN_WINDOW_MINUTES=15
```

### CORS

La aplicación está configurada para permitir solicitudes desde frontends en dominios diferentes.

**Orígenes permitidos por defecto (desarrollo):**

| Framework | URL                     |
| --------- | ----------------------- |
| React     | `http://localhost:3000` |
| Vite      | `http://localhost:5173` |
| Angular   | `http://localhost:4200` |

**Configurar orígenes personalizados:**

```bash
# Variable de entorno
export CORS_ALLOWED_ORIGINS=http://localhost:3000,https://miapp.com

# O en .env
CORS_ALLOWED_ORIGINS=http://localhost:3000,https://miapp.com
```

**Headers permitidos:**

- `Authorization` (para JWT)
- `Content-Type`
- `*` (todos los headers)

**Métodos permitidos:**

- GET, POST, PUT, DELETE, OPTIONS, PATCH

**Producción:**
En el perfil `prod`, solo se permite el dominio configurado:

```bash
CORS_ALLOWED_ORIGINS=https://miapp.com
```

### Perfiles de Spring

La aplicación tiene 2 perfiles configurados:

| Perfil            | Base de datos | H2 Console       | SQL Log | DDL Auto | Uso              |
| ----------------- | ------------- | ---------------- | ------- | -------- | ---------------- |
| **dev** (default) | H2 memoria    | ✅ `/h2-console` | ✅      | update   | Desarrollo local |
| **prod**          | PostgreSQL    | ❌               | ❌      | validate | Producción       |

**Para cambiar de perfil:**

```bash
# Usar perfil de producción
SPRING_PROFILES_ACTIVE=prod mvn spring-boot:run
```

**Configuración de producción:**

Antes de usar el perfil `prod`, necesitas:

1. **Base de datos PostgreSQL** creada
2. **Variables de entorno** configuradas:
   ```bash
   DB_URL=jdbc:postgresql://localhost:5432/vaultdb
   DB_USERNAME=vault_user
   DB_PASSWORD=secure_password
   JWT_SECRET=MiClaveSecretaMuyLarga1234567890
   ```
3. **Ejecutar migraciones** manualmente o con Flyway/Liquibase

---

## 📝 Licencia

Este proyecto es propiedad de **Gaelectronica**.

---

## 👥 Contribuir

1. Crear una rama para la funcionalidad (`git checkout -b feature/nueva-funcionalidad`)
2. Hacer commit de los cambios (`git commit -m 'feat: agregar nueva funcionalidad'`)
3. Push a la rama (`git push origin feature/nueva-funcionalidad`)
4. Abrir Pull Request

---

## 🐛 Problemas Conocidos

- [ ] Token blacklist es en memoria (se pierde al reiniciar)
- [ ] Credenciales SMTP hardcodeadas en application.properties

---

**Desarrollado por Gaelectronica** 🚀
