# DB Component

Proyecto académico de **Programación Visual**. Un componente de acceso a datos
**general**: no conoce tablas, entidades ni gestores concretos. Cada base de
datos tiene su **propio dominio** y la interfaz se genera desde metadatos.

## Idea central

```
config.properties ──► EntityDescriptor ──► DataContext ──► MainWindowController ──► MainWindow
   (base de datos)       (dominio)        (conexión+servicio)   (acciones)            (Swing)
```

No existe un "componente de estudiantes". Existe un componente que, al que le
enchufas un descriptor, trabaja con estudiantes, mascotas o cualquier otra
entidad. PostgreSQL y SQLite son independientes: el primero puede usar
`StudentMapping` y el segundo `PetMapping`, sin que uno sepa del otro.

## Estructura

```
DBComponent/
├── src/main/java/com/dbcomponent/
│   ├── core/                       ← librería reutilizable (cero referencias a Student)
│   │   ├── ConnectionProvider, ConfigConnectionProvider, ConfigProfiles
│   │   ├── ConnectionProviderRegistry  ← adaptador legacy (usa ConfigProfiles)
│   │   ├── Dialect, SqliteDialect, PostgresDialect, DialectResolver
│   │   ├── EntityMapping, ColumnMapping, Keys
│   │   ├── SchemaIntrospector, MapEntityDescriptor  ← tablas existentes genéricas
│   │   ├── SqlGenerator, Repository, JdbcRepository
│   │   ├── DataContext, DataContextProvider, DescriptorContext
│   │   ├── ConfiguredDataContextProvider, ConfigLoader
│   │   └── DataAccessException, DuplicateKeyException
│   ├── record/                     ← contrato entre servicios y UI
│   │   ├── EntityDescriptor        ← SPI: enchufa un dominio nuevo
│   │   ├── RecordService, EntityRecordService
│   │   ├── RecordDefinition, FieldDefinition, FieldValidator, RecordRow
│   ├── component/DBComponent.java  ← fachada genérica DBComponent<T, K>
│   ├── demo/
│   │   ├── StudentMapping.java     ← descriptor de estudiantes (Postgres)
│   │   └── pets/Pet.java, PetMapping.java  ← descriptor de mascotas (SQLite)
│   ├── ui/
│   │   ├── MainWindow.java         ← Swing: sólo renderiza y delega
│   │   └── MainWindowController.java ← contexto, validación y CRUD (sin Swing)
│   ├── database/DatabaseConnection.java ← adaptador legacy delgado
│   └── App.java                    ← composition root: registra descriptores
├── src/main/resources/
│   ├── config.properties          ← configuración real (ignorada por Git)
│   └── config.properties.example  ← ejemplo con dos dominios
├── database/                       ← scripts SQL equivalentes al DDL generado
└── src/test/java/                  ← tests JUnit 5 con SQLite en memoria/archivo temporal
```

## 1. Configurar cada base con su dominio

Copia `config.properties.example` como `src/main/resources/config.properties`:

```properties
db.active=postgres

# PostgreSQL → estudiantes
db.profiles.postgres.url=jdbc:postgresql://localhost:5432/dbcomponent_db
db.profiles.postgres.user=postgres
db.profiles.postgres.password=TU_CONTRASEÑA_AQUI
db.profiles.postgres.entity=com.dbcomponent.demo.StudentMapping
db.profiles.postgres.driver=org.postgresql.Driver

# SQLite → mascotas
db.profiles.sqlite.url=jdbc:sqlite:./dbcomponent_demo.db
db.profiles.sqlite.entity=com.dbcomponent.demo.pets.PetMapping
db.profiles.sqlite.createSchema=true
```

- `db.profiles.<nombre>.entity` admite un nombre *fully-qualified* o un alias
  registrado en `App` (`students`, `pets`). No hay que tocar la librería.
- `createSchema=true` genera el DDL desde el `EntityMapping` del descriptor,
  adaptado al motor (`SERIAL`/`AUTOINCREMENT`). **No hay script SQL para
  mascotas**: el esquema sale de los metadatos. Los scripts de `database/`
  equivalen al DDL generado para estudiantes, para quien prefiera aplicarlos
  a mano.
- Se acepta también la configuración plana original (`db.url`, `db.user`, ...);
  se registra como perfil `postgres` y también necesita su `entity`.
- `ConfigProfiles` concentra el descubrimiento de perfiles, la herencia de
  valores y la elección del activo. Lo usan tanto `ConfiguredDataContextProvider`
  como el adaptador `ConnectionProviderRegistry`, para no duplicar reglas.
- `db.profiles.<nombre>.driver` fuerza `Class.forName` del driver. Es
  recomendable en el JAR fusionado, porque `assembly` no conserva el
  `META-INF/services/java.sql.Driver` de todos los drivers; de todos modos
  `ConfigConnectionProvider` intenta registrar los drivers conocidos del
  classpath cuando `DriverManager` no encuentra ninguno.
- El perfil activo se puede cambiar con `-Ddb.active=sqlite` o pasando el
  perfil como argumento: `java -jar ... sqlite`.

### Tablas existentes sin clase mapping

Para trabajar con una tabla que ya existe (por ejemplo `items` en `app.db`)
no hace falta escribir `ItemMapping`. Basta con declarar la tabla; los metadatos
se leen de forma perezosa al abrir el contexto y la fila se representa como
`Map<String, Object>`:

```properties
db.profiles.items.url=jdbc:sqlite:./app.db
db.profiles.items.table=items
# entity=metadata es opcional si ya está table=...
db.profiles.items.entity=metadata
db.profiles.items.entityName=Item
db.profiles.items.entityPlural=Items
# db.profiles.items.schema=public      # sólo si el motor lo necesita
db.profiles.items.createSchema=false
```

`SchemaIntrospector` usa `DatabaseMetaData` para obtener columnas, tipos JDBC,
tamaño, nulabilidad, unicidad, clave primaria y auto-generación.
`MapEntityDescriptor` convierte eso en `EntityMapping<Map<String, Object>>` y en
un `RecordDefinition`, por lo que la UI se genera igual que con los ejemplos.

Limitaciones actuales: se admite **una sola columna de clave primaria**; si la
tabla no tiene clave o tiene clave compuesta, el contexto falla con un mensaje
claro. La PK auto-generada no aparece en el formulario; la PK manual sí, para
que el usuario pueda introducirla. No se crea ni modifica el esquema de una
tabla existente salvo que `createSchema=true`.

## 2. Compilar, probar y ejecutar

```powershell
Remove-Item -Recurse -Force .\target -ErrorAction SilentlyContinue
cmd.exe /c mvnw.cmd -B package
java -jar target\db-component-1.0.0-jar-with-dependencies.jar sqlite
```

Los tests usan SQLite en memoria o en un archivo temporal: **no necesitan
PostgreSQL instalado**. `ContextIndependenceTest` comprueba que dos contextos
con dominios distintos no comparten esquema ni datos; `MainWindowControllerTest`
valida que el controlador hace CRUD y cambia de dominio sin depender de Swing;
y `MetadataTableTest` verifica el CRUD sobre tablas existentes sin clase mapping
por tabla, incluida una clave primaria manual.

## 3. Arquitectura de la vista

`MainWindow` no contiene lógica de acceso a datos: construye los componentes y
delega cada acción en `MainWindowController`. El controlador:

- elige el contexto activo y cambia de dominio con `switchContext`;
- valida los valores del formulario con `FieldValidator`;
- ejecuta `insert`/`update`/`delete` a través de `RecordService`;
- cierra los contextos al terminar.

Las reglas de validación están en `FieldValidator` (genéricas: `email()`,
`integer()`); `FieldDefinition` sólo describe etiquetas, tamaño y obligatoriedad,
y su método `validate()` delega para mantener compatibilidad. Los mensajes
concretos siguen declarándose en el descriptor de cada dominio.

## 4. Añadir un dominio nuevo (sin tocar el componente ni la UI)

Implementa `EntityDescriptor` con dos cosas: el mapeo JDBC y la descripción
que consume la interfaz.

```java
public final class PersonMapping implements EntityDescriptor {
    @Override
    public EntityMapping<Person> entityMapping() {
        return EntityMapping.of("personas", Person::new, List.of(
            ColumnMapping.column("id", Types.INTEGER, Person::getId,
                (p, v) -> p.setId(Keys.asInt(v))).primaryKey().build(),
            ColumnMapping.column("nombre", Types.VARCHAR, Person::getNombre,
                (p, v) -> p.setNombre(Keys.asString(v)))
                .size(100).notNull().build()
        ));
    }

    @Override
    public RecordDefinition recordDefinition() {
        return new RecordDefinition("Persona", "Personas", List.of(
            FieldDefinition.key("id", "ID").build(),
            FieldDefinition.text("nombre", "Nombre *", 100).required().build(),
            FieldDefinition.text("correo", "Correo", 150)
                .validator(FieldValidator.email(), "Correo no válido.").build()
        ));
    }
}
```

Después declara la clase en el perfil que quieras:

```properties
db.profiles.otra_base.url=jdbc:sqlite:./otra.db
db.profiles.otra_base.entity=com.miapp.PersonMapping
db.profiles.otra_base.createSchema=true
```

La UI construye sola los campos, las columnas, los títulos y los mensajes desde
`RecordDefinition`. Al cambiar de origen en el combo cambia **todo el dominio**,
no sólo la conexión.

## API del componente

`DBComponent<T, K>` expone `insert`, `findAll`, `findById`, `update`, `delete`,
`count`, `createTableSql`, `createTable`, `connect`, `disconnect`,
`isConnected` y `getConnectionInfo`. `K` es genérico (`Object` admite `int`,
`long`, `UUID`, `String`, ...). Internamente delega en `JdbcRepository`, que es
el único que genera SQL, siempre a través de un `Dialect`.

- **Motor**: se detecta por `DatabaseMetaData` o se fija con
  `db.profiles.<nombre>.dialect`.
- **Errores**: `DuplicateKeyException` se decide por `SQLState`/`errorCode`,
  no comparando textos de mensajes.
- **Capa legacy**: `ConnectionProviderRegistry` y `DatabaseConnection`
  siguen disponibles como adaptadores delgados, comparten `ConfigProfiles`
  con la arquitectura actual y no son el eje del diseño.

> **Seguridad:** no distribuyas el JAR con `config.properties` real: el
> `jar-with-dependencies` incluye los recursos compilados con credenciales.
