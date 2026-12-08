# Catálogo Oficial de Carreras - UASD

Proyecto trabajo final — Lab. Prog. 4

Sistema de consulta interactivo del catálogo de carreras de la Universidad Autónoma de Santo Domingo (UASD).

---

## Descripción

Aplicación de escritorio desarrollada en **Java** con interfaz gráfica **Swing** que permite consultar de forma rápida todas las carreras de la UASD, filtrándolas por facultad o mediante búsqueda de texto.

El catálogo incluido en `db/init.sql` contiene **9 facultades, 50 escuelas y 122 carreras**.

---

## Funcionalidades

- **Tabla completa del catálogo** con ID, facultad, escuela, código de plan y nombre de la carrera.
- **Filtro por facultad** mediante una lista desplegable.
- **Búsqueda de texto** que revisa a la vez la facultad, la escuela, el código de plan y el nombre de la carrera. Ignora mayúsculas y tildes (buscar `ingenieria` encuentra `Ingeniería`).
- **Filtros combinables**: puedes elegir una facultad y, además, escribir un texto.
- **Búsqueda en tiempo real**: se aplica automáticamente unos instantes después de dejar de escribir; también puedes pulsar `Enter` o el botón **Buscar**.
- **Ordenamiento por columna**: haz clic en el encabezado de cualquier columna.
- **Botón "Todas las Carreras"**: quita todos los filtros.
- **Barra de estado** que indica cuántas carreras se muestran del total.

---

## Tecnologías utilizadas

| Tecnología | Versión          | Uso                                   |
| ---------- | ---------------- | ------------------------------------- |
| Java       | 17 o superior    | Lenguaje principal                    |
| Swing      | —                | Interfaz gráfica de escritorio        |
| MySQL      | 8.0              | Base de datos                         |
| Maven      | 3.8+             | Gestión de dependencias y compilación |
| JDBC       | MySQL Connector/J 9.1.0 | Conexión entre Java y MySQL    |

> El proyecto se compila con `maven.compiler.release=17`, por lo que funciona con Java 17, 21, 25 o cualquier versión posterior.

---

## Requisitos previos

Antes de instalar el proyecto, asegúrate de tener lo siguiente instalado y funcionando en tu computadora:

### 1. Java 17 o superior

- Descarga: https://adoptium.net (versión **Temurin 17 LTS** o más reciente)
- Durante la instalación, activa la opción que agrega Java al `PATH` y configura `JAVA_HOME`.
- Después de instalar, verifica en la terminal:

```
java -version
```

Debe mostrar una versión `17` o superior, por ejemplo: `openjdk version "17.0.x"`.

### 2. Apache Maven 3.8+

- Descarga: https://maven.apache.org/download.cgi (archivo **Binary zip archive**)
- Guía de instalación (Windows): extrae el zip en `C:\Program Files\Maven\` y agrega `C:\Program Files\Maven\apache-maven-X.X.X\bin` a la variable de entorno `PATH`
- Cierra y vuelve a abrir la terminal, y verifica:

```
mvn -version
```

Debe mostrar `Apache Maven 3.x.x` y, en la línea `Java version`, una versión 17 o superior.

### 3. MySQL 8.0

- Descarga: https://dev.mysql.com/downloads/mysql/
- Durante la instalación, **anota bien la contraseña** del usuario `root`, la necesitarás más adelante
- Opcional pero recomendado: instala también **MySQL Workbench** para administrar la base de datos visualmente

---

## Instalación paso a paso

### Paso 1 — Obtener el proyecto

Clona el repositorio (reemplaza la URL por la de tu repositorio) o descarga el ZIP y descomprímelo:

```bash
git clone <URL-DEL-REPOSITORIO>
cd <carpeta-del-proyecto>
```

> Si no tienes Git instalado, descárgalo en: https://git-scm.com/downloads

La carpeta donde debes situarte es la que contiene el archivo `pom.xml`. Para comprobarlo en PowerShell:

```powershell
dir pom.xml
```

---

### Paso 2 — Crear la base de datos

Tienes dos opciones:

**Opción A — Usando MySQL Workbench (recomendado):**

1. Abre MySQL Workbench y conéctate a tu servidor local
2. En el menú: `File → Open SQL Script...`
3. Navega y abre el archivo `db/init.sql` del proyecto
4. Ejecuta todo con `Ctrl + Shift + Enter`
5. En el panel izquierdo (Schemas) debe aparecer la base de datos `uasd_catalog`

**Opción B — Usando la terminal:**

```bash
mysql -u root -p < db/init.sql
```

Te pedirá tu contraseña de MySQL. Si el comando `mysql` no es reconocido, agrega `C:\Program Files\MySQL\MySQL Server 8.0\bin` a tu variable de entorno `PATH`.

> **Si ya habías ejecutado el script antes**, MySQL dará el error `Table 'facultades' already exists`, porque el script no borra lo anterior. Para empezar de cero, elimina la base de datos y vuelve a ejecutar el script:
>
> ```bash
> mysql -u root -p -e "DROP DATABASE uasd_catalog"
> mysql -u root -p < db/init.sql
> ```

---

### Paso 3 — Configurar la conexión a la base de datos

Por seguridad, las credenciales **no están escritas en el código**: la aplicación las lee de variables de entorno.

| Variable           | Obligatoria | Por defecto                                                                                      |
| ------------------ | ----------- | ------------------------------------------------------------------------------------------------ |
| `UASD_DB_PASSWORD` | Sí\*        | vacía                                                                                            |
| `UASD_DB_USER`     | No          | `root`                                                                                           |
| `UASD_DB_URL`      | No          | `jdbc:mysql://localhost:3306/uasd_catalog?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true` |

