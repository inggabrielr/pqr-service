# Etapa 10 – Protección de la rama `main`

**Qué hace:** Ningún cambio llega a `main` sin PR y sin el CI en verde.  
**Obligatoria:** no.  
**Depende de:** Ninguna para crearla; los checks obligatorios deben existir (job del CI y, si se usa, CodeQL de [05](05-sast-codeql.md)).

## Pasos manuales

> [!IMPORTANT]
> **Una vez por repositorio, en GitHub.** Crear el ruleset `proteccion-main` (detalle abajo). Sin él, el CI informa pero **no bloquea**: se puede integrar con checks en rojo o hacer push directo a `main`.

## Implementación

**Objetivo:** que ningún cambio llegue a `main` sin pasar por el pipeline.
**Por qué:** convierte las buenas prácticas en reglas obligatorias.

GitHub: **Settings → Rules → Rulesets → New branch ruleset**

| Opción | Valor |
|---|---|
| Nombre / estado | `proteccion-main` / **Active** |
| Bypass list | Vacía (aplica también al dueño del repo) |
| Target | Default branch (`main`) |
| Restrict deletions | Activa |
| Block force pushes | Activa |
| Require a pull request before merging | Activa; **0 aprobaciones** (un solo desarrollador); resolver conversaciones; solo **Squash** |
| Require status checks to pass | Activa; rama actualizada; checks `Compilar, probar y analizar` y `Análisis de seguridad (CodeQL)` |

### Demostración del bloqueo

Prueba de demostración `DemostracionProteccionRamaTest` controlada por la propiedad `taller.demo.fallo-ci`
en `application-test.properties`:

| Valor | Efecto |
|---|---|
| `false` (siempre en `main`) | La prueba se omite (`assumeTrue`) → CI en verde |
| `true` (solo en rama de prueba) | Falla con un mensaje "BLOQUEO INTENCIONAL" → merge bloqueado |

Diseño *fail-safe*: si queda en `true` por error, solo bloquea el merge.

```bash
git checkout -b test/proteccion-rama
# application-test.properties: taller.demo.fallo-ci=true
git commit -am "Demostración: activar el fallo intencional del CI"
git push -u origin test/proteccion-rama
gh pr create --base main --title "Demostración: protección de rama" --body "Debe quedar bloqueado"
gh pr checks --watch                                   # CI en rojo
gh pr merge --squash                                   # rechazado por GitHub
gh pr close test/proteccion-rama --delete-branch       # limpieza
```

Push directo a `main` (también debe ser rechazado):

```bash
git commit --allow-empty -m "Prueba: push directo a main" && git push
git reset --hard origin/main      # descartar el commit local de prueba
```

**Evidencia:**

![PR con merge bloqueado por el CI en rojo](../evidencias/paso-10-merge-bloqueado.png)

![Push directo a main rechazado](../evidencias/paso-10-push-rechazado.png)

## Desactivar

Desactivar o borrar el ruleset en **Settings → Rules → Rulesets**.

## Problemas conocidos

Ver [problemas y soluciones – Paso 10](../problemas-y-soluciones.md#paso-10-protección-de-la-rama-main).
