# Medidores API (Spring Boot 4.2 + Java 21 + PostgreSQL)

Backend REST con arquitectura por capas, hilos virtuales habilitados (`spring.threads.virtual.enabled: true`), migraciones versionadas con Flyway, seguridad stateless con JWT y soporte **Offline-First + GPS** para la app Flutter.

## Requisitos
- **Java 21** (`/usr/lib/jvm/java-21-openjdk`)
- **Docker** y **Docker Compose**

## Arranque rápido

1. Levantar PostgreSQL 16:
   ```bash
   docker compose up -d
   ```

2. Ejecutar el backend con Java 21:
   ```bash
   JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./mvnw spring-boot:run
   ```

3. Abrir **Swagger UI** para probar todos los endpoints:
   - `http://localhost:8080/swagger-ui.html`

4. Ejecutar pruebas:
   ```bash
   JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./mvnw test
   ```

## Usuarios iniciales (creados automáticamente si la tabla está vacía)
- **ADMIN**: `admin@medidores.local` / `Admin123!`
- **LECTURADOR**: `lecturador@medidores.local` / `Lecturador123!`

## Endpoints principales
- `POST /api/auth/login` · `GET /api/auth/me`
- `GET / POST / PATCH /api/usuarios` *(ADMIN)*
- `GET / POST / PUT /api/clientes` · `GET /api/clientes/{id}/historial` · `GET /api/clientes/reporte-mensual?anio=2026&mes=12`
- `GET / POST / PUT /api/medidores` · `PATCH /api/medidores/{id}/ubicacion`
- `GET / POST /api/periodos` · `POST /api/periodos/{id}/cerrar`
- `GET / POST /api/rutas` · `GET /api/rutas/{id}`
- `GET /api/sync/mi-ruta` *(descarga ruta del mes con lat/lng y lectura anterior para trabajar offline)*
- `POST /api/sync/lecturas` *(sincronización en lote idempotente por UUID + auto-georreferenciación GPS)*
