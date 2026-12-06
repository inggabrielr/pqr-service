# Etapa 04 – Detección de secretos

**Qué hace:** Impide que credenciales lleguen al repositorio: Secret scanning bloquea el push y Gitleaks revisa todo el historial en el CI.  
**Obligatoria:** no.  
**Depende de:** Ninguna (Gitleaks necesita el checkout con historial completo de [00](00-base-del-pipeline.md)).

## Pasos manuales

> [!IMPORTANT]
> **Una vez por repositorio, en GitHub.** **Settings → Advanced Security** → activar **Secret scanning** y **Push protection**. Sin esto, solo queda Gitleaks en el CI (detecta después del push).

## Implementación

**Objetivo:** impedir que credenciales lleguen al repositorio.
**Por qué:** un secreto en el historial de Git queda expuesto aunque se borre después.

| Capa | Dónde actúa | Detecta |
|---|---|---|
| Secret scanning + push protection (GitHub) | Al hacer `git push` | Credenciales de proveedores conocidos |
| Gitleaks (CI) | En cada PR, sobre todo el historial | También patrones genéricos (`api-key=...`) |

GitHub: **Settings → Advanced Security** → activar **Secret scanning** y **Push protection**.

`ci.yml` (después del checkout):

```yaml
- name: Detectar secretos con Gitleaks
  env:
    GITLEAKS_VERSION: 8.30.1
  run: |
    BASE_URL="https://github.com/gitleaks/gitleaks/releases/download/v${GITLEAKS_VERSION}"
    ARCHIVO="gitleaks_${GITLEAKS_VERSION}_linux_x64.tar.gz"
    curl --proto '=https' --tlsv1.2 -sSfL -O "${BASE_URL}/${ARCHIVO}"
    curl --proto '=https' --tlsv1.2 -sSfL -O "${BASE_URL}/gitleaks_${GITLEAKS_VERSION}_checksums.txt"
    sha256sum --check --ignore-missing "gitleaks_${GITLEAKS_VERSION}_checksums.txt"
    tar -xzf "${ARCHIVO}" gitleaks
    ./gitleaks git . --redact --verbose
```

- Descarga solo por HTTPS (también en redirecciones) y validada con *checksum* antes de ejecutar.
- `--redact` oculta el valor del secreto en el log.

**Prueba controlada:** rama con una propiedad `pqr.integracion.api-key=<32 caracteres hexadecimales aleatorios>` en `application.properties` → el CI falla en Gitleaks → cerrar el PR sin merge. El valor no se incluye aquí porque Gitleaks también lo detectaría en la documentación (ver [problemas – Paso 4](../problemas-y-soluciones.md#paso-4-detección-de-secretos)).

**Evidencia:**

![CI detenido por Gitleaks en la prueba controlada](../evidencias/paso-04-gitleaks-secreto.png)

## Desactivar

Quitar del `ci.yml` el paso "Detectar secretos con Gitleaks" y/o desactivar Secret scanning.

## Problemas conocidos

Ver [problemas y soluciones – Paso 4](../problemas-y-soluciones.md#paso-4-detección-de-secretos).
