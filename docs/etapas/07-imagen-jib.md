# Etapa 07 – Imagen de contenedor con Jib

**Qué hace:** Empaqueta la aplicación como imagen OCI, sin Dockerfile, etiquetada con el SHA del commit.  
**Obligatoria:** no.  
**Depende de:** [01](01-compilacion-y-pruebas.md).

**Pasos manuales:** ninguno; todo está en el código del repositorio.

## Implementación

**Objetivo:** empaquetar la aplicación como imagen, sin Dockerfile.
**Por qué:** es el artefacto que se desplegará en Kubernetes; Jib separa capas y reconstruye solo lo que cambia.

```bash
./mvnw quarkus:add-extension -Dextensions="container-image-jib"
```

`application.properties`:

```properties
quarkus.container-image.group=taller
quarkus.container-image.name=pqr-service
quarkus.jib.base-jvm-image=registry.access.redhat.com/ubi9/openjdk-25-runtime:1.24-5.1795165358
```

`ci.yml`:

```yaml
- name: Construir imagen de contenedor con Jib
  run: >
    ./mvnw -B package -DskipTests
    -Dquarkus.container-image.build=true
    -Dquarkus.container-image.tag=${{ github.sha }}
- name: Verificar imagen construida
  run: docker images taller/pqr-service
```

- Etiqueta = SHA del commit: cada imagen es rastreable hasta su código.
- Se construye en cada ejecución (PR y `main`); solo en `main` se publica ([etapa 11](11-publicacion-ghcr.md)).

**Evidencia:**

![Imagen construida con Jib en el CI](../evidencias/paso-07-imagen-construida.png)

## Desactivar

Quitar los pasos de construcción y verificación de la imagen; deja sin efecto 08, 09, 11 y 12.

## Problemas conocidos

Ver [problemas y soluciones – Paso 7](../problemas-y-soluciones.md#paso-7-imagen-con-jib).
