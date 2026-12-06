# Etapa 02 – Cobertura con JaCoCo

**Qué hace:** Mide la cobertura combinada de pruebas unitarias y `@QuarkusTest`.  
**Obligatoria:** no.  
**Depende de:** [01](01-compilacion-y-pruebas.md).

**Pasos manuales:** ninguno; todo está en el código del repositorio.

## Implementación

**Objetivo:** medir la cobertura de **todas** las pruebas (unitarias y `@QuarkusTest`).
**Por qué:** SonarQube la usa en su *quality gate*.
**Archivos:** `pom.xml`, `application-test.properties`.

`quarkus-jacoco` solo mide `@QuarkusTest`; `jacoco-maven-plugin` mide las unitarias y genera el reporte combinado.

```xml
<dependency>
    <groupId>io.quarkus</groupId>
    <artifactId>quarkus-jacoco</artifactId>
    <scope>test</scope>
</dependency>
```

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.14</version>
    <executions>
        <execution>
            <id>default-prepare-agent</id>
            <goals><goal>prepare-agent</goal></goals>
            <configuration>
                <exclClassLoaders>*QuarkusClassLoader</exclClassLoaders>
                <destFile>${project.build.directory}/jacoco-quarkus.exec</destFile>
                <append>true</append>
            </configuration>
        </execution>
        <execution>
            <id>report</id>
            <phase>verify</phase>
            <goals><goal>report</goal></goals>
            <configuration>
                <dataFile>${project.build.directory}/jacoco-quarkus.exec</dataFile>
                <outputDirectory>${project.build.directory}/jacoco-report</outputDirectory>
            </configuration>
        </execution>
    </executions>
</plugin>
```

`application-test.properties`:

```properties
quarkus.jacoco.reuse-data-file=true   # no borrar los datos de las pruebas unitarias
quarkus.jacoco.report=false           # un solo reporte: el del plugin
```

**Verificar:** `open target/jacoco-report/index.html`; artefacto **reporte-cobertura** en el CI.

**Evidencia:**

![Reporte de cobertura de JaCoCo](../evidencias/paso-02-cobertura.png)

## Desactivar

Quitar `quarkus-jacoco` y el `jacoco-maven-plugin` del `pom.xml`. SonarQube (03) seguirá funcionando sin cobertura (el *quality gate* puede fallar por cobertura 0 % en código nuevo).

## Problemas conocidos

Ver [problemas y soluciones – Paso 2](../problemas-y-soluciones.md#paso-2-cobertura-con-jacoco).
