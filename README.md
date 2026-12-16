# Sistema de préstamo y reserva de equipos tecnológicos

Aplicación académica de Unit 5 para consultar unidades identificables de laboratorio y gestionar solicitudes desde la reserva hasta la devolución. Usa cuentas y datos sintéticos.

## Estado

El backend incluye reglas de dominio, casos de uso, adaptadores HTTP/JPA, sesiones con Spring Security y protección CSRF. La suite del backend tiene 17 pruebas y pasó con PostgreSQL 18 descartable en Testcontainers. El frontend TypeScript compila con `npm run build`; todavía requiere una revisión manual del flujo visual en el equipo. Los enlaces externos, el video con integrantes y la evidencia de contribuciones están pendientes de completar con datos reales del grupo.

## Arquitectura

```text
backend/src/main/java/edu/universidad/prestamos/
  domain/       modelos y reglas Java puras, sin Spring/JPA/HTTP
  application/  casos de uso y consultas, coordinados mediante puertos
  ports/        contratos de persistencia
  adapters/in/  controladores HTTP y configuración de seguridad
  adapters/out/ persistencia JPA y repositorios Spring Data
frontend/       React + TypeScript, sesión mediante cookie y API
```

El core calcula traslapes, disponibilidad, vencimiento y transiciones con datos y tiempo explícitos. Los adaptadores realizan HTTP, persistencia, autenticación y transacciones.

## Reglas funcionales

- Cada unidad tiene identificador propio e historial; se desactiva sin borrado físico.
- El servidor deriva el propietario de la sesión; el cliente no elige el `requesterId`.
- Las reservas usan intervalos semiabiertos `[inicio, fin)`, por lo que dos periodos contiguos no se traslapan.
- Pendientes no bloquean disponibilidad; aprobadas y entregadas sin devolver sí.
- Un préstamo entregado, vencido y no devuelto bloquea una nueva solicitud del mismo solicitante.
- La entrega solo se permite durante el periodo aprobado, y la devolución solo después de la entrega.

## Requisitos previos

- JDK 21 o posterior (Maven compila con release 21).
- Node.js 20.19+ o 22.12+, y npm.
- Docker Desktop activo con Docker Compose v2.

Si Maven indica `JAVA_HOME not found`, configura la carpeta del JDK instalado para la terminal actual, por ejemplo:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

Usa la ruta real de tu JDK. El frontend usa el `package-lock.json` para fijar versiones.

## Ejecución local

Abre una terminal en la carpeta del proyecto:

```powershell
docker compose up -d postgres
Set-Location .\backend
.\mvnw.cmd spring-boot:run
```

Abre otra terminal en la carpeta del proyecto:

```powershell
Set-Location .\frontend
npm.cmd ci
npm.cmd run dev
```

La aplicación web abre en `http://localhost:5173`; la API en `http://localhost:8080`. Vite envía las solicitudes `/api` al backend. `GET /api/health` consulta PostgreSQL con `SELECT 1` y responde `200` cuando la aplicación y la base están listas, o `503` si la base no responde.

Compose usa la cuenta `prestamos_app` y la contraseña `demo_local_only`, solo para el entorno local. Flyway crea el esquema y unidades ficticias al iniciar. Hibernate valida ese esquema. El volumen conserva datos entre reinicios.

## Cuentas sintéticas y seguridad

En local están disponibles estas cuentas de demostración:

- `solicitante.demo` con contraseña `solicitante-demo-cambio-local`.
- `laboratorista.demo` con contraseña `laboratorista-demo-cambio-local`.

Son credenciales públicas para la demostración local, no para producción. Para sustituirlas, define `DEMO_SOLICITANTE_PASSWORD` y `DEMO_LABORATORISTA_PASSWORD` antes de arrancar Spring. El backend las codifica con BCrypt; no existe registro público. No cargues datos personales reales.

`POST /login` inicia una sesión server-side; `POST /logout` la cierra. `GET /api/me` indica el usuario y sus roles. `GET /api/csrf` entrega un token vigente. Las peticiones que cambian datos deben mandar ese valor en el header `X-CSRF-TOKEN`; React lo vuelve a pedir después de iniciar o cerrar sesión. La cookie `JSESSIONID` es HttpOnly y SameSite Lax; para HTTPS configura `SESSION_COOKIE_SECURE=true`.

Las rutas protegidas responden `401` cuando no hay sesión y `403` cuando la sesión no tiene el perfil o la propiedad requerida. `SOLICITANTE` consulta y cancela sus propias solicitudes. `LABORATORISTA` administra unidades, consulta la lista global y aprueba, rechaza, entrega y devuelve.

## Pruebas y compilación

Con Docker Desktop activo:

```powershell
Set-Location .\backend
.\mvnw.cmd test
```

La suite usa cuatro niveles:

| Suite | Qué cubre | Infraestructura |
|---|---|---|
| `ReservationRulesTest` | periodos, disponibilidad, transiciones y vencimiento | Core puro, sin mocks ni base de datos |
| `ReservationUseCasesTest` | solicitud, aprobación, cancelación, entrega, devolución y elegibilidad | Repositorios fake en memoria |
| `ReservationControllerWebTest` | HTTP 401/403, rol y aislamiento de propiedad | MVC con dobles de los casos de uso |
| `ApplicationIntegrationTest` | JPA/Flyway, login BCrypt, sesión, CSRF válido/ausente/inválido, propiedad, salud y ciclo completo | PostgreSQL 18 aislado y descartable vía Testcontainers |

La suite integrada descarga las imágenes `postgres:18` y `testcontainers/ryuk` la primera vez. No conecta con la base local ni usa datos reales. Para compilar/ejecutar el backend con las pruebas incluidas usa `.\mvnw.cmd package`.

El frontend no tiene un script de tests de UI. Para comprobar el chequeo TypeScript y el bundle de producción:

```powershell
Set-Location .\frontend
npm.cmd ci
npm.cmd run build
```

Luego prueba manualmente login, catálogo, disponibilidad, solicitud, aprobación, cancelación, entrega y devolución con las cuentas ficticias.

## API principal

- Sesión: `GET /api/csrf`, `GET /api/me`, `POST /login`, `POST /logout`.
- Equipos: `GET/POST /api/equipment`, `PUT/DELETE /api/equipment/{id}`, `GET /api/equipment/{id}/availability?start=...&end=...`.
- Solicitudes: `POST/GET /api/reservations`, `GET /api/reservations/{id}`, `GET /api/reservations/{id}/history`.
- Acciones: `POST /api/reservations/{id}/approve|reject|cancel|deliver|return`.

## Límites conocidos

- Las cuentas de demostración viven en memoria y no se pueden registrar desde la aplicación.
- El frontend ofrece flujo funcional, pero no incluye pruebas automatizadas de UI.
- No incluye despliegue cloud, correo, pagos, OAuth2, SSO, MFA ni restablecimiento de contraseña.
- La entrega académica todavía requiere el enlace real del repositorio, el video de defensa de todos los integrantes y la evidencia real de aportes. Ver `entrega-checklist.md` y `entrega/`.

## Entrega académica

El alcance verificable completo está en [requisitos-proyecto.md](requisitos-proyecto.md). `entrega/entrega-proyecto.pdf` es una plantilla PDF rellenable que debe completarse con enlaces e integrantes confirmados. `entrega/guion-video.md` y `entrega/evidencias-aportes.md` ayudan a preparar los materiales reales. Adjunta también los requisitos en Moodle.





