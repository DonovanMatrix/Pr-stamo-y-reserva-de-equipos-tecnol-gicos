# Checklist de entrega

## Proyecto

- [x] Backend Java/Spring Boot/Maven y frontend React/TypeScript
- [x] PostgreSQL local con datos ficticios y migración inicial
- [x] Arquitectura por dominio, aplicación, puertos y adaptadores
- [x] Login/logout con sesión, perfiles y protección CSRF
- [x] Ciclo de solicitud, aprobación/rechazo, cancelación, entrega y devolución
- [x] Historial y filtros de solicitudes por estado, unidad, solicitante y fechas en API
- [x] Pruebas puras del core
- [x] Pruebas de casos de uso con repositorios fake en memoria
- [x] Pruebas de persistencia con PostgreSQL aislado mediante Testcontainers
- [x] Pruebas HTTP de 401, 403, permisos y propiedad con puertos/casos de uso sustituidos
- [x] Pruebas integradas de login real, BCrypt, sesión y CSRF
- [x] Smoke integrado de salud y ciclo completo contra PostgreSQL de prueba
- [ ] Revisar manualmente la interfaz y todos los flujos en el navegador del equipo

**Verificación automatizada actual:** `backend\mvnw.cmd test` terminó correctamente: 17 pruebas, 0 fallas, 0 errores, 0 omitidas. La suite de integración usó Docker Desktop, PostgreSQL 18 aislado y Testcontainers. El frontend compiló correctamente con `npm.cmd run build` (TypeScript y Vite).

## Entrega del equipo

- [ ] Publicar el repositorio y pegar su URL real en `entrega/entrega-proyecto.pdf`
- [ ] Grabar el video con participación y defensa de cada integrante; pegar URL real en el PDF
- [ ] Completar los integrantes, aportes y evidencias en `entrega/evidencias-aportes.md`
- [ ] Completar y compartir el PDF rellenable `entrega/entrega-proyecto.pdf`
- [ ] Revisar la nota de uso responsable de IA en `IA-uso-responsable.md`
- [ ] Adjuntar `requisitos-proyecto.md` y los productos en Moodle

Los nombres, enlaces, contribuciones y evidencias se deben confirmar con el grupo; no se inventaron.


