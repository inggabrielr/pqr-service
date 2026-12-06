# Etapa 11 – Publicación de la imagen en GHCR

**Qué hace:** Solo en `main`: publica en GitHub Container Registry la misma imagen validada, etiquetada con el SHA.  
**Obligatoria:** no.  
**Depende de:** [07](07-imagen-jib.md); recomendado después de [08](08-escaneo-de-la-imagen.md) y [09](09-rendimiento-k6.md) para publicar solo lo validado.

## Pasos manuales

> [!IMPORTANT]
> **Una vez, después de la primera publicación, en GitHub.** Paquete `pqr-service` → **Package settings** → **Change visibility → Public** (los clústeres lo descargan sin credenciales) y, en **Manage Actions access**, el repositorio `pqr-service` con rol *Write*.

## Implementación

**Objetivo:** entregar al CD un artefacto versionado, inmutable y trazable a su commit.
**Por qué:** el CI termina cuando el artefacto validado queda disponible; el CD
([pqr-service-gitops](https://github.com/inggabrielr/pqr-service-gitops)) despliega ese mismo artefacto.

| Decisión | Justificación |
|---|---|
| Solo en push a `main` | Los PR validan; solo lo integrado se publica |
| Misma imagen validada (`docker tag` + `push`, sin reconstruir) | Se despliega exactamente lo que Trivy escaneó y k6 probó |
| Etiqueta = SHA del commit, sin `latest` | Versiones inmutables y trazables |
| `GITHUB_TOKEN` + `packages: write` | Credencial temporal por ejecución; sin secretos guardados |
| Paquete público | Cualquier clúster lo descarga sin credenciales (local, DigitalOcean, GCP) |
| Etiqueta OCI `org.opencontainers.image.source` | Vincula el paquete con el repositorio |

```properties
# application.properties
quarkus.jib.labels."org.opencontainers.image.source"=https://github.com/inggabrielr/pqr-service
```

```yaml
permissions:
  contents: read
  id-token: write
  packages: write

- name: Iniciar sesión en GitHub Container Registry
  if: github.event_name == 'push' && github.ref == 'refs/heads/main'
  env:
    GHCR_TOKEN: ${{ secrets.GITHUB_TOKEN }}
  run: echo "$GHCR_TOKEN" | docker login ghcr.io -u "${{ github.actor }}" --password-stdin

- name: Publicar la imagen en GHCR
  if: github.event_name == 'push' && github.ref == 'refs/heads/main'
  env:
    ORIGEN: taller/pqr-service:${{ github.sha }}
    DESTINO: ghcr.io/${{ github.repository_owner }}/pqr-service:${{ github.sha }}
  run: |
    docker tag "$ORIGEN" "$DESTINO"
    docker push "$DESTINO"
```

| Ejecución | `github.event_name` | Pasos de publicación |
|---|---|---|
| PR | `pull_request` | Omitidos (*skipped*) |
| Merge a `main` | `push` | Se ejecutan |

Consumir la imagen publicada (sin autenticación):

```bash
docker pull ghcr.io/inggabrielr/pqr-service:<sha-del-commit>
```

Ubicación en GitHub: repositorio → columna derecha → **Packages → pqr-service**.

**Evidencia:**

![Pasos de publicación omitidos en el PR](../evidencias/paso-11-pasos-omitidos-pr.png)

![Imagen publicada en GHCR](../evidencias/paso-11-imagen-publicada.png)

## Desactivar

Quitar los pasos "Iniciar sesión en GitHub Container Registry" y "Publicar la imagen en GHCR" y el permiso `packages: write`. Deja sin efecto 12.

## Problemas conocidos

Ver [problemas y soluciones – Paso 11](../problemas-y-soluciones.md#paso-11-publicación-de-la-imagen).
