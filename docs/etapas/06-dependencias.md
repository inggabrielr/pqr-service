# Etapa 06 – Dependencias de terceros

**Qué hace:** Trivy bloquea el PR con dependencias vulnerables; Dependabot las mantiene actualizadas.  
**Obligatoria:** no.  
**Depende de:** [01](01-compilacion-y-pruebas.md) (Trivy usa las dependencias ya descargadas en `~/.m2`). Dependabot: ninguna.

## Pasos manuales

> [!IMPORTANT]
> **Una vez por repositorio, en GitHub.** **Settings → Advanced Security** → activar **Dependency graph**, **Dependabot alerts** y **Dependabot security updates**. Sin esto, `dependabot.yml` no genera alertas ni PR.

## Implementación

**Objetivo:** bloquear dependencias con vulnerabilidades conocidas y mantenerlas actualizadas.

| Herramienta | Rol |
|---|---|
| Dependabot | Vigila `main`: alertas y PR automáticos de actualización (Maven y GitHub Actions) |
| Trivy (`fs`) | Bloquea el PR si trae dependencias ALTAS o CRÍTICAS con corrección disponible |

GitHub: **Settings → Advanced Security** → activar **Dependency graph**, **Dependabot alerts** y **Dependabot security updates**.

`.github/dependabot.yml`:

```yaml
version: 2
updates:
  - package-ecosystem: maven
    directory: "/"
    schedule: { interval: weekly }
    open-pull-requests-limit: 5
    groups:
      quarkus:
        patterns: [ "io.quarkus*" ]
  - package-ecosystem: github-actions
    directory: "/"
    schedule: { interval: weekly }
```

`ci.yml` (después de "Compilar y ejecutar pruebas"):

```yaml
- name: Revisar dependencias con Trivy
  env:
    TRIVY_VERSION: 0.76.2
  run: |
    BASE_URL="https://github.com/aquasecurity/trivy/releases/download/v${TRIVY_VERSION}"
    ARCHIVO="trivy_${TRIVY_VERSION}_Linux-64bit.tar.gz"
    curl --proto '=https' --tlsv1.2 -sSfL -O "${BASE_URL}/${ARCHIVO}"
    curl --proto '=https' --tlsv1.2 -sSfL -O "${BASE_URL}/trivy_${TRIVY_VERSION}_checksums.txt"
    sha256sum --check --ignore-missing "trivy_${TRIVY_VERSION}_checksums.txt"
    tar -xzf "${ARCHIVO}" trivy
    ./trivy fs . --scanners vuln --severity HIGH,CRITICAL --ignore-unfixed --offline-scan --exit-code 1
```

Va después de compilar: usa las dependencias ya descargadas en `~/.m2` (`--offline-scan`), sin consultar Maven Central.

**Prueba controlada:** rama con `org.apache.commons:commons-text:1.9` (CVE-2022-42889) → el CI falla en Trivy → cerrar el PR sin merge.

**Evidencia:**

![CI detenido por Trivy con commons-text 1.9](../evidencias/paso-06-trivy-dependencia.png)

![PR automáticos de Dependabot](../evidencias/paso-06-dependabot-prs.png)

## Desactivar

Trivy: quitar el paso "Revisar dependencias con Trivy". Dependabot: borrar `.github/dependabot.yml`.

## Problemas conocidos

Ver [problemas y soluciones – Paso 6](../problemas-y-soluciones.md#paso-6-dependencias-de-terceros).
