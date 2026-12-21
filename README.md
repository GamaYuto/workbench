# SQL Workbench/J

SQL Workbench/J es una herramienta de consulta SQL para bases de datos, independiente del motor y escrita en Java. Funciona con cualquier base de datos que tenga un controlador JDBC, tanto con interfaz gráfica como en modo consola o por lotes.

Este es el repositorio Git público del proyecto.

- **Descargar esta versión (instalable): https://github.com/JNACHO2001/workbench/releases/latest**
- Página del proyecto original: http://www.sql-workbench.eu
- Licencia: https://www.sql-workbench.eu/manual/license.html
- Código bajo licencia Apache 2.0 (ver [`LICENSE`](LICENSE))

## Características principales

- **Editor SQL** con resaltado de sintaxis, autocompletado, formateador de sentencias y macros.
- **Múltiples conexiones y perfiles**, con soporte para túneles SSH.
- **Explorador de objetos de la base de datos**: tablas, vistas, índices, triggers, procedimientos, dependencias y claves foráneas.
- **Edición de datos** directamente sobre los resultados, con navegación por filas padre e hijas.
- **Exportación e importación** de datos en varios formatos (texto/CSV, XML, HTML, JSON, Excel y OpenDocument, SQL `INSERT`, DbUnit), con transformación mediante plantillas XSLT.
- **Copia de datos entre bases** (`WbCopy`) y comparación de datos y esquemas (`WbDataDiff`, `WbSchemaDiff`), incluida la generación de scripts de migración para Liquibase, PostgreSQL, Oracle, SQL Server y Derby.
- **Informes de esquema** (`WbSchemaReport`) y búsqueda de texto en datos y código fuente de objetos (`WbGrepData`, `WbGrepSource`).
- **Lenguaje de scripting propio** con comandos `Wb*` (variables, ejecución de scripts, condiciones, etc.), útil para automatizar tareas por lotes.
- **Modo consola** para trabajar sin entorno gráfico.
- Apariencia moderna con [FlatLaf](https://www.formdev.com/flatlaf/).

## Requisitos

- **Java 21 o superior** (el proyecto se compila con `maven.compiler.target = 21`).
- El **controlador JDBC** de la base de datos que quieras usar. Se configura desde la propia aplicación; el proyecto incluye plantillas de controladores y la lista de controladores disponibles en Maven.
- Opcional: las bibliotecas adicionales para funciones concretas (por ejemplo, exportación a Excel o JNA) se copian en la carpeta `ext`.

## Ejecución

Descarga el archivo `sqlworkbench-X.Y.Z.zip` de la [última versión](https://github.com/JNACHO2001/workbench/releases/latest), descomprímelo donde quieras y usa los scripts de arranque incluidos (también están en [`scripts/`](scripts)):

| Plataforma | Interfaz gráfica | Modo consola |
|---|---|---|
| Linux / macOS | `sqlworkbench.sh` | `sqlwbconsole.sh` |
| Windows | `sqlworkbench.cmd` | `sqlwbconsole.cmd` |

La clase principal es `workbench.WbStarter`. Los scripts buscan Java en este orden: carpeta `jre` junto a la aplicación, variable `WORKBENCH_JDK`, `JAVA_HOME` y, por último, el `java` del `PATH`. Con la variable `WB_JAVA_OPTIONS` puedes pasar opciones adicionales a la JVM.

También hay scripts `download_jre.*` para descargar un JRE junto a la aplicación.

## Compilación

El proyecto puede compilarse con **Maven** (`pom.xml`) o con **Ant** (`scripts/build.xml`).

```bash
# Con Maven (Java 21 o superior)
mvn package
```

El `pom.xml` genera `sqlworkbench.jar` con `workbench.WbStarter` como clase principal. Las dependencias se esperan en la carpeta `lib/` junto al JAR.

El archivo `scripts/build.xml` contiene los objetivos usados para publicar versiones (`jar`, `release`, `dev-release`, `website`, `generate-lexer`, entre otros).

> Nota: el código fuente usa la codificación `ISO-8859-15`.

## Pruebas

Las pruebas unitarias se ejecutan con JUnit. Por defecto (perfil `test-default`) se excluyen las pruebas del grupo `DBTest`, que necesitan un servidor de base de datos real, y se usan H2 y HSQLDB como dependencias de prueba. El `pom.xml` incluye además perfiles de Maven para probar contra motores reales:

`test-postgres`, `test-oracle`, `test-mssql`, `test-mysql`, `test-mariadb`, `test-firebird` y `test-db2`.

En [`scripts/`](scripts) hay scripts SQL de ayuda para preparar esos entornos (`create_postgres_test_db.sql`, `create_oracle_test_user.sql`, `firebird_grants.sql`).

```bash
mvn test                      # pruebas por defecto
mvn test -Ptest-postgres      # ejemplo: pruebas contra PostgreSQL
```

## Estructura del repositorio

```
.
├── pom.xml                  Configuración de Maven
├── src/
│   ├── main/
│   │   ├── java/            Código fuente (paquete workbench, jline, org)
│   │   └── resources/       Textos de la interfaz, ayuda de comandos y plantillas SQL por motor
│   └── test/                Pruebas unitarias y recursos de prueba
├── scripts/                 Scripts de arranque, build.xml (Ant), historial de versiones y scripts SQL de prueba
├── xslt/                    Plantillas XSLT para exportar datos y generar informes y scripts de diferencias
├── website/                 Contenido del sitio web y capturas de pantalla
├── nb-license-header.txt    Cabecera de licencia para los archivos fuente
└── LICENSE                  Apache License 2.0
```

Dentro de `src/main/java/workbench` los paquetes principales son:

| Paquete | Contenido |
|---|---|
| `gui` | Interfaz gráfica: editor, perfiles, explorador de objetos, acciones, componentes |
| `sql` | Análisis y ejecución de SQL, formateador, macros y comandos `Wb*` (`sql/wbcommands`) |
| `db` | Acceso a metadatos y soporte específico para cada motor de base de datos |
| `storage` | Manejo de conjuntos de resultados y datos |
| `console` | Modo consola |
| `ssh` | Túneles SSH |
| `liquibase` | Integración con Liquibase |
| `resource`, `util`, `log` | Configuración, recursos, utilidades y registro |

## Dependencias principales

JSch (SSH), FlatLaf (apariencia), Apache POI y SODS (Excel y OpenDocument), Apache Log4j 2, DbUnit y JNA.

Las versiones exactas están en [`pom.xml`](pom.xml).

## Idiomas

Los textos de la interfaz y la ayuda de los comandos están disponibles en inglés y alemán (`src/main/resources/language`).

## Valores del mantenedor

El mantenedor de este proyecto defiende los siguientes valores:

- derechos humanos
- diversidad
- inclusión
- justicia social
- igualdad
- protección del clima

El mantenedor de este proyecto rechaza lo siguiente:

- racismo
- fascismo
- desigualdad

![100% Humano](human-created.png)
