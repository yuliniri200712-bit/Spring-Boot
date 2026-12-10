# TaskFlow API

API REST para la gestión de tareas y categorías, construida con **Spring Boot 3**, **Spring Data JPA**, **MySQL**, **Spring Security con JWT** y documentada con **Swagger/OpenAPI 3**.

## 🌐 API desplegada (Sesión 6.1)

| Recurso | Enlace |
|---|---|
| **Swagger UI** | https://taskflow-api-prod-xggo.onrender.com/swagger-ui.html |
| URL base de la API | https://taskflow-api-prod-xggo.onrender.com/api/v1 |
| Especificación OpenAPI (JSON) | https://taskflow-api-prod-xggo.onrender.com/v3/api-docs |

Desplegada en **Render** (plan gratuito, contenedor Docker) con base de datos **MySQL en Aiven Cloud** (conexión SSL).

> ⏳ **Nota:** el plan gratuito de Render suspende el servicio tras 15 minutos sin uso. La primera petición puede tardar entre **30 y 60 segundos** mientras el servidor despierta; después responde con normalidad.

## 👤 Usuarios de prueba

| Usuario | Contraseña | Rol | Acceso |
|---|---|---|---|
| `admin` | `admin123` | ADMIN | Acceso total: tareas, categorías (crear y eliminar), estadísticas |
| `user` | `user123` | USER | Estadísticas, health check y consulta de categorías. **No** tiene acceso a tareas (recibe `403 Forbidden`) |

También se puede crear un usuario nuevo con `POST /api/v1/auth/register` (queda con rol USER).

## 🧪 Cómo probarla desde Swagger UI

1. Abrir la [Swagger UI](https://taskflow-api-prod-xggo.onrender.com/swagger-ui.html).
2. En **Autenticación → `POST /api/v1/auth/login`** pulsar **Try it out** y enviar:
   ```json
   { "username": "admin", "password": "admin123" }
   ```
3. Copiar el valor de `token` de la respuesta.
4. Pulsar el botón **Authorize** 🔒 (arriba a la derecha), pegar **solo el token** (sin escribir `Bearer`) y pulsar **Authorize** → **Close**.
5. Probar los endpoints, por ejemplo:
   - `POST /api/v1/tasks` → crea una tarea (**201 Created**):
     ```json
     { "title": "Revisar despliegue", "description": "Probada desde Render" }
     ```
   - `GET /api/v1/tasks` → lista las tareas guardadas en MySQL (Aiven).
6. Para ver la seguridad por roles, repetir el login con `user` / `user123`: al consultar `GET /api/v1/tasks` responde **403 Acceso Denegado**. Sin token, cualquier endpoint protegido responde **401 No Autorizado**.

## 📚 Endpoints principales

| Método | Endpoint | Permiso |
|---|---|---|
| POST | `/api/v1/auth/register` | Público |
| POST | `/api/v1/auth/login` | Público |
| GET | `/api/v1/tasks` · `/api/v1/tasks/{id}` | ADMIN, DEV |
| POST | `/api/v1/tasks` | ADMIN, DEV |
| PUT | `/api/v1/tasks/{id}` | ADMIN, DEV |
| PATCH | `/api/v1/tasks/{id}/complete` | ADMIN, DEV |
| DELETE | `/api/v1/tasks/{id}` | ADMIN |
| GET | `/api/v1/categories` | Autenticado |
| POST | `/api/v1/categories` | ADMIN |
| DELETE | `/api/v1/categories/{id}` | ADMIN |
| GET | `/api/v1/stats` | Autenticado |
| GET | `/api/v1/health` · `/api/v1/health/mensaje` | Autenticado |

## 🛠️ Tecnologías

Java 17 · Spring Boot 3.5 · Spring Data JPA / Hibernate · MySQL 8 · Spring Security + JWT (JJWT) · Bean Validation · springdoc-openapi (Swagger UI) · Docker · Render · Aiven

## 💻 Ejecución local

Requisitos: Java 17+ y un MySQL en `localhost:3306` (usuario `root`, contraseña `rootpassword`, base `taskflowdb`).

```bash
./mvnw spring-boot:run
```

Swagger UI local: http://localhost:8081/swagger-ui.html · Pruebas automatizadas: `./mvnw test`