\* Solo si tu MySQL tiene contraseña.

En Windows (PowerShell), **en la misma terminal** donde vas a ejecutar la aplicación:

```powershell
$env:UASD_DB_PASSWORD = "mi_password"
```

En Linux / macOS:

```bash
export UASD_DB_PASSWORD="mi_password"
```

> La variable solo vale para la ventana de terminal donde la defines: si la cierras, tendrás que definirla otra vez.
>
> Si ejecutas el proyecto desde un IDE (IntelliJ, VS Code, Eclipse), define `UASD_DB_PASSWORD` en la configuración de ejecución del IDE, porque no usa las variables de tu terminal.

---

### Paso 4 — Compilar y ejecutar

Desde la carpeta que contiene el `pom.xml`, ejecuta:

```bash
mvn clean compile exec:java
```

La primera ejecución puede tardar un poco porque Maven descarga automáticamente el driver de MySQL. Las siguientes veces será más rápido. Al terminar, se abrirá la ventana del catálogo.

---

## Solución de errores comunes

| Error                                        | Causa                                         | Solución                                                                                                           |
| -------------------------------------------- | --------------------------------------------- | ------------------------------------------------------------------------------------------------------------------ |
| `'mvn' is not recognized`                    | Maven no está en el PATH                      | Agrega la carpeta `bin` de Maven a las variables de entorno y reabre la terminal                                   |
| `'mysql' is not recognized`                  | MySQL no está en el PATH                      | Agrega `C:\Program Files\MySQL\MySQL Server 8.0\bin` al PATH                                                       |
| `release version X not supported`            | Maven usa una versión de Java demasiado vieja | Instala Java 17 o superior y verifica con `mvn -version` que la línea `Java version` muestre 17 o más              |
| `Access denied for user 'root'`              | Contraseña incorrecta o sin definir           | Define la variable de entorno `UASD_DB_PASSWORD` en la misma terminal (Paso 3)                                     |
| `Unknown database 'uasd_catalog'`            | No se ejecutó el `init.sql`                   | Ejecuta el archivo `db/init.sql` en MySQL (Paso 2)                                                                 |
| `Table 'facultades' already exists`          | El `init.sql` ya se había ejecutado           | Borra la base de datos y vuelve a ejecutar el script (ver nota del Paso 2)                                         |
| `Communications link failure`                | MySQL no está corriendo                       | Inicia el servicio MySQL desde el Administrador de servicios de Windows                                            |
| `No sources to compile` / `no POM in this directory` | Estás en una carpeta equivocada       | Sitúate en la carpeta que contiene el `pom.xml`                                                                    |

Si la ventana se abre pero muestra un mensaje de error al cargar el catálogo, revisa las variables de entorno del Paso 3 y que MySQL esté en ejecución.

---

## Cómo funciona

La aplicación consulta la base de datos **una sola vez**, al abrirse, y a partir de ahí filtra y busca en memoria.

```
Inicio ──► Main ──► CatalogoCarrerasUASD (ventana)
                         │
                         ├─ 1. Carga en segundo plano ──► CatalogoDB ──► MySQL (1 consulta con JOIN)
                         │                                    │
                         │                              List<Carrera>
                         │                                    │
                         └─ 2. Filtro por facultad + texto, en memoria (Carrera.coincide)
```

