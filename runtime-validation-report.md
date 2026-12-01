# Informe de validación de ejecución — Pedidos360

**Revalidación local:** 1 de diciembre de 2026
**Rama completa de entrega:** `v2` (`864b7b8`)
**Alcance:** pruebas locales con RabbitMQ/Kafka activos. No se desplegó infraestructura ni se ejecutaron acciones destructivas en AWS.

## Resultados verificados

| Área | Comando / alcance | Resultado |
|---|---|---|
| Backend | `.\pedidos360-backend\mvnw.cmd '-Djava.version=17' -f pedidos360-backend\pom.xml test` (exit code 0) | Correcto: 37 pruebas; 0 fallos, errores u omitidas. Incluye flujos HTTP con servidor aleatorio y H2; los tokens Entra están simulados y no se usan brokers reales. |
| RabbitMQ Admin | `.\pedidos360-backend\mvnw.cmd '-Djava.version=17' -f pedidos360-rabbitmq-admin\pom.xml test` (exit code 0) | Correcto: 7 pruebas; 0 fallos, errores u omitidas. |
| Kafka Admin | `.\pedidos360-backend\mvnw.cmd '-Djava.version=17' -f pedidos360-kafka-admin\pom.xml test` (exit code 0) | Correcto: 10 pruebas; 0 fallos, errores u omitidas. |
| Frontend unitario | Desde `pedidos360-frontend`: `npm.cmd test -- --watch=false` (exit code 0) | Correcto: 2 pruebas. |
| Frontend navegador | Desde `pedidos360-frontend`: `npm.cmd run test:e2e` (exit code 0) | Correcto: 3 pruebas Playwright (pantalla de inicio, acceso denegado y ruta desconocida). La autenticación real con Entra y el backend no forman parte de estas pruebas. |
| Build Angular | Desde `pedidos360-frontend`: `npm.cmd run build` (exit code 0) | Correcto: bundle inicial 742.07 kB, bajo el umbral actual de advertencia de 1 MB y error de 2 MB. |
| Correlation ID | Pruebas unitarias de filtro HTTP, propagación por headers Kafka/RabbitMQ y logs | 5 casos unitarios; además, el backend activo devuelve el ID recibido o uno generado incluso en respuestas 401. El filtro ahora se ejecuta dentro de Spring Security. Falta un flujo de orden autenticado end-to-end. |
| Colección Postman | Parseo JSON y revisión de variable Bearer | Correcto: JSON válido y variable `token` referenciada y definida. |
| Documento técnico revisado | Validación de estructura DOCX/XML | Correcto: archivo abre como paquete DOCX; original preservado. |

Las pruebas Maven se ejecutaron desde este árbol de trabajo con la propiedad
`java.version=17`. La JDK instalada es 25. Los tres POM contienen cambios
locales no confirmados que elevan esa propiedad a 25; no se modificaron aquí.
La rama remota de entrega `v2` conserva Java 17.

## Estado de GitHub Actions y ramas

- Se añadió `.github/workflows/ci.yml` para ejecutar las tres suites Maven,
  pruebas unitarias, build y Playwright en pushes y pull requests a `main` y
  `v2`, además de permitir ejecución manual.
- El workflow está publicado en la rama `delivery/v2-review`; todavía no se ha
  ejecutado en GitHub porque no se abrió una pull request ni se activó
  manualmente.
- Las correcciones se publicaron en `origin/delivery/v2-review`, basada en
  `origin/v2` (`864b7b8`), con el commit `2d4e739`. No se fusionaron a `v2`.
  `gh auth status` sigue indicando que la GitHub CLI no tiene sesión; el push
  se completó mediante las credenciales de Git configuradas en el equipo.
- La rama completa de entrega es `v2` (`864b7b8`), descendiente de `main`
  (`97036f4`). La rama predeterminada remota apunta actualmente a
  `appmod/java-upgrade-20260910210634`, que no contiene los servicios ni las
  pruebas RabbitMQ/Kafka.
- AWS CLI tiene configurado el perfil `pedidos360-lab`, pero no hay una sesión
  autenticada, así que no se capturaron evidencias cloud de EC2/Security Group.

