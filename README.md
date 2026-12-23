# gha-lab 🧪

Laboratorio personal para dominar **GitHub Actions**, nivel por nivel.
Proyecto base: Java 21 + Maven + JUnit 5.

## Progreso

- [x] Nivel 0 – Setup del proyecto
- [x] Nivel 1 – Anatomía y triggers
- [x] Nivel 2 – Contextos, expresiones y variables
- [ ] Nivel 3 – Múltiples jobs, dependencias y condiciones
- [ ] Nivel 4 – Matrix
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
      - uses: actions/checkout@v4   # una action ya hecha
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