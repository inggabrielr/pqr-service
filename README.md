# pqr-service

[![CI](https://github.com/inggabrielr/pqr-service/actions/workflows/ci.yml/badge.svg)](https://github.com/inggabrielr/pqr-service/actions/workflows/ci.yml)
[![CodeQL](https://github.com/inggabrielr/pqr-service/actions/workflows/codeql.yml/badge.svg)](https://github.com/inggabrielr/pqr-service/actions/workflows/codeql.yml)
[![Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=inggabrielr_pqr-service&metric=alert_status)](https://sonarcloud.io/project/overview?id=inggabrielr_pqr-service)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=inggabrielr_pqr-service&metric=coverage)](https://sonarcloud.io/project/overview?id=inggabrielr_pqr-service)

Servicio REST en Quarkus que recibe el id de una PQR y devuelve un mensaje de respuesta,
con un pipeline de Integración Continua (CI) en GitHub Actions. El despliegue (CD) está en
[pqr-service-gitops](https://github.com/inggabrielr/pqr-service-gitops).

Taller CI/CD – Maestría en Arquitectura de Software, Universidad de La Sabana.

## Cómo funciona

```
 PUNTO DE PARTIDA: commit en una rama feature
        │  git push + gh pr create
        ▼
 PR hacia main ──► CI (validar): secretos · pruebas · cobertura · calidad · SAST · dependencias · imagen · escaneo · k6
        │  checks en verde (ruleset)
        ▼
 merge a main ──► CI (validar + entregar): lo anterior + publicar la imagen en GHCR + registrar el tag en pqr-service-gitops
                                                                                         │
                                                                         CD (otro repositorio): Argo CD despliega en dev
```

- **Los PR validan, `main` entrega:** las etapas 11 y 12 solo se ejecutan en el push a `main`.
- **Modular:** cada etapa se puede activar o quitar por separado ([catálogo](#etapas-del-pipeline-activar-solo-lo-que-se-necesita)).

## Punto de partida: dónde se hace cada commit

| Quiero… | Commit en | Cómo | Qué pasa |
|---|---|---|---|
| Cambiar el código, las pruebas o el pipeline | Este repositorio, rama `feature/<nombre>` | PR hacia `main` | El CI valida el PR; con los checks en verde se permite el merge |
| Integrar el cambio | Este repositorio, `main` | `gh pr merge --squash` (no hay push directo: [etapa 10](docs/etapas/10-proteccion-de-main.md)) | El CI valida otra vez, publica la imagen y registra el tag de dev en pqr-service-gitops |
| Desplegar o promover a prod | [pqr-service-gitops](https://github.com/inggabrielr/pqr-service-gitops) | Ver su documentación | Argo CD despliega |

Flujo de trabajo con ramas:

Partir de `main` actualizado:

```bash
git checkout main && git pull
```

Crear la rama del cambio:

```bash
git checkout -b feature/<nombre>
```

Validar localmente:

```bash
./mvnw -B verify
```

Guardar y subir:

```bash
git add <archivos> && git commit -m "<mensaje>" && git push -u origin feature/<nombre>
```

Abrir el PR (dispara el CI) y seguirlo:

```bash
gh pr create --base main --title "<título>" --body "<descripción>" && gh pr checks --watch
```

Integrar con el CI en verde y volver a `main`:

```bash
gh pr merge --squash --delete-branch && git checkout main && git pull
```

| Disparador (`on:` en `ci.yml`) | Cuándo | Para qué |
|---|---|---|
| `pull_request` hacia `main` | Se abre un PR o se suben commits a uno abierto | Validar el cambio antes de integrarlo |
| `push` a `main` | Merge de un PR | Validar la integración real y entregar (etapas 11 y 12) |

## ⚠️ Pasos manuales — configuración fuera del código

> [!IMPORTANT]
> El pipeline está como código en `.github/workflows/`, pero varias etapas dependen de **configuraciones que no viven
> en el repositorio** (GitHub, SonarQube Cloud, secretos). Se hacen **a mano, una sola vez**. Si una etapa se usa sin
> su configuración, el CI **falla** en esa etapa o la etapa **no tiene efecto**.

| Etapa | Paso manual | Dónde | Frecuencia | Si no se hace | Detalle |
|---|---|---|---|---|---|
| **03 SonarQube** | Importar la organización; desactivar *Automatic Analysis*; activar *Secretless analysis* | SonarQube Cloud | Una vez por organización/proyecto | El paso de SonarQube falla | [03](docs/etapas/03-calidad-sonarqube.md#pasos-manuales) |
| **04 Secretos** | Activar *Secret scanning* y *Push protection* | GitHub → Settings → Advanced Security | Una vez por repositorio | Solo queda Gitleaks (detecta después del push) | [04](docs/etapas/04-deteccion-de-secretos.md#pasos-manuales) |
| **05 CodeQL** | Desactivar la configuración **por defecto** de CodeQL | GitHub → Settings → Advanced Security | Una vez por repositorio | Conflicto entre las dos configuraciones | [05](docs/etapas/05-sast-codeql.md#pasos-manuales) |
| **06 Dependencias** | Activar *Dependency graph*, *Dependabot alerts* y *security updates* | GitHub → Settings → Advanced Security | Una vez por repositorio | Dependabot no genera alertas ni PR | [06](docs/etapas/06-dependencias.md#pasos-manuales) |
| **08 Escaneo de imagen** | Renovar las excepciones de `.trivyignore` al vencer | Este repositorio | **Periódico** (vencen el 2026-12-31) | El CI falla al vencer | [08](docs/etapas/08-escaneo-de-la-imagen.md#pasos-manuales) |
| **10 Protección de `main`** | Crear el ruleset `proteccion-main` | GitHub → Settings → Rules | Una vez por repositorio | El CI informa pero **no bloquea** | [10](docs/etapas/10-proteccion-de-main.md#pasos-manuales) |
| **11 Publicación** | Paquete público y acceso de Actions | GitHub → Packages → Package settings | Una vez, tras la primera publicación | Los clústeres no pueden descargar la imagen sin credenciales | [11](docs/etapas/11-publicacion-ghcr.md#pasos-manuales) |
| **12 Entrega a GitOps** | Deploy key en pqr-service-gitops + secreto `GITOPS_DEPLOY_KEY` | Terminal (`ssh-keygen`, `gh`) | Una vez por repositorio | El paso falla (`Permission denied`) | [12](docs/etapas/12-entrega-a-gitops.md#pasos-manuales) |

### Lo que no se automatiza desde el pipeline

| Paso | Por qué el pipeline no puede hacerlo | Cómo se automatizaría |
|---|---|---|
| Ajustes del repositorio (Advanced Security, rulesets, paquetes) | Son configuración de GitHub; el `GITHUB_TOKEN` no tiene permisos de administración | Terraform con el provider de GitHub, o un script con `gh api` |
| Configuración de SonarQube Cloud | Es otra plataforma; requiere un administrador de la organización | API de SonarQube Cloud |
| Deploy key y secreto | Crear credenciales desde el propio pipeline las expondría | Terraform (provider de GitHub) con las llaves en un gestor de secretos |

## Etapas del pipeline: activar solo lo que se necesita

Cada etapa tiene su documento con: qué hace, **de qué depende**, **pasos manuales**, implementación, evidencia,
**cómo desactivarla** y problemas conocidos. Ninguna es obligatoria; algunas dependen de otras:

```
00 Base del pipeline
 ├── 01 Compilación y pruebas ─┬── 02 Cobertura ──── 03 SonarQube (usa la cobertura de 02)
 │                             ├── 06 Dependencias (Trivy usa ~/.m2)
 │                             └── 07 Imagen Jib ─┬── 08 Escaneo de la imagen
 │                                                ├── 09 Rendimiento k6
 │                                                └── 11 Publicación en GHCR (solo main) ── 12 Entrega a GitOps (solo main)
 ├── 04 Detección de secretos   (independiente)
 ├── 05 CodeQL                  (workflow independiente)
 └── 10 Protección de main      (independiente; usa los checks como requisito)
```

| # | Etapa | Herramienta | Steps en el workflow | Por qué en ese orden |
|---|---|---|---|---|
| 00 | [Base del pipeline](docs/etapas/00-base-del-pipeline.md) | GitHub Actions, Maven Wrapper, SDKMAN | Disparadores, permisos, checkout (`fetch-depth: 0`) | Todo lo demás necesita el código y su historial |
| 04 | [Detección de secretos](docs/etapas/04-deteccion-de-secretos.md) | Gitleaks + Secret scanning | Gitleaks | Control rápido: no se compila un cambio que expone credenciales |
| 01 | [Compilación y pruebas](docs/etapas/01-compilacion-y-pruebas.md) | Maven + JUnit | `./mvnw -B verify` · reportes | Núcleo del CI |
| 02 | [Cobertura](docs/etapas/02-cobertura-jacoco.md) | JaCoCo | (dentro de `verify`) · reporte | La usa SonarQube |
| 06 | [Dependencias](docs/etapas/06-dependencias.md) | Trivy (`fs`) + Dependabot | Trivy | Necesita las dependencias ya resueltas |
| 03 | [Calidad](docs/etapas/03-calidad-sonarqube.md) | SonarQube Cloud (OIDC) | Caché · autenticación · análisis + *quality gate* | Necesita clases compiladas y cobertura |
| 07 | [Imagen](docs/etapas/07-imagen-jib.md) | Jib | Construcción (etiqueta = SHA) | Solo se empaqueta lo que pasó los controles |
| 08 | [Escaneo de la imagen](docs/etapas/08-escaneo-de-la-imagen.md) | Trivy (`image`) | Escaneo | Antes de cualquier publicación |
| 09 | [Rendimiento](docs/etapas/09-rendimiento-k6.md) | k6 | Contenedor · k6 · resultados | Prueba el artefacto real |
| 11 | [Publicación](docs/etapas/11-publicacion-ghcr.md) | GitHub Container Registry | Login · `docker tag` + `push` (solo `main`) | Solo se publica lo validado |
| 12 | [Entrega a GitOps](docs/etapas/12-entrega-a-gitops.md) | Deploy key + `yq` | Commit de `image.tag` de dev (solo `main`) | Después de publicar |
| 05 | [CodeQL](docs/etapas/05-sast-codeql.md) | CodeQL | Workflow `codeql.yml` | En paralelo, con permisos propios |
| 10 | [Protección de `main`](docs/etapas/10-proteccion-de-main.md) | Rulesets de GitHub | Configuración de GitHub | Hace obligatorios los checks |

La numeración es la del orden en que se construyó el pipeline; la tabla muestra el orden de ejecución.

```mermaid
flowchart LR
    PR[PR o push a main] --> GL[04 Gitleaks]
    GL --> BT[01-02 Compilar, probar<br/>y cobertura]
    BT --> TD[06 Trivy<br/>dependencias]
    TD --> SQ[03 SonarQube<br/>quality gate]
    SQ --> IMG[07 Imagen Jib]
    IMG --> TI[08 Trivy imagen]
    TI --> K6[09 k6]
    K6 --> PUB[11 Publicar en GHCR<br/>solo main]
    PUB --> GO[12 Tag de dev<br/>en GitOps · solo main]
    PR --> CQ[05 CodeQL<br/>workflow paralelo]
```

## El servicio

| Endpoint | Respuesta |
|---|---|
| `GET /pqr/{id}` | `{"id":"PQR-2026","mensaje":"La PQR PQR-2026 fue asignada a un asesor especializado."}` |
| `GET /q/health/live` · `GET /q/health/ready` | Salud de la aplicación (sondas de Kubernetes) |
| `GET /q/metrics` | Métricas para Prometheus (Micrometer), con histograma de latencia de `http.server.requests` |

- El `id` solo admite letras, números y guiones (máx. 20); otro valor devuelve `400`.
- Pruebas: unitarias (`PqrServiceTest`), de API (`PqrResourceTest`, `@QuarkusTest`, incluye `/q/metrics`) y de
  demostración (`DemostracionProteccionRamaTest`).

## Ejecución local

Requisitos: Java 25 y Maven ([entorno local](docs/entorno-local.md)).

Modo desarrollo (puerto 9090):

```bash
./mvnw quarkus:dev
```

```bash
curl http://localhost:9090/pqr/PQR-2026
```

Pruebas y cobertura:

```bash
./mvnw clean verify
```

## Alcance y límite con el CD

El CI termina con la **imagen validada y publicada** en GHCR (`ghcr.io/inggabrielr/pqr-service:<sha>`) y su tag
registrado en dev en [pqr-service-gitops](https://github.com/inggabrielr/pqr-service-gitops).

| Fase | Repositorio | Responsable |
|---|---|---|
| Validar y publicar la imagen | `pqr-service` | GitHub Actions |
| Registrar el tag de dev | `pqr-service` → `pqr-service-gitops` | CI con deploy key |
| Desplegar en Kubernetes | `pqr-service-gitops` | Argo CD + Helm |
| Promover a prod | `pqr-service-gitops` | Workflow con aprobación manual |

## Arquitectura

![Arquitectura CI/CD](docs/arquitectura/arquitectura-bloques.png)

Más vistas: [flujo (actividad UML)](docs/arquitectura/flujo-actividad.png) · [pipelines](docs/arquitectura/pipelines.png) ·
[fuente draw.io](docs/arquitectura/arquitectura-cicd-gcp.drawio)

## Documentación

| Documento | Contenido |
|---|---|
| [Entorno local](docs/entorno-local.md) | Herramientas, ejecución y reproducción local de los controles |
| Etapas [00](docs/etapas/00-base-del-pipeline.md) · [01](docs/etapas/01-compilacion-y-pruebas.md) · [02](docs/etapas/02-cobertura-jacoco.md) · [03](docs/etapas/03-calidad-sonarqube.md) · [04](docs/etapas/04-deteccion-de-secretos.md) · [05](docs/etapas/05-sast-codeql.md) · [06](docs/etapas/06-dependencias.md) · [07](docs/etapas/07-imagen-jib.md) · [08](docs/etapas/08-escaneo-de-la-imagen.md) · [09](docs/etapas/09-rendimiento-k6.md) · [10](docs/etapas/10-proteccion-de-main.md) · [11](docs/etapas/11-publicacion-ghcr.md) · [12](docs/etapas/12-entrega-a-gitops.md) | Una etapa del pipeline por documento |
| [Problemas y soluciones](docs/problemas-y-soluciones.md) | Inconvenientes por etapa: síntoma, causa y solución |
| [Selección de herramientas](docs/seleccion-herramientas.md) | Justificación según el contexto, alternativas y contrapartidas |
| [ADR 0001](docs/adr/0001-github-actions-en-lugar-de-jenkins.md) | GitHub Actions como motor de CI; Jenkinsfile de referencia |
| [Evidencias](docs/evidencias/) | Capturas `paso-<etapa>-<tema>.png`, mostradas en cada etapa |

## Enlaces

| Recurso | Enlace |
|---|---|
| Ejecuciones del CI | [GitHub Actions](https://github.com/inggabrielr/pqr-service/actions) |
| Calidad y cobertura | [SonarQube Cloud](https://sonarcloud.io/project/overview?id=inggabrielr_pqr-service) |
| Alertas de seguridad | [Security](https://github.com/inggabrielr/pqr-service/security) |
| Imagen publicada | [Packages](https://github.com/inggabrielr/pqr-service/pkgs/container/pqr-service) |
| Despliegue (CD, GitOps) | [pqr-service-gitops](https://github.com/inggabrielr/pqr-service-gitops) |

## Estructura

```
.github/workflows/ci.yml       pipeline principal (etapas 00–04, 06–09, 11, 12)
.github/workflows/codeql.yml   SAST (etapa 05)
.github/dependabot.yml         actualizaciones automáticas (etapa 06)
.trivyignore                   excepciones de vulnerabilidades con vencimiento (etapa 08)
Jenkinsfile                    stages equivalentes en Jenkins (referencia, no ejecutado; ver ADR 0001)
k6/smoke.js                    prueba de rendimiento (etapa 09)
src/                           código y pruebas
docs/                          documentación, arquitectura, ADR y evidencias
```

## Versiones de referencia

| Componente | Versión |
|---|---|
| Java / Quarkus | 25 (Temurin) / 3.40.1.2 (LTS) |
| JaCoCo | 0.8.14 |
| Gitleaks / Trivy / k6 | 8.30.1 / 0.76.2 / 1.4.2 |
| Imagen base | `ubi9/openjdk-25-runtime:1.24-5.1795165358` |
| Registro de imágenes | GitHub Container Registry (`ghcr.io/inggabrielr/pqr-service`) |
| Acciones | `checkout@v6`, `setup-java@v6`, `upload-artifact@v7`, `cache@v6`, `codeql-action@v4` |

Las versiones de Gitleaks, Trivy y k6 están en variables del `ci.yml` y **Dependabot no las actualiza**;
revisarlas con `gh release list -R <dueño>/<repo> --limit 3`.
