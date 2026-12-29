# gha-lab 🧪

Laboratorio personal para dominar **GitHub Actions**, nivel por nivel.
Proyecto base: Java 21 + Maven + JUnit 5.

## Progreso

- [x] Nivel 0 – Setup del proyecto
- [x] Nivel 1 – Anatomía y triggers
- [x] Nivel 2 – Contextos, expresiones y variables
- [x] Nivel 3 – Múltiples jobs, dependencias y condiciones
- [x] Nivel 4 – Matrix
- [ ] Nivel 5 – Cache y artifacts
- [ ] Nivel 6 – Seguridad del workflow

---

## Nivel 0 – Setup del proyecto

**Lo que hice:** creé un proyecto Maven con una clase `Calculator` y sus tests, y lo subí a GitHub.

**Lo que aprendí:**
- `cat > archivo << 'EOF' ... EOF` crea un archivo desde la terminal con todo lo que esté entre las dos marcas.
- El IDE crea el archivo **dentro de la carpeta donde hago clic derecho**. Fijarme bien en cuál.
- Git **no sube carpetas vacías**. Por eso se usa un archivo `.gitkeep` como placeholder.
- `git add` toma una **foto** del archivo en ese momento. Si lo edito después, tengo que volver a hacer `git add`.
- El `.gitignore` evita subir basura como `target/` o `.idea/`.

```
Mi carpeta ──git add──▶ Staging ──git commit──▶ Repo local ──git push──▶ GitHub
```

---

## Nivel 1 – Anatomía y triggers

**Lo que hice:** mi primer workflow (`01-triggers.yml`) que corre los tests en cada push y PR.

### Anatomía de un workflow

```yaml
name: Nombre en la pestaña Actions
on:                # CUÁNDO corre
  push:
jobs:              # QUÉ corre
  mi-job:
    runs-on: ubuntu-latest   # en qué máquina
    steps:                   # pasos, en orden
      - uses: actions/checkout@v5   # una action ya hecha
      - run: mvn test               # un comando mío
```

| Parte | Qué es |
|---|---|
| **Workflow** | el archivo `.yml` completo |
| **Job** | grupo de steps que corre en **una máquina nueva y vacía** |
| **Step** | un paso: es `uses` o `run` |
| **Runner** | la máquina virtual que GitHub presta |

### `uses` vs `run`

- **`uses`** = usar una action que alguien ya hizo (`dueño/repo@versión`). Ahorra un montón de comandos.
- **`run`** = mis propios comandos de terminal.
- Se combinan en el mismo job. Todos los steps de un job comparten la misma máquina, por eso lo que hace uno (bajar código, instalar Java) le sirve al siguiente.

### Triggers (cuándo corre)

| Trigger | Corre cuando... |
|---|---|
| `push` + `branches: [main]` | hago push a main |
| `paths-ignore: ["**.md"]` | ...menos si solo cambié archivos `.md` (lista negra) |
| `paths: [...]` | ...solo si cambió alguno de esos archivos (lista blanca) |
| `pull_request` | abro un PR o le subo commits |
| `workflow_dispatch` | lo corro a mano con el botón **Run workflow** |
| `schedule` | a la hora del cron (en **UTC**) |
| `tags: ["v*"]` | creo y subo un tag tipo `v1.0.0` |

### `workflow_dispatch` en sencillo

- Sin él, **no existe** el botón **Run workflow**.
- Los `inputs` son las **preguntas del formulario** que sale al darle al botón.
- `description` = el texto que veo en el formulario. La clave (`environment`) = el nombre que uso en el código: `${{ inputs.environment }}`.
- `type` decide el campo: `choice` = desplegable, `boolean` = chulito, `string` = caja de texto.
- El botón solo aparece si el workflow está en `main` y estoy dentro del workflow (no en "All workflows").
- Desde la terminal: `gh workflow run "01 - Triggers" -f environment=prod -f debug=true`

Es como llamar un método de Java: el workflow es el método, los inputs son los parámetros, y el botón es la llamada.

### Lo que aprendí

