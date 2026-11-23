# DB Component 

Proyecto académico desarrollado para la materia de **Programación Visual** 

## Estructura del proyecto

```
DBComponent/
├── src/
│   ├── main/
│   │   ├── java/com/dbcomponent/
│   │   │   ├── database/DatabaseConnection.java  ← Conexión JDBC
│   │   │   ├── component/DBComponent.java         ← Componente CRUD
│   │   │   ├── model/Student.java                 ← Modelo de datos
│   │   │   ├── ui/MainWindow.java                 ← Interfaz Swing
│   │   │   └── App.java                           ← Punto de entrada
│   │   └── resources/
│   │       └── config.properties                  ← Configuración (editar)
│   └── test/
├── database/
│   └── schema.sql                                 ← Script SQL
├── pom.xml
└── README.md
```

---

### 1. Configurar PostgreSQL

```sql
-- Conectarse como superusuario
psql -U postgres

-- Crear la base de datos
CREATE DATABASE dbcomponent_db;

-- Salir
\q
```

```bash
-- Ejecutar el script SQL
psql -U postgres -d dbcomponent_db -f database/schema.sql
```

### 2. Configurar la conexión

Edita el archivo `src/main/resources/config.properties`:

```properties
db.url=jdbc:postgresql://localhost:5432/dbcomponent_db
db.user=postgres
db.password=TU_CONTRASEÑA_AQUI
db.loginTimeout=10
```

> **Importante:** No subas `config.properties` con tu contraseña real a GitHub. Ya está incluido en `.gitignore`.

### 3. Compilar el proyecto

Desde la raíz del proyecto, en una terminal **cmd.exe** (no PowerShell):

```cmd
mvnw.cmd clean package
```

Esto genera el archivo `target/db-component-1.0.0-jar-with-dependencies.jar`.

### 4. Ejecutar la aplicación

```cmd
java -jar target/db-component-1.0.0-jar-with-dependencies.jar
```

---

## Funcionalidades del DB Component

| Método | Descripción |
|---|---|
| `connect()` | Establece la conexión con PostgreSQL |
| `disconnect()` | Cierra la conexión de forma segura |
| `isConnected()` | Verifica si hay conexión activa |
| `insert(Student)` | Inserta un estudiante y retorna el objeto con su ID |
| `findAll()` | Retorna lista de todos los estudiantes |
| `findById(int)` | Busca un estudiante por su ID |
| `update(Student)` | Actualiza los datos de un estudiante |
| `delete(int)` | Elimina un estudiante por su ID |
| `count()` | Retorna el número total de estudiantes |

---

## Funcionalidades de la interfaz gráfica

- **Registrar** estudiantes con validación de campos obligatorios.
- **Visualizar** todos los estudiantes en una tabla.
- **Seleccionar** un estudiante haciendo clic en la tabla para cargar sus datos.
- **Actualizar** la información de un estudiante seleccionado.
- **Eliminar** un estudiante con confirmación previa.
- **Limpiar** el formulario para nuevo ingreso.
- **Recargar** la tabla manualmente.
- **Indicador** de estado de conexión en el encabezado.
- **Mensajes** de éxito, advertencia y error en diálogos.

---


