# Etapa 01 – Compilación y pruebas

**Qué hace:** Compila y ejecuta las pruebas en cada PR y en cada merge.  
**Obligatoria:** no.  
**Depende de:** [00](00-base-del-pipeline.md). Es la base de casi todas las demás etapas (ver mapa en el README).

**Pasos manuales:** ninguno; todo está en el código del repositorio.

## Implementación

**Objetivo:** compilar y ejecutar las pruebas en cada PR.
**Por qué:** retroalimentación rápida; un PR con pruebas fallidas no se integra.

```yaml
- uses: actions/checkout@v6
  with:
    fetch-depth: 0          # historial completo (Gitleaks y SonarQube)
- uses: actions/setup-java@v6
  with:
    distribution: temurin
    java-version: '25'
    cache: maven            # caché de ~/.m2
- run: ./mvnw -B verify
- if: always()              # guarda reportes aunque fallen las pruebas
  uses: actions/upload-artifact@v7
  with:
    name: reportes-pruebas
    path: target/surefire-reports/
```

**Verificar:** artefacto **reportes-pruebas** en la ejecución.

**Evidencia:**

![Ejecución del CI en verde en un PR](../evidencias/paso-01-ci-verde.png)

## Desactivar

Quitar el paso `./mvnw -B verify` deja sin efecto 02, 03, 06, 07, 08, 09, 11 y 12. No se recomienda.

## Problemas conocidos

Ver [problemas y soluciones – Paso 1](../problemas-y-soluciones.md#paso-1-compilación-y-pruebas).
