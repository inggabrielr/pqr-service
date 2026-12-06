# Etapa 08 – Escaneo de la imagen con Trivy

**Qué hace:** Revisa todas las capas de la imagen (sistema base, Java, librerías) antes de publicarla.  
**Obligatoria:** no.  
**Depende de:** [07](07-imagen-jib.md). Reutiliza el binario de Trivy descargado en [06](06-dependencias.md); si 06 no está, agregar su descarga verificada.

## Pasos manuales

> [!IMPORTANT]
> **Periódico (mantenimiento).** Las excepciones de `.trivyignore` vencen (`exp:`). Al vencer, el CI falla: buscar una etiqueta nueva de la imagen base y renovar o quitar excepciones (ver problemas 8.1 y 8.2).

## Implementación

**Objetivo:** revisar todas las capas de la imagen: sistema operativo base, Java y librerías.
**Por qué:** una imagen puede ser vulnerable por su imagen base aunque el código esté limpio.

```yaml
- name: Escanear imagen con Trivy
  run: >
    ./trivy image taller/pqr-service:${{ github.sha }}
    --scanners vuln --severity HIGH,CRITICAL --ignore-unfixed --offline-scan --exit-code 1
```

Imagen base fijada (hoy `1.24-5.1795165358`) tras comparar alternativas con Trivy; hallazgos residuales sin imagen corregida
documentados en `.trivyignore` con fecha de vencimiento (ver [problemas – Paso 8](../problemas-y-soluciones.md#paso-8-escaneo-de-la-imagen-con-trivy)).

```bash
# Consultar etiquetas y escanear una imagen base candidata
skopeo list-tags docker://registry.access.redhat.com/ubi9/openjdk-25-runtime | grep '"1\.' | tail -15
trivy image --ignorefile /dev/null registry.access.redhat.com/ubi9/openjdk-25-runtime:<etiqueta> --scanners vuln --severity HIGH,CRITICAL --ignore-unfixed
```

**Evidencia:**

![Hallazgos de la imagen base y comparación de etiquetas](../evidencias/paso-08-trivy-imagen.png)

## Desactivar

Quitar el paso "Escanear imagen con Trivy".

## Problemas conocidos

Ver [problemas y soluciones – Paso 8](../problemas-y-soluciones.md#paso-8-escaneo-de-la-imagen-con-trivy).