- Cada job arranca en una **máquina vacía** → siempre `actions/checkout` primero.
- Los jobs corren **en paralelo** por defecto y son **independientes** (no comparten máquina).
- `branches` en `pull_request` filtra por la rama **DESTINO** del PR (adónde va).
- `branches` y `branches-ignore` **no se pueden usar juntos**. Para excluir uso `!`: `["main", "!docs/**"]`.
- `git push` **no sube los tags**: hay que hacer `git push origin v0.1.0`.
- Cron en UTC: Colombia es UTC-5. Las 6 pm de Colombia = `"0 23 * * *"`.
- En un PR, `github.ref_name` sale como `1/merge`: GitHub prueba **cómo quedaría main con mi cambio**. Para las ramas: `github.head_ref` (origen) y `github.base_ref` (destino).
- Error 429 (Too Many Requests) = problema de red, no de mi código → "Re-run failed jobs".
- `cache: maven` en `setup-java` guarda las dependencias entre runs → pipelines más rápidos.
- Después de un merge en GitHub, siempre `git pull` en mi máquina.

---

## Nivel 2 – Contextos, expresiones y variables

**Lo que hice:** `02-contextos.yml`, donde exploré de dónde salen los datos y cómo pasarlos entre steps. Termina con una tabla en el Summary que muestra la versión del `pom.xml`.

### Contextos

Un contexto es un **objeto con información** que leo con `${{ }}`. Como `usuario.getNombre()` en Java.

| Contexto | Qué tiene | Ejemplo |
|---|---|---|
| `github` | evento, repo, rama, commit | `github.actor`, `github.sha` |
| `runner` | la máquina | `runner.os` |
| `job` | estado del job | `job.status` |
| `steps` | outputs de steps anteriores | `steps.pom.outputs.version` |
| `env` | variables que yo definí | `env.APP_NAME` |
| `vars` | variables de Settings del repo | `vars.AMBIENTE_DEFAULT` |
| `secrets` | secretos de Settings del repo | `secrets.MI_SECRETO` |
| `inputs` | inputs del workflow_dispatch | `inputs.environment` |

`${{ toJSON(github) }}` muestra el objeto completo. `${{ github.actor }}` es literalmente el campo `"actor"` de ese JSON.

### `${{ }}` vs `$VAR`: muestran lo mismo, pero en distinto momento

- **`${{ github.actor }}`** → lo reemplaza **GitHub ANTES** de mandar el comando a la máquina.
- **`$GITHUB_ACTOR`** → lo lee **bash DURANTE** la ejecución (es una variable de entorno).

Es como un formulario: `${{ }}` = me lo entregan ya lleno. `$VAR` = lo lleno yo en el momento.

Regla: `${{ }}` en `if:`, `with:` y partes del YAML. `$VAR` dentro de `run:`.

### Variables de entorno por niveles

```
workflow   (todos los jobs)
  └── job  (solo ese job)
        └── step  (solo ese step)  ← GANA
```

Se busca **de adentro hacia afuera** y gana el primero que encuentra. Como una variable local que tapa a otra del mismo nombre en Java.

Variables que GitHub ya trae en todas las máquinas: `GITHUB_REPOSITORY`, `GITHUB_SHA`, `GITHUB_ACTOR`, `RUNNER_OS`, `GITHUB_WORKSPACE`...

### Funciones útiles

| Función | Para qué | En Java |
|---|---|---|
| `==`, `!=`, `&&`, `\|\|` | comparar | igual |
| `contains(a, b)` | ¿a contiene b? | `.contains()` |
| `startsWith` / `endsWith` | ¿empieza o termina con? | igual |
| `format('{0} {1}', a, b)` | armar texto | `String.format()` |
| `hashFiles('pom.xml')` | huella del archivo (cambia si el archivo cambia) | — |

### Pasar datos entre steps

**El problema:** cada step es una **terminal nueva**. Si hago `COLOR=azul` en un step, el siguiente no la ve.

**Las dos soluciones:**

```yaml
- id: paso1
  run: |
    echo "color=azul" >> $GITHUB_OUTPUT   # OUTPUT
    echo "FRUTA=mango" >> $GITHUB_ENV     # ENV
- run: |
    echo "${{ steps.paso1.outputs.color }}"   # se lo pido al step paso1
    echo "$FRUTA"                              # variable normal
```

