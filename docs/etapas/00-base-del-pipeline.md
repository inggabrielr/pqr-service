# Etapa 00 – Base del pipeline

**Qué hace:** Esqueleto del workflow: disparadores, permisos mínimos y versiones fijadas (Maven Wrapper, `.sdkmanrc`).  
**Obligatoria:** no.  
**Depende de:** Ninguna.

**Pasos manuales:** ninguno; todo está en el código del repositorio.

## Implementación

**Objetivo:** que el CI use las mismas versiones que el entorno local.
**Por qué:** evita el "en mi máquina funciona".
**Archivos:** `mvnw`, `mvnw.cmd`, `.mvn/`, `.sdkmanrc`, `.github/workflows/ci.yml`.

```bash
mvn wrapper:wrapper     # genera el Maven Wrapper
./mvnw -v               # verifica Maven y Java 25
sdk env init            # crea .sdkmanrc con la versión de Java activa
mkdir -p .github/workflows
```

Permisos del workflow (mínimo privilegio):

```yaml
permissions:
  contents: read      # solo lectura del repositorio
  id-token: write     # token OIDC para SonarQube Cloud
```

**Verificar:** pestaña **Actions**, ejecución en verde.

## Desactivar

Es la base del archivo `ci.yml`; sin ella no hay pipeline.

## Problemas conocidos

Ver [problemas y soluciones – Paso 0](../problemas-y-soluciones.md#paso-0-base-del-pipeline).
