# Etapa 12 – Registro del tag en el repositorio GitOps

**Qué hace:** Solo en `main`, después de publicar: escribe el nuevo `image.tag` de dev en [pqr-service-gitops](https://github.com/inggabrielr/pqr-service-gitops). Es la entrega del CI al CD.  
**Obligatoria:** no.  
**Depende de:** [11](11-publicacion-ghcr.md). Del lado del CD, el componente 02 (ambiente dev) de pqr-service-gitops.

## Pasos manuales

> [!IMPORTANT]
> **Una vez por repositorio.** Deploy key con escritura en pqr-service-gitops y secreto `GITOPS_DEPLOY_KEY` en este repositorio (detalle abajo). Sin ellos, el paso falla con `Permission denied (publickey)`.

## Implementación

**Objetivo:** que cada imagen publicada desde `main` llegue a dev sin intervención manual.
**Por qué:** Argo CD vigila Git, no el registro de imágenes; el aviso de una versión nueva es un commit
en `environments/dev/values.yaml` de [pqr-service-gitops](https://github.com/inggabrielr/pqr-service-gitops).

```
merge a main → CI valida y publica :<sha> → commit del bot en pqr-service-gitops (image.tag de dev)
             → Argo CD detecta el commit → despliega <sha> en dev (en todos los clústeres que vigilan el repo)
```

### Credencial: deploy key

El `GITHUB_TOKEN` solo puede escribir en su propio repositorio. Para escribir en `pqr-service-gitops` se usa
una **deploy key**: llave SSH limitada a un único repositorio.

| Parte | Dónde | Permiso |
|---|---|---|
| Llave pública | `pqr-service-gitops` → Settings → Deploy keys | Lectura y escritura, solo ese repositorio |
| Llave privada | `pqr-service` → Settings → Secrets → `GITOPS_DEPLOY_KEY` | Solo la usa el CI; cifrada |

Autenticación por firma: la llave privada firma un reto y GitHub lo verifica con la pública; la llave privada nunca viaja.

Generar el par (fuera de cualquier repositorio; sin contraseña porque la usa el CI):

```bash
ssh-keygen -t ed25519 -C "ci-pqr-service-a-gitops" -f gitops-deploy-key -N ""
```

Registrar la llave pública con permiso de escritura:

```bash
gh repo deploy-key add gitops-deploy-key.pub -R inggabrielr/pqr-service-gitops --allow-write --title "CI de pqr-service (actualiza image.tag de dev)"
```

Guardar la llave privada como secreto del repositorio del CI:

```bash
gh secret set GITOPS_DEPLOY_KEY -R inggabrielr/pqr-service < gitops-deploy-key
```

Probar la autenticación (responde con el nombre del repositorio, no del usuario):

```bash
ssh -i gitops-deploy-key -o IdentitiesOnly=yes -T git@github.com
```

Borrar las llaves locales (la pública queda en GitHub y la privada en el secreto):

```bash
rm gitops-deploy-key gitops-deploy-key.pub
```

**Rotación:** generar un par nuevo, repetir el registro (el secreto se sobrescribe) y borrar la deploy key anterior.

### Paso del CI

| Parte | Decisión |
|---|---|
| Condición | Solo en push a `main`, después de publicar la imagen |
| Llave | Archivo temporal con permisos `600`, borrado al terminar (`trap`) |
| Verificación del servidor | `known_hosts` con las llaves oficiales de GitHub obtenidas por HTTPS (`api.github.com/meta`) |
| Edición | `yq` cambia solo `.image.tag` de `environments/dev/values.yaml` |
| Sin cambios | Si el tag ya era ese, no hay commit (reejecuciones seguras) |
| Autor | `github-actions[bot]`: se distingue lo que hace el CI de lo que hace una persona |
| Trazabilidad | El mensaje incluye el enlace al commit de código de origen |
| Concurrencia | Si el push es rechazado por otro merge, `pull --rebase` y reintento (máx. 3) |

```yaml
- name: Actualizar image.tag de dev en pqr-service-gitops
  if: github.event_name == 'push' && github.ref == 'refs/heads/main'
  env:
    GITOPS_DEPLOY_KEY: ${{ secrets.GITOPS_DEPLOY_KEY }}
    NUEVO_TAG: ${{ github.sha }}
  run: |
    # llave temporal + known_hosts oficiales de GitHub
    git clone --depth 1 git@github.com:inggabrielr/pqr-service-gitops.git "$RUNNER_TEMP/gitops"
    yq -i '.image.tag = strenv(NUEVO_TAG)' environments/dev/values.yaml
    git commit -am "Desplegar pqr-service ${NUEVO_TAG:0:12} en dev" -m "Origen: <commit de código>"
    git push origin HEAD:main
```

Versión completa en [`.github/workflows/ci.yml`](../../.github/workflows/ci.yml).

### Verificar (lado del CI)

El último commit de pqr-service-gitops es de `github-actions[bot]` ("Desplegar pqr-service … en dev") y su enlace
"Origen" apunta al commit de código integrado.

```bash
gh api repos/inggabrielr/pqr-service-gitops/commits --jq '.[0] | .commit.author.name + " | " + .commit.message'
```

Lo que ocurre después (Argo CD despliega en dev, promoción a prod) se documenta en
[pqr-service-gitops – flujo completo](https://github.com/inggabrielr/pqr-service-gitops/blob/main/docs/flujo-completo.md).

**Evidencia:**

![Commit del CI en el repositorio GitOps](../evidencias/paso-12-commit-gitops.png)

## Desactivar

Quitar el paso "Actualizar image.tag de dev en pqr-service-gitops" y el secreto. La versión de dev se cambiaría con un commit manual en pqr-service-gitops.