| | `$GITHUB_OUTPUT` | `$GITHUB_ENV` |
|---|---|---|
| Es como | el `return` de un método | una variable global |
| Se lee | `${{ steps.id.outputs.x }}` | `$X` |
| Necesita `id` | sí | no |
| Pasa a otro **job** | sí | no |

**¿Cuál uso?**
1. ¿Lo necesita **otro job**? → OUTPUT (obligatorio).
2. ¿Lo busca **un programa por su cuenta** (Maven con `MAVEN_OPTS`, Java con `JAVA_HOME`)? → ENV.
3. ¿Ninguna? → OUTPUT, porque es más claro saber de dónde vino.

⚠️ Escribir en `$GITHUB_OUTPUT` o `$GITHUB_ENV` **no crea la variable en el mismo step**. Solo existe desde el **siguiente**. Si la necesito en el mismo step, uso una variable de bash normal:

```bash
NUM=$((RANDOM % 100))          # variable de bash
echo "numero=$NUM" >> $GITHUB_OUTPUT
echo "doble=$((NUM * 2))" >> $GITHUB_OUTPUT
```

El `id` del step sirve para **nombrarlo** y poder leer sus outputs después.

### Summary

Todo lo que escriba en `$GITHUB_STEP_SUMMARY` (en markdown) aparece en la página principal del run. Sirve para hacer tablas y resúmenes.

### `vars` vs `secrets`

Pregunta para decidir: **¿pasaría algo malo si alguien ve este valor?**

| | `vars` | `secrets` |
|---|---|---|
| Para qué | configuración **no secreta**: ambiente, nombre de la app, URL, región | contraseñas, tokens, API keys |
| En los logs | se ve | sale `***` |
| En Settings | lo puedo volver a leer | solo sobrescribir |
| Ventaja | lo cambio sin tocar el código | nunca queda escrito en el repo |

Se crean en **Settings → Secrets and variables → Actions**. Nunca poner contraseñas en el YAML.

Buena práctica: pasar el secreto por `env:` y usarlo como `$VAR` en el `run`.

### Anotaciones

| Comando | Qué hace |
|---|---|
| `echo "::error::mensaje"` | anotación roja |
| `echo "::warning::mensaje"` | anotación amarilla |
| `echo "::notice::mensaje"` | anotación azul |
| `exit 1` | **esto** hace fallar el step |

Validar al inicio que exista un secreto (*fail fast*):

```bash
if [ -z "$MI_SECRETO" ]; then
  echo "::error::Falta el secreto"
  exit 1
fi
```

---

## Nivel 3 – Múltiples jobs, dependencias y condiciones

**Lo que hice:** `03-pipeline.yml`, un pipeline como los de empresa: lint + test + version → build → deploy → notificar. Tiene un input `fallar` para romper cualquier job a propósito desde el botón, y un input `desplegar` para que el deploy solo pase cuando alguien lo autoriza.

```
lint ────┐
test ────┼──▶ build ──▶ deploy ──▶ notificar (siempre)
version ─┘
```

### `needs`: que un job espere a otros

- `needs: [lint, test]` = este job **espera** a que lint y test terminen **bien**.
- Sin `needs`, todos los jobs arrancan al mismo tiempo (en paralelo).
- Si un job falla, los que dependen de él salen **skipped** (⊘), y se propaga en cadena: si lint falla, se salta build, y como build no corrió, también se salta deploy.
- Los jobs que no dependen del que falló siguen corriendo normal (si lint falla, test y version corren igual).
- El pipeline dura lo que dura el camino más lento, no la suma → paralelizar todo lo posible.
- El **orden de los jobs en el archivo no importa**: lo decide `needs`.

Es como una cocina: no se sirve el plato (deploy) sin cocinarlo (build), ni se cocina sin tener los ingredientes listos (lint y test).

### `if` en un job completo

- Un job entero puede tener `if`, igual que un step.
- `if: github.ref_name == 'main'` → solo despliega desde main.
- ⚠️ Si el job tiene `needs`, GitHub le agrega solo un `success() &&` escondido. O sea: "corre si todo lo anterior salió bien **y** se cumple mi condición".

### Deploy con permiso (puerta manual)

```yaml
deploy:
  needs: build
  if: github.ref_name == 'main' && inputs.desplegar
```

