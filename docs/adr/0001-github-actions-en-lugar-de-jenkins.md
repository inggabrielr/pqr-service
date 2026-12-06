# ADR 0001 – GitHub Actions como motor de CI; Jenkinsfile solo de referencia

**Estado:** Aceptada · **Fecha:** 2026-11-29

## Contexto
El repositorio vive en GitHub, el destino es Kubernetes (GitOps con Argo CD) y no hay un equipo de plataforma
que opere servidores de CI. La rúbrica del taller exige entregar un Jenkinsfile.

## Decisión
- **El pipeline de CI es GitHub Actions** (`.github/workflows/ci.yml`). Es la única fuente de verdad:
  se ejecuta en cada pull request y merge, y sus checks bloquean el merge a `main`.
- **El `Jenkinsfile` se incluye solo para cumplir la rúbrica.** Es una implementación de
  referencia con los mismos stages; **no se ejecuta y no es necesario para el CI.**

## Por qué no se necesita Jenkins
- `ci.yml` ya cumple la función de un Jenkinsfile: pipeline como código, versionado y automático.
- Sin servidor que instalar, actualizar, escalar ni asegurar (plugins).
- Integración nativa con el pull request y la protección de rama.
- Autenticación sin secretos (OIDC) con SonarQube Cloud y `GITHUB_TOKEN` temporal para publicar la imagen; en Jenkins se requieren credenciales guardadas.

## Consecuencias
- **Riesgo:** dos definiciones pueden desalinearse. **Mitigación:** mismos stages, orden y
  versiones de herramientas; cualquier cambio al `ci.yml` se replica en el `Jenkinsfile` en el mismo PR.
- Si el contexto exigiera infraestructura propia o sin internet, el `Jenkinsfile` sirve como
  punto de partida para migrar a Jenkins.

## Equivalencia de stages
| Stage | `ci.yml` (ejecutado) | `Jenkinsfile` (referencia) |
|---|---|---|
| Checkout | `actions/checkout` (`fetch-depth: 0`) | `checkout scm` + `git fetch --unshallow` |
| Herramientas | Descarga verificada en cada paso | Stage `Herramientas` (descarga verificada única) |
| Detección de secretos | Gitleaks | Gitleaks |
| Compilación y pruebas | `./mvnw -B verify` + `upload-artifact` | `./mvnw -B verify` + `junit` / `archiveArtifacts` |
| Análisis de seguridad y calidad | Trivy (`fs`) y SonarQube, en secuencia | Trivy (`fs`) y SonarQube, en `parallel` |
| Construcción de la imagen | Jib | Jib |
| Escaneo de la imagen | Trivy (`image`) | Trivy (`image`) |
| Prueba de rendimiento | Contenedor + k6 | Contenedor + k6 |
| Siempre al final | `if: always()` | `post { always { ... } }` |
| Credencial de SonarQube | OIDC (sin secretos) | Jenkins Credentials (`sonarcloud-token`) |
| SAST | CodeQL (`codeql.yml`) | No incluido (integrado con GitHub) |
| Publicación de la imagen y registro del tag en GitOps | Etapas 11 y 12 (solo `main`) | No incluido (fuera del alcance de la referencia) |