## Capacidades comprobadas el 1 de diciembre

- Node.js disponible: `v24.19.0`.
- Docker Desktop iniciado desde la interfaz; Engine `29.8.2` responde.
- RabbitMQ: dos nodos saludables; las colas de órdenes muestran un consumidor
  activo cada una.
- Kafka: tres brokers iniciados; los dos tópicos del proyecto y los grupos
  `pedidos360-orders` / `pedidos360-notifications` responden en el listener
  interno.
- Backend iniciado en Windows según la guía del README, con H2 y acceso a
  ambos brokers. El contenedor backend de `compose.yaml` quedó detenido para
  liberar `8080`, porque el README advierte que no está conectado a la red Kafka.
- La llamada HTTP real sin credenciales a `/api/productos` respondió `401` y
  devolvió el `X-Correlation-Id` enviado; otra llamada sin ID devolvió un UUID.
- La primera verificación reveló que Spring Security respondía `401` sin el
  header. Se movió el filtro a la cadena de seguridad, se añadió una prueba
  MockMvc para esa respuesta y se repitieron las 37 pruebas del backend: todas
  pasan.
- Las rutas protegidas de backend, RabbitMQ Admin y Kafka Admin responden
  `401` sin token; no se intentó eludir Entra ID.
- Playwright/Chromium disponible: las 3 pruebas E2E terminaron con exit code 0.
- Los tres archivos Compose (`compose.yaml`, RabbitMQ y Kafka) pasan
  `docker compose config --quiet`; esto valida su sintaxis, no inicia servicios.
- GitHub sin autenticar: `gh auth status` informa que no hay sesión.
- AWS sin autenticar: `aws sts get-caller-identity --profile pedidos360-lab`
  devuelve `InvalidClientTokenId`.
- No se encontró un artefacto separado de estrategia aprobada de pruebas; esta
  revalidación cubre las suites y flujos existentes, no sustituye la evidencia
  autenticada de órdenes, Entra ID ni AWS.

## Pendientes para cerrar la entrega

1. Abrir una pull request de `delivery/v2-review` hacia `v2`, revisar el diff
   y fusionarla tras aprobación; evaluar el cambio de rama predeterminada a
   `v2` antes de compartir el repositorio.
2. Ejecutar el workflow en GitHub desde la pull request y verificar que pase.
3. Obtener y anexar las evidencias E-11 a E-14: llamadas ADMIN/CLIENTE a las
   APIs administrativas, reglas del Security Group, estado de contenedores en
   EC2 y recuperación ante caída. E-14 requiere autorización explícita del
   responsable de AWS; no se ejecutó.
4. Completar el inicio de sesión Entra ID en la app local y ejecutar una orden
   real para demostrar propagación de `correlationId` en RabbitMQ/Kafka.
5. Capturar esa ejecución autenticada para E-10b.
6. E-10a ya está anonimizada en la copia revisada del DOCX. Integrar E-01 a
   E-07 desde las presentaciones EP2/EP6 y revisar esos anexos para eliminar
   datos personales antes de compartirlos.

## Verdict de esta revalidación

```yaml
environment:
  docker: AVAILABLE — Engine 29.8.2; RabbitMQ y Kafka locales iniciados
  node: AVAILABLE — v24.19.0
  playwright: AVAILABLE — npm.cmd run test:e2e exit_code 0
  infra-tier: PRIMARY — RabbitMQ/Kafka activos; consumidores conectados; falta orden autenticada
  browser-tier: PRIMARY(Playwright)
startup: PASS — backend Spring Boot en host, perfil H2, puerto 8080; frontend Angular en 4200
integration: UNVERIFIED — exit_code 0; 54 pruebas, colas RabbitMQ con consumidores y grupos Kafka conectados; endpoints protegidos responden 401 sin token; falta flujo de negocio con JWT real
e2e: PASS — exit_code 0; 3 flujos de UI frontend; falta Entra ID y un flujo de negocio autenticado
overall: NEEDS_SIGNOFF — falta flujo autenticado, evidencia Entra ID/AWS, integrar anexos, abrir/revisar PR y ejecutar CI
```
