# Etapa 09 – Rendimiento con k6

**Qué hace:** Prueba de humo de rendimiento sobre la imagen construida, con umbrales que fallan el CI.  
**Obligatoria:** no.  
**Depende de:** [07](07-imagen-jib.md).

**Pasos manuales:** ninguno; todo está en el código del repositorio.

## Implementación

**Objetivo:** detectar regresiones graves de rendimiento sobre la imagen construida.
**Alcance:** prueba de humo (10 usuarios, 30 s). La prueba de carga real corresponde al ambiente de qa (CD).
**Archivos:** `k6/smoke.js`, `ci.yml`.

Umbrales de `k6/smoke.js`:

| Métrica | Umbral |
|---|---|
| `http_req_failed` | < 1 % |
| `http_req_duration` | p(95) < 500 ms |
| `checks` (status 200, id y mensaje correctos) | > 99 % |

`ci.yml`:

```yaml
- name: Levantar la imagen para la prueba de rendimiento
  run: |
    docker run -d --name pqr-service -p 8080:8080 taller/pqr-service:${{ github.sha }}
    for i in $(seq 1 30); do
      if curl -sf http://localhost:8080/q/health/ready > /dev/null; then echo "Servicio listo"; exit 0; fi
      sleep 2
    done
    echo "El servicio no estuvo listo a tiempo"; docker logs pqr-service; exit 1
- name: Prueba de rendimiento con k6
  env:
    K6_VERSION: 1.4.2
    BASE_URL: http://localhost:8080
  run: |
    BASE="https://github.com/grafana/k6/releases/download/v${K6_VERSION}"
    ARCHIVO="k6-v${K6_VERSION}-linux-amd64.tar.gz"
    cd "$RUNNER_TEMP"
    curl --proto '=https' --tlsv1.2 -sSfL -O "${BASE}/${ARCHIVO}"
    curl --proto '=https' --tlsv1.2 -sSfL -O "${BASE}/k6-v${K6_VERSION}-checksums.txt"
    sha256sum --check --ignore-missing "k6-v${K6_VERSION}-checksums.txt"
    tar -xzf "${ARCHIVO}" --strip-components=1 "k6-v${K6_VERSION}-linux-amd64/k6"
    cd "$GITHUB_WORKSPACE"
    "$RUNNER_TEMP/k6" run --summary-export k6-resumen.json k6/smoke.js
- if: always()
  uses: actions/upload-artifact@v7
  with:
    name: resultados-rendimiento
    path: k6-resumen.json
- if: always()
  run: docker rm -f pqr-service || true
```

**Verificar:** resumen de k6 con todos los umbrales en ✓; artefacto **resultados-rendimiento**.

**Evidencia:**

![Resumen de k6 con umbrales cumplidos](../evidencias/paso-09-k6-resumen.png)

## Desactivar

Quitar los pasos de levantar el contenedor, k6, resultados y detener el contenedor.

## Problemas conocidos

Ver [problemas y soluciones – Paso 9](../problemas-y-soluciones.md#paso-9-rendimiento-con-k6).
