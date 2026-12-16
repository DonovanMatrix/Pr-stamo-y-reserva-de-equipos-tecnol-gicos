# Guion de exposición para dos personas

**Duración sugerida:** 7 a 9 minutos.  
**Participantes:** [Integrante 1] y [Integrante 2].  
**Enfoque:** mostrar primero la función en la aplicación y después ubicar la regla o el flujo en el código. Usen exclusivamente cuentas, equipos y solicitudes sintéticas.

> Las rutas indicadas parten de `backend/src/main/java/edu/universidad/prestamos/`, salvo que se especifique `frontend/` o `backend/src/test/`.

## 1. Presentación del proyecto - Integrante 1 (40 segundos)

**En pantalla:** aplicación web abierta y luego `frontend/src/App.tsx`.

> Hola, somos [Integrante 1] y [Integrante 2]. Nuestro proyecto de Unit 5 es una aplicación web para consultar unidades de equipos tecnológicos y gestionar solicitudes de préstamo desde la creación hasta la devolución.
>
> El frontend está en `frontend/src/App.tsx`. Desde ahí se consulta el catálogo y se usan las rutas de la API. El backend está organizado en dominio, aplicación, puertos y adaptadores.
>
> Tenemos dos perfiles: `SOLICITANTE`, que consulta equipos y registra solicitudes, y `LABORATORISTA`, que administra el catálogo y procesa los préstamos.

## 2. Catálogo y disponibilidad - Integrante 1 (1 minuto)

**En pantalla:** iniciar como laboratorista y mostrar el catálogo. Abrir `EquipmentController.java`, después `EquipmentCatalog.java` y `EquipmentUnit.java`.

> En la interfaz se muestran unidades individuales, cada una con su identificador, nombre, tipo y estado. No guardamos solamente un número total de equipos.
>
> La entrada HTTP del catálogo está en `adapters/in/web/EquipmentController.java`. Sus métodos `create`, `update` y `deactivate` reciben las solicitudes de la API y las pasan al caso de uso `application/EquipmentCatalog.java`.
>
> `EquipmentCatalog.create` crea una unidad activa. `update` conserva el identificador, y `deactivate` cambia su condición sin borrar el registro.
>
> La clase de dominio `domain/EquipmentUnit.java` define cuándo se puede reservar una unidad mediante `isReservable()`: debe estar activa y su estado operativo debe ser `ACTIVE`.

**En pantalla:** si hay tiempo, mostrar la consulta de disponibilidad y abrir `ReservationPeriod.java` y `ReservationRules.java`.

> El periodo se valida en `domain/ReservationPeriod.java`. Su método `overlaps` calcula si dos periodos se cruzan. Como el intervalo es semiabierto, `[inicio, fin)`, dos solicitudes contiguas donde el fin de una coincide con el inicio de otra no se traslapan.
>
> La regla general de disponibilidad está en `ReservationRules.isAvailable()`: comprueba que la unidad sea reservable y que no exista otra solicitud bloqueante que se traslape.

## 3. Creación y propiedad de la solicitud - Integrante 1 (1 minuto)

**En pantalla:** iniciar como solicitante, elegir un equipo y crear una solicitud. Mostrar `ReservationController.java` y `SubmitReservation.java`.

> Al enviar esta solicitud, el controlador de entrada `adapters/in/web/ReservationController.java`, en su método `create`, valida el periodo y obtiene la identidad desde `Authentication`.
>
> El método privado `userId(auth)` deriva el identificador sintético del usuario autenticado. El JSON del navegador no puede escoger quién queda como propietario.
>
> El controlador llama a `application/SubmitReservation.java`, método `execute`. Ese caso de uso consulta el equipo por el puerto `EquipmentUnitRepository`, revisa disponibilidad con las reglas del dominio y verifica que el solicitante no tenga un préstamo vencido sin devolver. Si todo es válido, guarda la solicitud como `PENDING`.
>
> El puerto se define en `ports/ReservationRepository.java`. Así, el caso de uso depende del contrato, no directamente de JPA o PostgreSQL.

## 4. Modelo y transiciones de estado - Integrante 2 (1 minuto)

**En pantalla:** abrir `Reservation.java`, `ReservationStatus.java` y `ReservationRules.java`.

> El modelo principal es el record `domain/Reservation.java`: contiene identificadores, periodo, motivo, estado y fechas de aprobación, rechazo, cancelación, entrega y devolución.
>
> Los estados posibles están en `domain/ReservationStatus.java`. Las reglas de transición están centralizadas en `domain/ReservationRules.java`, en el método `canTransition`.
>
> Una solicitud pendiente puede aprobarse, rechazarse o cancelarse. Una aprobada puede cancelarse o entregarse. Una entregada puede devolverse. Los estados rechazado, cancelado y devuelto son finales.
>
> Los métodos `approve`, `reject`, `cancel`, `deliver` y `returnUnit` producen una nueva versión del modelo con el estado y la marca de tiempo correspondiente. Si una transición no está permitida, se rechaza explícitamente.

## 5. Aprobación, entrega, devolución e historial - Integrante 2 (1 minuto y 20 segundos)

**En pantalla:** cambiar a laboratorista, aprobar la solicitud, registrar entrega y devolución. Mostrar `ApproveReservation.java`, `ReservationWorkflow.java` y los adaptadores de persistencia.