- Los inputs se declaran **una sola vez** en `on.workflow_dispatch.inputs`, y **cualquier job** los lee con `inputs.nombre`. Como los parámetros de un método.
- En un **push** no hay formulario → `inputs.desplegar` llega vacío → vacío cuenta como falso → **el deploy no corre solo**.
- Así se protege producción: el CI (tests, build) corre en cada push, pero el deploy necesita que **una persona** lo autorice.

| Caso | ¿Corre deploy? |
|---|---|
| Push normal a main | ⊘ no |
| Botón sin chulito | ⊘ no |
| Botón con chulito | ✅ sí |

### Funciones de estado y resultados

| Función | Corre cuando... |
|---|---|
| `success()` | todo lo anterior salió bien (es la que se pone por defecto) |
| `failure()` | algo anterior falló |
| `always()` | siempre, pase lo que pase |
| `cancelled()` | se canceló el run |

- `needs.<job>.result` → el resultado de UN job: `success`, `failure`, `cancelled` o `skipped`.
- `needs.*.result` → la lista con los resultados de TODOS (el `*` = todos).
- `contains(needs.*.result, 'failure')` → ¿alguno falló?
- Un `if` que empieza con `!` va **entre comillas** en YAML.

### `&&` vs `||` (el portero de la discoteca)

- **`&&` (Y):** se tienen que cumplir **todas**. Para entrar necesitas cédula **y** ser mayor de edad: si falta una, no entras.
- **`||` (O):** basta con **una**.
- Para decir **"algo salió mal"** basta una cosa mala → `||`
- Para decir **"todo salió bien"** tienen que estar bien todas → `&&`
- Lo contrario de `A || B` es `!A && !B` (ley de De Morgan): lo contrario de "llueve **o** hace frío" es "no llueve **y** no hace frío".

### `notificar` = un semáforo

Al final, `notificar` mira cómo les fue a todos y prende **una sola luz**. Lleva `if: always()` para correr aunque algo falle (justo cuando más se necesita avisar).

| Luz | Significa | Condición |
|---|---|---|
| 🔴 | algo salió mal | `contains(needs.*.result, 'failure') \|\| contains(needs.*.result, 'cancelled')` |
| 🟡 | todo bien, pero no se desplegó | no failure `&&` no cancelled `&&` `needs.deploy.result == 'skipped'` |
| 🟢 | todo bien y desplegado | no failure `&&` no cancelled `&&` `needs.deploy.result == 'success'` |

- `needs.*.result` sirve para preguntar "¿**alguno** falló?". `needs.deploy.result` sirve para preguntar "¿**se desplegó**?". Si uso el `*` para todo, los avisos se confunden, porque cuando algo falla, varios jobs quedan `skipped`, no solo deploy.
- Con `fallar = lint`, deploy también queda `skipped`, pero la luz amarilla **no** se prende: su primer requisito ("no hubo fallos") ya no se cumple, y con `&&` basta con que falle uno.
- Los mensajes del pipeline tienen que decir **exactamente** lo que pasó. Un "✅ desplegado" falso es peor que no avisar.
- `skipped` no es un error, pero tampoco es "hecho".
- Probar **todos los casos**, no solo el feliz.

### `continue-on-error`

- En un **step**: el step falla (se ve el error), pero el **job queda en verde** y los jobs que dependen de él corren. Sirve para chequeos no críticos que quiero ver pero que no deben frenar el pipeline.
- En un **job**: en mi prueba, el job quedó rojo y los dependientes se saltaron igual. Se usa más con matrix (nivel 4).

### `timeout-minutes`

- Si un job se pasa del tiempo, GitHub lo **mata**. Queda como **`cancelled`** (ícono de círculo con `!`), **no** como `failure`, y el mensaje es "The operation was canceled".
- Por eso los avisos tienen que revisar `failure` **y** `cancelled`. Si solo reviso `failure`, un job colgado se escapa y el pipeline dice "todo bien".
- Buena práctica: siempre poner un timeout razonable (ej. 5 min), para que un job colgado no gaste minutos por horas.

### Pasar datos entre jobs (3 pasos)

Recordatorio de OUTPUT vs ENV: si el dato lo necesita **otro job**, solo sirve OUTPUT. `$GITHUB_ENV` muere con el job, porque cada job es **otra máquina**. OUTPUT sí pasa porque lo guarda **GitHub**.

