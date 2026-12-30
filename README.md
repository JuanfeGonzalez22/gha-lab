# gha-lab 🧪

Laboratorio personal para dominar **GitHub Actions**, nivel por nivel.
Proyecto base: Java 21 + Maven + JUnit 5.

## Progreso

- [x] Nivel 0 – Setup del proyecto
- [x] Nivel 1 – Anatomía y triggers
- [x] Nivel 2 – Contextos, expresiones y variables
- [x] Nivel 3 – Múltiples jobs, dependencias y condiciones
- [x] Nivel 4 – Matrix
- [x] Nivel 5 – Cache y artifacts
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

## Nivel 5 – Cache y artifacts

**Lo que hice:** `05-cache-artifacts.yml`: construir el jar con y sin cache, subirlo como artifact, descargarlo desde la página del run y pasarlo a otro job.

### Cache vs artifact (la cocina)

| | **Cache** 🥫 | **Artifact** 🍽️ |
|---|---|---|
| Es como | la **despensa**: ingredientes que reuso | el **plato terminado** que entrego |
| Qué guarda | lo que **descargo** y se repite (dependencias de Maven) | lo que **fabrica** mi pipeline (el `.jar`, reportes) |
| Para qué | **ir más rápido** | **entregar** el resultado o **pasarlo** a otro job |
| Dura | entre **runs distintos** | en el **mismo run** + descargable unos días |
| ¿Lo descargo yo? | no, es interno | sí, con un botón |

Regla: ¿lo **bajo** de internet y se repite? → cache. ¿Lo **fabricó** mi pipeline y alguien lo necesita? → artifact.

### Cache a mano

```yaml
      - name: Cache de Maven
        id: cache-maven
        uses: actions/cache@v4
        with:
          path: ~/.m2/repository
          key: ${{ runner.os }}-maven-${{ hashFiles('**/pom.xml') }}
          restore-keys: |
            ${{ runner.os }}-maven-
```

- `path` = qué carpeta guardar (Maven guarda todo en `~/.m2/repository`).
- `key` = la **etiqueta del frasco**. Con `runner.os` (un cache de Linux no sirve en Windows) + la huella del `pom.xml` (si cambio el pom, cambia la etiqueta).
- `restore-keys` = **plan B**: si no hay etiqueta exacta, usa una que empiece igual. Así no baja todo de cero.
- `steps.cache-maven.outputs.cache-hit` = `true` si encontró la etiqueta exacta.
- El cache se **guarda al final** del job, en el step automático "Post Cache de Maven".
- Run 1: baja todo y guarda. Run 2: restaura y casi no descarga → más rápido y menos 429.
- Los caches se ven en **Actions → Caches** (menú izquierdo, *Management*).
- **¿Atajo o a mano?** En proyectos Java normales, `cache: maven` en `setup-java` (es lo más común y por dentro hace lo mismo). A mano cuando la herramienta no tiene atajo (Terraform, Docker...), para guardar otras carpetas o con etiquetas personalizadas (monorepos).

### Artifacts

```yaml
      - name: Subir el jar
        uses: actions/upload-artifact@v4
        with:
          name: gha-lab-jar
          path: target/*.jar
          retention-days: 5
```

- Cuando un job termina, **la máquina se borra** con todo lo que había. Si no subo el jar, se pierde.
- `retention-days` = cuántos días lo guarda GitHub (por defecto 90, y ocupan espacio).
- Aparece abajo en la página del run, en **Artifacts**, y se descarga como `.zip`.

### ¿Para qué sirve el `.jar`?

- Es mi app **empacada y compilada** (un `.zip` con los `.class`). Código = receta, `mvn package` = cocinar, `.jar` = plato empacado.
- En un proyecto Spring Boot, el jar es la app completa: `java -jar app.jar` y arranca, sin código fuente ni Maven.
- Flujo real: tests → build → **un solo jar** → artifact → el deploy lo descarga y lo lleva a un servidor o lo mete en una imagen Docker → **el mismo jar** va a pruebas y a producción. Nadie compila en su máquina para producción.
- Descargarlo desde el run sirve para QA, revisar un build o entregárselo a alguien.
- El de este lab no corre solo porque `Calculator` no tiene `main`: es como una librería.

### En la vida real: varios workflows y registros

| Workflow | Cuándo | Qué hace |
|---|---|---|
| `ci.yml` | cada PR | lint, tests, build. No publica nada |
| `release.yml` | tag `v1.2.0` | build **una vez** → imagen Docker → la **publica** con su versión |
| `deploy.yml` | manual o al terminar el release | toma la versión publicada y la despliega a staging o producción |

