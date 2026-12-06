# Etapa 05 – Seguridad del código con CodeQL

**Qué hace:** Análisis SAST del código propio en un workflow separado.  
**Obligatoria:** no.  
**Depende de:** Ninguna (workflow independiente).

## Pasos manuales

> [!IMPORTANT]
> **Una vez por repositorio, en GitHub.** **Settings → Advanced Security → Code scanning**: la configuración **por defecto** debe estar desactivada para usar `codeql.yml` (las dos activas entran en conflicto).

## Implementación

**Objetivo:** análisis SAST del código propio (inyecciones, deserialización insegura, etc.).
**Por qué:** complementa a SonarQube con análisis especializado en flujo de datos.
**Archivo:** `.github/workflows/codeql.yml` (configuración avanzada; la "por defecto" debe estar desactivada en **Settings → Advanced Security**).

```yaml
on:
  pull_request: { branches: [ main ] }
  push: { branches: [ main ] }
  schedule:
    - cron: '27 6 * * 1'        # semanal: reglas nuevas sobre código sin cambios
permissions:
  contents: read
  security-events: write        # publicar hallazgos en Security
jobs:
  analyze:
    name: Análisis de seguridad (CodeQL)
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v6
      - uses: github/codeql-action/init@v4
        with:
          languages: java-kotlin
          build-mode: none          # analiza sin compilar
          queries: security-extended
      - uses: github/codeql-action/analyze@v4
        with:
          category: /language:java-kotlin
```

Workflow separado: necesita `security-events: write` y así no amplía los permisos del CI principal.

**Verificar:** check **Análisis de seguridad (CodeQL)** en el PR; pestaña **Security → Code scanning**.

**Evidencia:**

![Check de CodeQL y pestaña Code scanning](../evidencias/paso-05-codeql.png)

## Desactivar

Borrar `.github/workflows/codeql.yml` y quitar el check `Análisis de seguridad (CodeQL)` del ruleset ([10](10-proteccion-de-main.md)).

## Problemas conocidos

Ver [problemas y soluciones – Paso 5](../problemas-y-soluciones.md#paso-5-codeql).