1. **Step:** `echo "version=1.1.0" >> $GITHUB_OUTPUT` (con `id: pom`)
2. **Job:** `outputs: version: ${{ steps.pom.outputs.version }}` → la "portería" del edificio
3. **Otro job:** `needs: [version]` + `${{ needs.version.outputs.version }}`

Es como mandar un paquete: lo empaco (step), lo dejo en la portería (outputs del job) y el otro edificio lo recoge ahí (needs). Si olvido el paso 2 o el `needs`, sale **vacío sin error**.

### Lo que aprendí además

- **GitHub corre lo que está en GitHub, no lo que tengo en IntelliJ.** Si un cambio "no hace nada": `git status` → commit → push.
- **"Re-run jobs" usa el YAML de ESE run** (versión vieja). Para probar cambios: un push nuevo o el botón **Run workflow**.
- Para saber con qué versión corrió un run: comparar el commit de arriba del run con `git log --oneline -1`.
- Las actions tienen versiones (`@v4`, `@v5`) como las librerías. Si salen warnings de *deprecated* (Node.js 20), actualizar a la versión nueva.
- En IntelliJ, `Cmd + Shift + R` reemplaza texto en todos los archivos.
- El cache de Maven depende del hash del `pom.xml`: si cambio el pom (ej. la versión), el cache viejo no sirve y se vuelve a descargar todo → más chance de 429.
- `$GITHUB_ENV` vive en la máquina del job. Otro job = otra máquina limpia → no la tiene. Por eso entre jobs se usa OUTPUT, que lo guarda GitHub.
- Los commits se ven en la pestaña **Code**; la pestaña **Actions** solo muestra runs. Un commit que no cumple ningún filtro de `paths` no dispara nada (y está bien).
- **Reto D:** si quito el `outputs:` del job version, todo sale verde y Maven igual construye `gha-lab-1.1.0.jar` (lee el pom solo), pero mi `$VERSION` llega vacío. Error silencioso: con todo en verde se podría publicar algo sin versión.

---

## Nivel 4 – Matrix

**Lo que hice:** `04-matrix.yml`, que corre los tests en varias versiones de Java y varios sistemas operativos al mismo tiempo, con un solo job.

### Qué es una matrix

Le doy listas de valores y GitHub crea **una copia del job por cada combinación**, todas en paralelo. Es como un `for` anidado en Java:

```java
for (String os : List.of("ubuntu", "windows")) {
    for (String java : List.of("21", "25")) {
        correrTests(os, java);   // GitHub crea un job por cada vuelta
    }
}
```

```yaml
jobs:
  test:
    name: Java ${{ matrix.java }} en ${{ matrix.os }}   # nombre claro para cada copia
    runs-on: ${{ matrix.os }}                            # la máquina también sale de la matrix
    timeout-minutes: 10
    strategy:
      fail-fast: false
      matrix:
        os: [ubuntu-latest, windows-latest]
        java: ["21", "25"]
    steps:
      - uses: actions/setup-java@v5
        with:
          java-version: ${{ matrix.java }}
```

- `strategy.matrix` = las listas. Los nombres (`os`, `java`) los invento yo.
- `${{ matrix.java }}` = el valor que le tocó a esa copia.
- 2 sistemas × 2 versiones = **4 jobs**.
- Las versiones van **entre comillas** (`"21"`), porque YAML a veces convierte `3.10` en el número `3.1`.
- Sirve para avisarme **antes** de que se rompa para un usuario. Ej: Java 17 falla porque mi `pom` compila para Java 21 (`release version 21 not supported`).

### Sistemas operativos

- **Windows** usa **PowerShell** por defecto, no bash. Comandos de bash como `ls -la` fallan ahí (`ls` existe, pero no entiende el `-la`).
- Arreglo: `shell: bash` en el step (Windows trae bash con Git). Para todo el job: `defaults.run.shell: bash`.
- **Mac** tiene pocas máquinas: se queda mucho rato en cola, y a veces GitHub cancela el job sin que arranque. En repos privados cuesta 10 veces más. **Usarlo solo donde haga falta.** En este lab lo quité.
- En repos públicos todo es gratis; en privados Windows cuesta el doble.

### `fail-fast`