- Los **artifacts de Actions** viven en UN run y se borran en unos días: sirven para pasar archivos entre jobs del mismo run y para revisar. **No** son el lugar de las versiones oficiales.
- Las versiones se **publican en un registro**: imágenes Docker (GHCR, Docker Hub, AWS ECR) → lo más común hoy; jar como librería (GitHub Packages, Nexus); GitHub Releases; o S3.
- Artifact = la **mesa de la cocina** (se limpia al final del turno). Registro = la **bodega con inventario** (permanente, con etiqueta de versión).
- **Build once, deploy many:** se construye una sola vez y la **misma** versión pasa por staging y producción. Lo que probé es exactamente lo que llega a producción.
- Pasar artifacts entre workflows se puede (`workflow_run` + `download-artifact` con el id del run), pero es para casos puntuales.

### Estructura de un proyecto real

```
mi-proyecto/
├── .github/
│   ├── workflows/
│   │   ├── ci.yml        ← cada PR: lint, tests, build (artifacts: reportes para revisar)
│   │   ├── release.yml   ← tag v*: build → imagen Docker → publica en el registro
│   │   ├── deploy.yml    ← manual: escoge versión y ambiente, baja del registro y despliega
│   │   └── nightly.yml   ← schedule: tests pesados, escaneos de seguridad
│   └── actions/          ← pasos repetidos empaquetados (avanzado)
├── src/
├── Dockerfile
└── pom.xml
```

- Cada workflow es un **departamento**: CI = control de calidad, release = fábrica, deploy = despacho.
- **No es común pasar artifacts entre workflows.** Cada workflow usa artifacts para **sus propios jobs** (reportes, pasar el jar al siguiente job). Entre workflows todo pasa por **la bodega** (el registro), con etiqueta de versión.
- Mi `gha-lab` tiene un workflow por nivel porque es un laboratorio. Un proyecto real tiene 3 o 4 con roles claros.
- **Idea para el portafolio:** armar `ci.yml` + `release.yml` (con Docker) + `deploy.yml` en un proyecto de Spring Boot.

### Pasar el jar a otro job

```yaml
  revisar-jar:
    runs-on: ubuntu-latest
    needs: build                       # espera a que build suba el jar
    steps:
      - uses: actions/download-artifact@v4
        with:
          name: gha-lab-jar            # el MISMO nombre con el que se subió
      - run: unzip -l gha-lab-*.jar    # un jar por dentro es un zip
```

- Texto entre jobs → outputs. **Archivo** entre jobs → artifacts (`upload` → `download` + `needs`).
- El job que descarga no necesita `checkout`: arranca vacío y solo recibe el jar.
- Dentro del jar solo van los `.class` (código compilado) y el `META-INF/MANIFEST.MF`. No va el `.java` ni los tests.
- Un artifact con nombre equivocado **sí da error** (a diferencia de un input o variable mal escrita, que da vacío).

### Jar ejecutable (`java -jar`)

1. Una clase `Main` con `public static void main(String[] args)`: el punto de entrada.
2. En el `pom.xml`, configurar `maven-jar-plugin` con `<mainClass>com.juanfe.ghalab.Main</mainClass>`. Eso escribe en el `MANIFEST.MF` qué clase arrancar (la "portada del libro").
3. Probar en local: `mvn package` y `java -jar target/gha-lab-*.jar` → `Corriendo en: Mac OS X`.
4. En el pipeline, el job que descarga el jar instala Java (`setup-java`) y corre `java -jar` → `Corriendo en: Linux`.

- Para **ejecutar** no hace falta el código ni Maven: solo el jar y Java. Igual que un servidor de producción.
- Errores típicos: `no main manifest attribute` (falta o está mal el `<mainClass>`), `ClassNotFoundException` (el nombre no coincide).

**Regla de versiones:** el Java que ejecuta tiene que ser **igual o más nuevo** que el Java para el que se compiló. Un jar de Java 21 en Java 17 da `UnsupportedClassVersionError` ("compiled by a more recent version", class file 65 vs 61). En el nivel 4 Java 17 falló al **compilar**; aquí falla al **ejecutar**. Por eso hoy se despliega con Docker: la imagen trae el jar **y** el Java exacto que necesita.

### Retos

- **A: artifact con la versión en el nombre.** El step `pom` lee la versión; el upload usa `name: gha-lab-${{ steps.pom.outputs.version }}`; el job `build` la saca con `outputs:`; y `revisar-jar` descarga con `name: gha-lab-${{ needs.build.outputs.version }}`.
  - Hay **dos `name`** en un step con `uses`: el de arriba es el **título del step** (solo una etiqueta); el de adentro del `with:` es el **nombre real del artifact**.
  - **La nevera y el buzón:** `$GITHUB_OUTPUT` = nota en la nevera (solo la ven los steps del mismo job, con `steps.<id>.outputs.x`). `outputs:` del job = copiarla al buzón de afuera. `needs.<job>.outputs.x` = el otro job lee ese buzón (`needs` le da permiso).
  - ¿Mismo job? → `steps.`. ¿Otro job? → `needs.`.
  - `restore-keys` va en plural. Con `restore-key` la action lo ignora y sale un warning "Unexpected input".
