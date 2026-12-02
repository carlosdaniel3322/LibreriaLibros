# Biblioteca Virtual

Aplicacion web para gestionar Libros y Revistas. El backend usa Spring Boot, PostgreSQL, JPA/Hibernate y JWT; el frontend es una SPA desarrollada con Angular.

## Funcionalidades

- CRUD persistente de Libros y Revistas en PostgreSQL.
- Consulta JPQL para buscar Libros por titulo o autor.
- Actualizacion transaccional por lote: si un elemento falla, se revierten todos los cambios del lote.
- Autenticacion mediante JWT y autorizacion por roles `LECTOR`, `EDITOR` y `ADMIN`.
- Formularios Angular con validaciones y mensajes visibles.
- Integracion real Angular -> API REST Spring Boot -> PostgreSQL.

## Arquitectura

```text
Angular SPA -> Controller -> Service -> Repository -> PostgreSQL
```

- `Libro` y `Revista` son entidades JPA.
- Los repositorios extienden `JpaRepository`.
- Los servicios se inyectan por constructor.
- Angular se organiza en `core` para autenticacion, guard, interceptor y servicios HTTP; y `features` para las pantallas.

## Requisitos

- Java 24.
- PostgreSQL con una base de datos llamada `biblioteca_pf2026`.
- Node.js y npm para ejecutar el frontend Angular.
- NetBeans 25 es opcional, pero puede usarse para ejecutar el backend.
- Postman es opcional para probar la coleccion incluida.

pgAdmin 4 permite crear y revisar la base de datos, pero no es necesario para ejecutar la aplicacion.

## Configuracion de base de datos

Antes de iniciar el backend, configura las credenciales de PostgreSQL en PowerShell:

```powershell
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="TU_CONTRASENA"
```

Opcionalmente, si PostgreSQL no usa el puerto o nombre por defecto:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/biblioteca_pf2026"
```

Hibernate crea o actualiza automaticamente las tablas `libros`, `revistas`, `usuarios` y `roles`.

## Ejecutar el proyecto

### 1. Backend Spring Boot

Desde la raiz del proyecto:

```powershell
.\mvnw.cmd spring-boot:run
```

En NetBeans se puede usar `Clean and Build` y luego `Run Project`.

El backend queda disponible en `http://localhost:8080`.

### 2. Frontend Angular

En otra terminal:

```powershell
cd frontend
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
npm install
npm start
```

Abre `http://localhost:4200`. El backend debe continuar iniciado en el puerto `8080`.

CORS esta configurado para permitir la comunicacion desde `http://localhost:4200` hacia la API Spring Boot.

## Seguridad y JWT