| `fail-fast` | Qué hace | Cuándo usarlo |
|---|---|---|
| `true` (por defecto) | al primer fallo, cancela los que siguen corriendo o en cola | ahorrar minutos |
| `false` | todos terminan; el run igual queda rojo si alguno falló | ver exactamente qué combinaciones fallan |

- Va dentro de `strategy`, al nivel de `matrix`.
- Un job ⊘ cancelado puede ser por `fail-fast` **o** por falta de máquina → abrir el job y leer por qué.

### `exclude` e `include`

- **`exclude`** quita combinaciones completas (ej. Windows **y** Java 17). Las demás de Windows y de Java 17 siguen.
- **`include`** hace dos cosas:
  - si la combinación **ya existe** → le **agrega** variables (ej. `principal: true`)
  - si **no existe** → **crea un job nuevo**
- **Calcular cuántos jobs:** multiplicar listas → restar `exclude` → sumar los `include` que NO coinciden con una combinación existente.

### La combinación "principal"

Todas las copias hacen los tests, pero hay cosas que solo deben pasar **una vez**: publicar el jar, subir reportes, construir la imagen Docker, desplegar, notificar. Marco una copia con `include` y uso `if` en esos steps:

```yaml
        include:
          - os: ubuntu-latest
            java: "25"
            principal: true
    steps:
      - run: mvn -B test              # sin if → todas las copias
      - name: Publicar
        if: matrix.principal          # solo la principal
        run: echo "Publicando..."
```

- La marca sola no hace nada: lo que la activa es el `if: matrix.principal`.
- Se escoge como principal la combinación **más parecida a producción** (casi siempre Linux + la versión de Java del servidor).
- Analogía: 5 cocineros prueban la receta en 5 cocinas, pero solo uno sirve el plato.

### `max-parallel`

- `max-parallel: 2` → corren de 2 en 2. Sirve para no saturar un servidor externo (ej. evitar 429 de Maven Central).

### `timeout-minutes` y la cola

- `timeout-minutes` **no cuenta el tiempo en cola**, solo desde que el job arranca en una máquina.

### Retos

- **A:** `os: [ubuntu, windows]`, `java: ["21","25"]`, `exclude` windows+21, `include` ubuntu+17 → 4 − 1 + 1 = **4 jobs** (el include creó uno nuevo porque el 17 no estaba en la lista).
- **B:** `ls -la` falla en Windows → `shell: bash` lo arregla.
- **C:** un job `resumen` con `needs: test` espera a que terminen **todas** las copias de la matrix. Si una sola falla, `resumen` se salta, y `needs.test.result` dice **`failure`**: para los demás jobs, **toda la matrix cuenta como un solo job**. Con `if: always()` corre igual (como `notificar`). Todo job necesita `runs-on`, o el workflow queda inválido.
- **D: combinación experimental.** Marco Java 17 con `include` (`experimental: true`) y en el job pongo `continue-on-error: ${{ matrix.experimental == true }}`. Java 17 sigue fallando (el error se ve), pero el run queda verde y `needs.test.result` pasa de `failure` a **`success`**. Es la "pregunta de bonus": se prueba, pero no bloquea al equipo. Sirve para probar versiones nuevas o viejas sin frenar el merge ni el deploy.
  - La marca va en `include` (solo a Java 17). La regla va en el job (todas las copias la evalúan con su propio valor).
  - `== true` para que siempre dé un booleano: en las demás copias `matrix.experimental` llega vacío.
  - `if: always()` = "corro aunque otros fallen". `continue-on-error` = "si yo fallo, no cuenta". No son lo mismo.

### Repaso rápido (preguntas de control)

- Cada copia sabe su valor por el **contexto `matrix`** (`${{ matrix.java }}`, `${{ matrix.os }}`). GitHub arma todas las combinaciones y le entrega una a cada copia; el orden de la lista solo cambia cómo aparecen.
- `fail-fast` **cancela** (no skipea) las copias que siguen corriendo. *Skipped* es para los jobs que dependen de otro que falló.
- *Shell* es la palabra general para terminal: bash (Linux) y PowerShell (Windows) son las dos shells.

---

## 🚨 Errores que me pasaron (y cómo reconocerlos)