### Clases

| Archivo                     | Responsabilidad                                                                                                  |
| --------------------------- | ---------------------------------------------------------------------------------------------------------------- |
| `Main.java`                 | Punto de entrada: configura el aspecto visual (Nimbus) y abre la ventana principal.                              |
| `CatalogoCarrerasUASD.java` | Ventana principal: tabla, combo de facultades, buscador, barra de estado y lógica de filtrado.                   |
| `CatalogoDB.java`           | Acceso a datos: lee la configuración del entorno, mantiene una sola conexión y carga el catálogo completo.       |
| `Carrera.java`              | Modelo de datos inmutable de una carrera, con la lógica de búsqueda sin tildes ni mayúsculas.                    |
| `Benchmark.java`            | Prueba de rendimiento que compara el comportamiento original con el optimizado.                                   |

### Base de datos

El script `db/init.sql` crea la base `uasd_catalog` con tres tablas relacionadas:

```
facultades (id, nombre)
    └── escuelas (id, nombre, facultad_id)
            └── carreras (id, codigo_plan, nombre, escuela_id)
```

---

## Optimizaciones de rendimiento

La versión original abría una conexión nueva y ejecutaba una consulta SQL por cada tecla pulsada en el buscador. Ahora:

- **Una sola consulta por sesión**: el catálogo se carga una vez con un `JOIN` de 3 tablas y el filtrado por facultad y la búsqueda de texto se hacen en memoria (`TableRowSorter` + `RowFilter`).
- **Una sola conexión reutilizada** en lugar de abrir una por operación.
- **Carga en segundo plano** con `SwingWorker`, para que la ventana no se congele.
- **Búsqueda con retardo (debounce de 200 ms)** para no filtrar en cada pulsación.
- **Búsqueda insensible a tildes y mayúsculas**, con los mismos resultados que el `LIKE` original.
- **Credenciales fuera del código** (variables de entorno).

En una sesión típica (carga inicial, escribir `ingenieria` letra por letra y filtrar por facultad), el número de consultas baja de **13 a 1**.

### Medición

`Benchmark.java` ejecuta esa sesión con el comportamiento original y con el nuevo, sobre el catálogo cargado desde `db/init.sql`, e imprime el número de consultas, de conexiones y el tiempo mediano de ambas versiones. Ejecútalo con las mismas variables de entorno de la aplicación:

```bash
mvn compile exec:java -Dexec.mainClass=com.uasd_Catalog.Benchmark
```

En PowerShell, escribe el argumento entre comillas: `mvn compile exec:java "-Dexec.mainClass=com.uasd_Catalog.Benchmark"`.

El número de consultas y de conexiones es siempre el mismo; los tiempos dependen del equipo y de la versión de MySQL.

---

## Documentación del código

Todas las clases, campos y métodos están documentados con comentarios **Javadoc** (`/** ... */`), y el `pom.xml` incluye comentarios XML. Para generar la documentación en HTML:

```bash
mvn javadoc:javadoc
```

El resultado queda en `target/site/apidocs/index.html`.

---

## Estructura del proyecto

```
Catálogo_Carreras/
├── db/
│   └── init.sql                      → Script para crear y poblar la base de datos
├── pom.xml                           → Configuración de Maven y dependencias
└── src/main/java/com/uasd_Catalog/
    ├── Main.java                     → Punto de entrada, lanza la ventana principal
    ├── CatalogoCarrerasUASD.java     → Interfaz gráfica y filtrado
    ├── CatalogoDB.java               → Conexión reutilizada y consulta del catálogo
    ├── Carrera.java                  → Modelo de datos y lógica de búsqueda en memoria
    └── Benchmark.java                → Comparación de rendimiento original vs. optimizado
```

---

## Captura

<img width="1286" height="773" alt="image" src="https://github.com/user-attachments/assets/622d3ce6-38d8-4afe-a802-03e2edd436fc" />

---

## Autores

Estudiantes de Licenciatura en Informática — UASD

| Nombre                    | Matrícula |
| ------------------------- | --------- |
| Nelson Arjuna Mendoza     | 100643232 |
| Cristal Leidy Del Rosario | 100635951 |
| Edward Cedano             | 100630954 |
| Eduard D. Castro Pérez    | 100597934 |
| Jomil Mota                | 100617004 |
| Wondel Antonio Alonso     | 100604431 |
