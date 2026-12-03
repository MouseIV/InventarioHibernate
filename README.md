# Inventario con Hibernate

## 📍 Ubicación del proyecto

`C:\Users\diego\Documentos\GitHub\2-DAM\AccesoDatos\hibernate`

---

## 📦 Archivos principales

| Archivo | Ubicación | Descripción |
|---------|-----------|-------------|
| `pom.xml` | raíz | Maven con Hibernate 7.4 y MariaDB 3.5 |
| `persistence.xml` | `src/main/resources/META-INF/` | Conexión a `localhost:3307/inventario` (usuario: `alumno`) |
| `Material.java` | `src/main/java/com/example/` | Entidad con columna `categoria_id` añadida |
| `Categoria.java` | `src/main/java/com/example/` | Nueva entidad para categorías |
| `MaterialDAO.java` | `src/main/java/com/example/` | DAO con CRUD, categorías, SQL nativo y rollback |
| `MaterialDAO.listarPorCategoria()` | (ampliación) | Filtro JPQL por categoría |
| `CategoriaDAO.java` | `src/main/java/com/example/` | DAO para categorías (ampliación) |
| `Main.java` | `src/main/java/com/example/` | Menú de consola |

---

## ✅ Estado

- **Compila**: `mvn clean compile` → BUILD SUCCESS
- **Migración ya ejecutada**: la base `inventario` en el Docker contiene `categorias` y `materiales.categoria_id`
- **Credenciales**: `alumno/alumno` (puerto 3307)

---

## ▶️ Ejecutar

```powershell
cd "C:\Users\diego\Documentos\GitHub\2-DAM\AccesoDatos\hibernate"
mvn exec:java -Dexec.mainClass="com.example.Main"
```

---

## 📋 Menú

```
1 Alta
2 Buscar 
3 Listar 
4 Cambiar stock
5 Borrar 
6 Categorías 
7 Asignar categoría
8 Stock bajo 
9 Prueba rollback 
10 Alta de categoría (ampliación)
11 Filtrar por categoría (ampliación, JPQL)

0 Salir
```

---

## 🔧 Ampliaciones (mejora la nota)

### 1. CategoriaDAO.java

DAO dedicado a operaciones con categorías:
- `insertar(String nombre)` → crea con persist()
- `listarTodas()` → todas las categorías
- `buscarPorId(int id)` → busca una categoría
- `borrar(int id)` → elimina una categoría

**Prueba de nombre duplicado** (`case 10`):
- Intentas crear una categoría que ya existe
- Aparece `PersistenceException` porque hay `UNIQUE` en la columna

### 2. Filtro JPQL por categoría

Método `MaterialDAO.listarPorCategoria(int idCategoria)`:

```jpql
SELECT m FROM Material m WHERE m.categoria.id = :idCategoria ORDER BY m.id
```

Diferencia con SQL nativo:
- **JPQL**: habla con la **entidad Material** (objeto Java)
- **SQL nativo**: habla con la **tabla materiales** y columnas directamente

---

## 📚 Explicaciones técnicas

### ¿Por qué un objeto fuera del EntityManager no actualiza la base?

Hibernate usa **dirty checking**: detecta los cambios solo mientras la entidad está **gestionada** por un EntityManager abierto. Si recuperas un material con `find()` y cierras el gestor, el objeto queda **desconectado**. Modificarlo con `setStock()` solo cambia el objeto en memoria; no se envía ningún UPDATE a MariaDB hasta que no se recupere de nuevo o se abra una nueva transacción.

### ¿Cómo funciona el rollback?

1. Se abre un EntityManager
2. Se busca el material
3. Se cambia el stock con `setStock()`
4. Se llama a `em.flush()` → envía el UPDATE a MariaDB
5. Se llama a `tx.rollback()` → deshace el cambio
6. El stock vuelve a su valor original

El `flush()` envía los cambios a la base, pero como la transacción aún no está confirmada, el `rollback` las revierte completamente.

---

## 📖 Referencias útiles

- Hibernate ORM 7.4
- Jakarta Persistence 3.2 (JPA)
- MariaDB Connector/J 3.5