| Error | Causa | Lección |
|---|---|---|
| `zsh: command not found: mvn` | Maven no instalado | `brew install maven` |
| `there is no POM in this directory` | el `pom.xml` no estaba en la raíz | revisar con `ls -la` |
| `Unable to resolve action action/checkout` | faltaba la **s**: `actions/checkout` | "repository not found" en `uses` = error de tipeo |
| `Env=` vacío | input `enviroments` vs `inputs.environment` | un input mal escrito **no da error, da vacío** |
| El workflow no corría con push | `,github` en vez de `.github` en `paths` | una ruta mal escrita **no da error, no corre** |
| `429 Too Many Requests` | Maven Central bloqueó la IP compartida | es de red, no de código → re-run |
| `unexpected EOF while looking for matching "` | comilla sin cerrar | revisar que cada `echo` tenga sus 2 comillas rectas `"` |
| `syntax error near unexpected token (` | comilla sin cerrar **en la línea anterior** | bash marca el error en la línea siguiente |
| `hashFiles` vacío | el job no hizo `checkout` | sin checkout no hay archivos en la máquina |
| `doble` = 0 | usé `$numero` sin haberla creado en bash | `$GITHUB_OUTPUT` no crea variables de bash |
| `mvn help:evaluate` falla sin explicación (5 min) | `-q` escondía el error; Maven no pudo bajar el plugin (red) | quitar `-q` para depurar; re-run o leer la versión con `grep` |
| Warnings "Node.js 20 is deprecated" | actions viejas (`@v4`) | actualizar a `@v5` |
| El 03 no corría con push | faltaba el punto en `.github` (otra vez) | copiar rutas con el truco de IntelliJ, no escribirlas a mano |
| Un cambio "no hacía nada" | no había hecho push, o usé Re-run (YAML viejo) | `git status` → commit → push → run nuevo |
| `notificar` decía "todo bien" con un job colgado | el timeout da `cancelled`, no `failure` | revisar los dos en las condiciones |
| Corrían dos avisos a la vez | usé `\|\|` donde iba `&&`, o puse la misma condición en dos avisos | los avisos tienen que excluirse entre sí |
| `::errror::` no creaba anotación | tres r | otra vez la regla de oro |
| `Construyendo version ...` vacío | quité el `outputs:` del job version (la portería) | sin outputs a nivel de job, el dato no sale → vacío sin error |
| Job de macOS cancelado sin logs | GitHub no consiguió máquina Mac a tiempo | no es mi código → re-run. Un job cancelado pone el run en rojo |
| El timeout no mataba el job de Mac | estaba en cola, no corriendo | `timeout-minutes` no cuenta la cola |
| `ls -la` falla en Windows | Windows usa PowerShell | `shell: bash` |
| `terminal: bash` daba workflow inválido | la palabra clave es `shell` | una palabra clave mal escrita SÍ da error; un valor mal escrito da vacío |

**Regla de oro:** en GitHub Actions, casi todos los errores de tipeo **no dan error**: simplemente no corre o sale vacío. Cuando algo "no hace nada", revisar que nombres y rutas estén escritos **exactamente** igual.

Truco para rutas en IntelliJ: clic derecho en el archivo → **Copy Path/Reference → Path From Content Root**.

---

## 🛠️ Comandos que uso seguido

```bash
# Git
git status
git add .
git commit -m "tipo: mensaje"
git push
git pull
git checkout -b nombre-rama
git branch -a
git branch -d rama                   # borrar rama local (ya fusionada)
git push origin --delete rama        # borrar rama en GitHub
git tag v0.1.0 && git push origin v0.1.0
git diff                             # ver qué líneas cambié (rojo = antes, verde = ahora; salir con q)
git log --oneline -1                 # ver el último commit

# Maven
mvn test
mvn package

# GitHub CLI
gh auth login
gh workflow run "Nombre" -f input=valor
gh run watch
gh run view --web
gh run rerun --failed
```

**Tipos de commit:** `feat:` funcionalidad · `fix:` corrección · `ci:` workflows · `chore:` configuración · `docs:` documentación · `test:` tests

**`git status` vs `git diff`:** `git status` muestra el **nombre del archivo** que cambió (por eso siempre sale `.github/workflows/03-pipeline.yml`, aunque no haya tocado el `paths`). `git diff` muestra **las líneas exactas** que cambié.