El login se realiza mediante:

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "lector",
  "password": "lector123"
}
```

La respuesta contiene `accessToken`. Las rutas protegidas reciben el encabezado:

```http
Authorization: Bearer <accessToken>
```

| Usuario | Contrasena | Rol | Acciones principales |
| --- | --- | --- | --- |
| `lector` | `lector123` | `LECTOR` | Consultar catalogo |
| `editor` | `editor123` | `EDITOR` | Consultar, crear y actualizar |
| `admin` | `admin123` | `ADMIN` | Todas las acciones, incluida eliminar |

Angular guarda el token al iniciar sesion y `auth.interceptor.ts` lo agrega automaticamente a las solicitudes protegidas.

## Endpoints principales

| Metodo | URI | Rol requerido | Respuesta exitosa |
| --- | --- | --- | --- |
| POST | `/api/auth/login` | Publico | Token JWT, `200` |
| GET | `/api/libros` | LECTOR, EDITOR o ADMIN | Lista, `200` |
| POST | `/api/libros` | EDITOR o ADMIN | Libro creado, `201` |
| GET | `/api/libros/{id}` | LECTOR, EDITOR o ADMIN | Libro, `200` |
| PUT | `/api/libros/{id}` | EDITOR o ADMIN | Libro actualizado, `200` |
| DELETE | `/api/libros/{id}` | ADMIN | Sin contenido, `204` |
| GET | `/api/libros/buscar?texto=spring` | LECTOR, EDITOR o ADMIN | Coincidencias JPQL, `200` |
| PUT | `/api/libros/lote` | EDITOR o ADMIN | Lote actualizado, `200` |
| GET | `/api/revistas` | Token JWT valido | Lista, `200` |
| POST | `/api/revistas` | Token JWT valido | Revista creada, `201` |
| GET | `/api/revistas/{id}` | Token JWT valido | Revista, `200` |
| PUT | `/api/revistas/{id}` | Token JWT valido | Revista actualizada, `200` |
| DELETE | `/api/revistas/{id}` | Token JWT valido | Sin contenido, `204` |
| PUT | `/api/revistas/lote` | Token JWT valido | Lote actualizado, `200` |

## Consulta JPQL y transacciones

`LibroRepository` usa una consulta `@Query` para buscar Libros por titulo o autor sin distinguir mayusculas de minusculas:

```http
GET /api/libros/buscar?texto=spring
```

La operacion `PUT /api/libros/lote` usa `@Transactional`. Si algun identificador no existe, la solicitud falla y no se conserva ninguna actualizacion del lote.

## Validaciones y manejo de errores

Las validaciones se realizan tanto en Angular como en Spring Boot.

| Situacion | Codigo HTTP | Mensaje o comportamiento |
| --- | --- | --- |
| Datos incompletos, ISBN/ISSN con longitud invalida, precio o stock negativo | `400 Bad Request` | El backend devuelve el detalle del campo; Angular muestra el error antes de enviar. |
| Sin token o token invalido | `401 Unauthorized` | La ruta protegida no permite el acceso. |
| Usuario autenticado sin permisos suficientes | `403 Forbidden` | Por ejemplo, LECTOR no puede eliminar un Libro. |
| Libro o Revista inexistente | `404 Not Found` | La API devuelve un error con el recurso solicitado. |
| ISBN o ISSN repetido | `409 Conflict` | Angular muestra que el ISBN o ISSN ya esta registrado. |

La pantalla de inicio de sesion muestra `Contraseña incorrecta.` si el acceso falla, sin mostrar detalles internos de la API.

## Pruebas automatizadas

Ejecuta desde la raiz:

```powershell
.\mvnw.cmd test
```

Las pruebas se encuentran en `src/test/java` e incluyen servicios, contratos HTTP con MockMvc y seguridad:

- Login correcto devuelve un JWT.
- Ruta protegida sin token devuelve `401`.
- LECTOR puede consultar Libros.
- LECTOR no puede crear Libros y recibe `403`.
- Operaciones CRUD y errores de recursos inexistentes para Libros y Revistas.

## Postman

Importa `postman/tiendaLibros.postman_collection.json` en Postman. Con el backend iniciado:

1. Ejecuta la carpeta `Autenticacion JWT` o toda la coleccion desde Collection Runner.
2. Los tokens de LECTOR, EDITOR y ADMIN se guardan automaticamente en variables de la coleccion.
3. Ejecuta los casos de Libros y Revistas. Incluyen scripts que validan los codigos HTTP esperados.

La coleccion comprueba login, rutas protegidas, CRUD, consulta JPQL y errores `401`, `400` y `404`.

## Frontend Angular

El frontend se encuentra en `frontend/src/app`:

```text
core/                 autenticacion, guard, interceptor y servicios HTTP
features/auth/        inicio de sesion
features/home/        pantalla principal
features/books/       lista, busqueda y formulario de Libros
features/magazines/   lista y formulario de Revistas
```

Las rutas principales son `/login`, `/`, `/libros` y `/revistas`. El usuario puede demostrar el flujo completo iniciando sesion, creando o editando con EDITOR, y eliminando con ADMIN. Los cambios se guardan en PostgreSQL.
