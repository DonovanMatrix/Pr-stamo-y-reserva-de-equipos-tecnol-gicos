# Evidencias de aportes del equipo

Completen los nombres y el cambio concreto que hizo cada persona. Las partes del código de la segunda columna son una guía; conserven solo las que revisaron, modificaron o probaron realmente. Peguen una captura en la última columna o añadan un enlace a un commit, pull request o prueba.

| Integrante | Aporte verificable y parte del código | Evidencia |
|---|---|---|
| [Nombre del integrante 1] | Revisé y probé el flujo de consulta del catálogo y creación de solicitudes. Archivos relacionados: `frontend/src/App.tsx`, `backend/src/main/java/edu/universidad/prestamos/adapters/in/web/ReservationController.java` y `backend/src/main/java/edu/universidad/prestamos/application/SubmitReservation.java`. Cambio o prueba concreta que hice: [completar]. | [Pegar captura o enlace a commit/PR] |
| [Nombre del integrante 2] | Revisé y probé las reglas de disponibilidad, traslape y transiciones del préstamo. Archivos relacionados: `backend/src/main/java/edu/universidad/prestamos/domain/ReservationRules.java`, `ReservationPeriod.java` y pruebas en `backend/src/test/java/edu/universidad/prestamos/domain/ReservationRulesTest.java` o `backend/src/test/java/edu/universidad/prestamos/ApplicationIntegrationTest.java`. Cambio o prueba concreta que hice: [completar]. | [Pegar captura o enlace a commit/PR] |

## Si ambos trabajaron en otras partes

Cambien las descripciones anteriores por el trabajo real. También pueden documentar seguridad (`SecurityConfiguration.java`, `CsrfController.java`), persistencia (`ReservationPersistenceAdapter.java`) o el procesamiento de solicitudes (`ApproveReservation.java`, `ReservationWorkflow.java`). Eviten asignar el mismo aporte a ambos si no pueden explicar qué hizo cada persona.

## Capturas sugeridas

- Una captura del cambio o archivo junto con el nombre del commit/autor, si existe.
- Una captura de la prueba que ejecutó cada integrante y su resultado.
- Una captura del flujo de la aplicación que cada integrante revisó.

Las capturas de la aplicación muestran que el flujo funciona; para demostrar quién hizo un cambio de código, es mejor acompañarlas con un commit, pull request o diff. No incluyan contraseñas, tokens ni datos personales.
