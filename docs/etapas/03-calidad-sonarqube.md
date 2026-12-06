# Etapa 03 – Calidad con SonarQube Cloud

**Qué hace:** Analiza la calidad del código y bloquea el PR si no cumple el *quality gate*.  
**Obligatoria:** no.  
**Depende de:** [01](01-compilacion-y-pruebas.md) (clases compiladas); [02](02-cobertura-jacoco.md) para la cobertura.

## Pasos manuales

> [!IMPORTANT]
> **Una vez por organización/proyecto, en SonarQube Cloud.** Importar la organización, desactivar **Automatic Analysis** y activar **Secretless analysis for GitHub Actions** (detalle abajo). Sin esto, el paso falla (conflicto con el análisis automático o sin autenticación).

## Implementación

**Objetivo:** analizar calidad y bloquear el PR si el código nuevo no cumple el *quality gate* (Sonar way).
**Por qué:** detecta errores, *code smells*, duplicación y *hotspots* de seguridad.
**Archivos:** `pom.xml`, `ci.yml`.

Configuración en SonarQube Cloud:
1. Login con GitHub → importar la organización `inggabrielr` → instalar la app en el repo → plan gratuito.
2. Proyecto → **Administration → Analysis Method** → desactivar **Automatic Analysis**.
3. Organización → **Administration → Organization settings → Analysis** → activar **Secretless analysis for GitHub Actions**.

`pom.xml` (`<properties>`):

```xml
<sonar.host.url>https://sonarcloud.io</sonar.host.url>
<sonar.organization>inggabrielr</sonar.organization>
<sonar.projectKey>inggabrielr_pqr-service</sonar.projectKey>
<sonar.coverage.jacoco.xmlReportPaths>${project.build.directory}/jacoco-report/jacoco.xml</sonar.coverage.jacoco.xmlReportPaths>
```

`ci.yml`:

```yaml
- uses: actions/cache@v6
  with:
    path: ~/.sonar/cache
    key: ${{ runner.os }}-sonar
    restore-keys: ${{ runner.os }}-sonar
# OIDC: token temporal (30 min) sin secretos guardados; acción de terceros fijada por SHA
- uses: SonarSource/sonarqube-auth-action@b372e2c2930aadfcc4f4399446da1e12772709ad
- env:
    GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
  run: ./mvnw -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar -Dsonar.qualitygate.wait=true
```

- No repite las pruebas: usa las clases compiladas y `jacoco.xml`.
- `sonar.qualitygate.wait=true` hace fallar el CI si el *quality gate* falla.

**Verificar:** en el log, `QUALITY GATE STATUS: PASSED`; comentario de SonarQube Cloud en el PR.

**Evidencia:**

![Quality gate de SonarQube Cloud en el PR](../evidencias/paso-03-sonar-quality-gate.png)

## Desactivar

Quitar del `ci.yml` los pasos de caché de SonarQube, `sonarqube-auth-action` y el análisis `sonar-maven-plugin`; quitar las propiedades `sonar.*` del `pom.xml`.

## Problemas conocidos

Ver [problemas y soluciones – Paso 3](../problemas-y-soluciones.md#paso-3-calidad-con-sonarqube-cloud).
