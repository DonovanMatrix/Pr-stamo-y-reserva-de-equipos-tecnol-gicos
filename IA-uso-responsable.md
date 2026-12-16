# Nota de uso responsable de IA

## Herramientas y usos

Se utilizó ChatGPT/Codex para leer los requisitos, proponer la arquitectura inicial, redactar y revisar partes del dominio, casos de uso, adaptadores Spring/JPA, seguridad, interfaz React, pruebas automatizadas y documentación de entrega. También se usó para preparar una plantilla PDF rellenable, un guion de video y una tabla de evidencias.

## Verificación técnica y revisión humana

Codex ejecutó `backend\mvnw.cmd test`: 17 pruebas pasaron, sin fallas ni errores, incluyendo integración con PostgreSQL 18 aislado vía Testcontainers, login BCrypt, sesión y CSRF. También ejecutó `frontend\npm.cmd run build`, que compiló TypeScript y generó el bundle de Vite.

La revisión de Codex no sustituye la verificación del equipo. Cada integrante debe comprender y revisar los cambios que presenta, repetir las pruebas en su equipo, comprobar los flujos visuales y confirmar que las contribuciones se atribuyan correctamente. No se debe declarar una revisión humana que aún no se haya hecho.

## Relación con Unit 5

Antes de la defensa, el equipo debe explicar con sus propias palabras:

- La diferencia entre autenticación y autorización.
- Cómo el servidor deriva el propietario de una solicitud a partir de la sesión.
- Cómo React obtiene un token CSRF vigente y lo envía con cada mutación.
- Cómo se separan las reglas puras de disponibilidad y transición de HTTP y persistencia.
- Qué demuestra cada nivel de prueba y qué no demuestra un fake en memoria.

## Datos y privacidad

El código, fixtures, usuarios y contraseñas son sintéticos y de demostración local. No usar datos personales reales, contraseñas personales ni tokens en prompts, capturas o video. Antes de publicar las evidencias, el equipo debe revisar que no incluyan información privada.