> Al aprobar, `application/ApproveReservation.java`, método `execute`, vuelve a consultar disponibilidad y elegibilidad del solicitante. Esto importa porque la unidad o el periodo pueden haber cambiado desde que se creó la solicitud.
>
> Las acciones de rechazo, cancelación, entrega y devolución se coordinan en `application/ReservationWorkflow.java`. Por ejemplo, `cancelOwn` comprueba que la solicitud pertenezca al usuario antes de cambiarla, y `deliver` consulta la unidad y aplica las condiciones de entrega del dominio.
>
> La salida hacia la base de datos se implementa en `adapters/out/persistence/ReservationPersistenceAdapter.java`. Su método `save` valida que el estado anterior permita la transición y guarda, dentro de la transacción, el nuevo estado y su evento de historial.
>
> `ReservationEntity.java` mapea la solicitud a PostgreSQL, mientras `ReservationHistoryEntity.java` guarda los eventos. El esquema inicial está en `backend/src/main/resources/db/migration/V1__initial_schema.sql`.

## 6. Arquitectura y Functional Core / Imperative Shell - Integrante 1 (50 segundos)

**En pantalla:** mostrar el árbol de paquetes `domain`, `application`, `ports` y `adapters`.

> La arquitectura hexagonal se ve en la dirección de las dependencias. El dominio no importa Spring, JPA ni clases web. La aplicación coordina reglas mediante puertos; los adaptadores implementan los detalles externos.
>
> Esto también refleja Functional Core / Imperative Shell. Por ejemplo, `ReservationRules` y `ReservationPeriod` calculan resultados con valores explícitos, sin leer el reloj ni conectarse a la red o a la base de datos. El controlador y los casos de uso les pasan las fechas y datos necesarios; los adaptadores realizan HTTP y persistencia.

## 7. Seguridad - Integrante 1 (1 minuto)

**En pantalla:** mostrar `SecurityConfiguration.java` y `CsrfController.java`; no dejar contraseñas en pantalla.

> La configuración está en `adapters/in/web/SecurityConfiguration.java`. El método `passwordEncoder` configura BCrypt y `demoUsers` crea cuentas sintéticas de demostración. No hay registro público.
>
> La misma configuración limita las rutas por rol, usa sesión server-side y mantiene habilitada la protección CSRF. `adapters/in/web/CsrfController.java` expone `GET /api/csrf` para que el frontend obtenga el token vigente y `GET /api/me` para conocer la sesión y los roles.
>
> Autenticación responde quién inició sesión. Autorización decide qué puede hacer ese usuario. Por eso una petición anónima recibe `401`, y una sesión con el perfil incorrecto recibe `403`. Además, las consultas comprueban la propiedad de la solicitud.

## 8. Pruebas - Integrante 2 (1 minuto)

**En pantalla:** mostrar el resumen de `backend/src/test/` y ejecutar o mostrar `.\mvnw.cmd test` desde `backend`.

> Organizamos las pruebas por nivel. `domain/ReservationRulesTest.java` prueba reglas puras sin framework ni base de datos. `application/ReservationUseCasesTest.java` usa repositorios fake en memoria para verificar la coordinación de los casos de uso.
>
> `adapters/in/web/ReservationControllerWebTest.java` comprueba rutas, respuestas `401` y `403`, roles y propiedad con los casos de uso sustituidos.
>
> `ApplicationIntegrationTest.java` levanta PostgreSQL aislado con Testcontainers y verifica persistencia, login real con BCrypt, sesión, CSRF válido, ausente e inválido, salud y el ciclo completo de la solicitud.
>
> En la última ejecución pasaron 17 pruebas. Un fake en memoria demuestra el comportamiento contra ese fake; la persistencia real se comprueba por separado con PostgreSQL.

## 9. Cierre - Ambos (20 segundos)

**Integrante 1:**

> En resumen, el sistema aplica reglas explícitas para disponibilidad, propiedad y transiciones, y separa esas reglas de la interfaz y la persistencia.

**Integrante 2:**

> Trabajamos con cuentas y datos sintéticos. Cada integrante puede explicar las clases de su parte y las decisiones que acabamos de mostrar. Gracias por su atención.

## Reparto rápido de clases

| Parte de la exposición | Clases principales |
|---|---|
| Interfaz | `frontend/src/App.tsx` |
| Catálogo y unidades | `EquipmentController`, `EquipmentCatalog`, `EquipmentUnit` |
| Periodos y disponibilidad | `ReservationPeriod`, `ReservationRules` |
| Crear solicitud y propietario | `ReservationController`, `SubmitReservation`, `EquipmentUnitRepository`, `ReservationRepository` |
| Estados y transiciones | `Reservation`, `ReservationStatus`, `ReservationRules` |
| Aprobar y procesar préstamo | `ApproveReservation`, `ReservationWorkflow` |
| Persistencia e historial | `ReservationPersistenceAdapter`, `ReservationEntity`, `ReservationHistoryEntity`, migración Flyway |
| Seguridad | `SecurityConfiguration`, `CsrfController` |
| Pruebas | `ReservationRulesTest`, `ReservationUseCasesTest`, `ReservationControllerWebTest`, `ApplicationIntegrationTest` |

## Consejos para la demostración

- Mantengan abierto el código en las clases indicadas y usen búsqueda por nombre de método si el archivo no cabe en pantalla.
- Expliquen una decisión por clase; eviten leer todo el código línea por línea.
- No muestren datos personales ni contraseñas durante la grabación.
- Antes de grabar, confirmen que PostgreSQL, el backend y el frontend estén activos.