- **B: reportes de tests aunque fallen.** Maven deja los resultados en `target/surefire-reports/` (un `.txt` y un `.xml` por clase de test).

  ```yaml
      - name: Subir reportes de tests
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: reportes-tests
          path: target/surefire-reports/
  ```

  - Sin `if: always()`, cuando el test falla el step del reporte sale gris y no se sube nada, justo cuando más se necesita.
  - Con el test roto: el reporte se sube, pero el jar **no** y `revisar-jar` se salta. Es lo correcto: nadie debe poder desplegar código que no pasó los tests.
  - `continue-on-error` no servía: el que falla es "Construir el jar", no el reporte. Y ponérselo a "Construir el jar" dejaría pasar un jar con tests rotos.
  - El reporte dice qué test falló y qué esperaba (`expected: <999> but was: <5>`) sin buscar en los logs.
  - **`if: always()` sirve en los dos niveles:** en un **step** = corre aunque fallen los steps anteriores del job (reportes, logs, limpiar). En un **job** = corre aunque fallen los jobs de su `needs` (notificar, resumen).

  | Condición | Corre cuando... | Ejemplo |
  |---|---|---|
  | (nada) = `success()` | todo lo anterior salió bien | subir el jar |
  | `always()` | siempre (incluso si cancelan) | reportes, limpiar, notificar |
  | `failure()` | solo si algo anterior falló | logs extra para depurar, avisar que se rompió |
  | `${{ !cancelled() }}` | siempre, menos si alguien canceló | notificar sin molestar cuando cancelo a propósito |
- **C: cambiar el pom (versión 1.1.0 → 1.2.0).**
  - `cache-hit` = **`false`**: cambió el pom → cambió `hashFiles` → cambió la etiqueta exacta y no existía.
  - **Sí usó `restore-keys`**: encontró una etiqueta que empezaba con `Linux-maven-` (la de 1.1.0) y restauró ese cache viejo. Maven bajó muy poco, porque las librerías eran las mismas.
  - Al final, "Post Cache" guardó un cache **nuevo** con la etiqueta de 1.2.0. El próximo run ya da `true`.
  - Sin `restore-keys`, cada cambio en el pom haría bajar todo de cero (y más 429).
  - En **Actions → Caches** aparecían **9**: ahí están los de **todo el repo** (los `setup-java-...` del atajo `cache: maven` de otros workflows, uno por cada sistema operativo de la matrix, y los míos `Linux-maven-...`). GitHub borra solo los que no se usan en unos días y tiene un límite por repo.
  - **`key` vs `restore-keys` (la despensa):** `key` = "dame exactamente este frasco"; `restore-keys` = "si no está, dame el más parecido" (la misma etiqueta cortada, sin la huella). Al final, si no usé el exacto, se guarda uno nuevo con la etiqueta exacta. Los frascos no se modifican: por eso cada cambio necesita etiqueta nueva.
  - La etiqueta **no es la versión**: es la huella de **todo** el `pom.xml`. Cambia con cualquier cambio (versión, dependencia, plugin, un espacio). La versión la decido yo; la huella la calcula GitHub.
- **D: artifacts en una matrix.** Sin condición, las dos copias subieron un artifact `gha-lab-1.2.0` cada una: GitHub aceptó **dos con el mismo nombre** y digests distintos (uno compilado con Java 21 y otro con Java 25). Todo verde, pero no se sabe cuál descarga `revisar-jar`. Error silencioso.
  - **Forma 1:** nombre distinto por copia (`gha-lab-1.2.0-java${{ matrix.java }}`). Sirve para guardar los dos, pero hay que decidir cuál usar.
  - **Forma 2 (la buena para publicar):** solo la principal sube.

  | Step | `if` | ¿Si fallan los tests? | Copias |
  |---|---|---|---|
  | Subir reportes | `always() && matrix.principal` | sí se sube | 1 |
  | Subir el jar | `matrix.principal` | no se sube (lleva `success() &&` escondido) | 1 |

  - Antes de tocar un workflow, recorrerlo de arriba a abajo y listar qué hace cada step.

### Repaso rápido (preguntas de control)

- El cache se **restaura al principio** y se **guarda al final** (step "Post Cache"), cuando Maven ya bajó todo.
- El jar se pierde porque cada job corre en una **máquina temporal que se borra** al terminar. El artifact lo saca y lo guarda en GitHub.
- **Outputs** = pasar **textos pequeños** entre jobs (la versión). **Artifacts** = pasar **archivos** (el jar). En el reto A usé los dos.
- Solo la principal sube el jar para tener **un solo jar oficial**: si suben todas, quedan jars distintos con el mismo nombre.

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
