# Sprint 12 — Seguridad

**Fase 3 · Sprint 12.** Integra Supabase Auth (JWT), control de acceso por roles
(RBAC), interceptor/guarda en Angular y una página de seguridad con la matriz de
permisos.

> La seguridad del backend es **opt-in** (`AUTH_REQUIRED=true`) para no romper la demo
> académica. Por defecto queda desactivada y el login de Angular funciona en modo demo
> con rol `ADMIN`.

## 1. Backend

### 1.1 Validación de JWT

`AuthMiddleware` intercepta las peticiones a `/api/v1/*`:

1. Exige `Authorization: Bearer <jwt>`.
2. Valida el token contra Supabase Auth: `GET {SUPABASE_URL}/auth/v1/user` con
   `apikey: SUPABASE_ANON_KEY`.
3. Extrae el rol de `app_metadata.role` (o `user_metadata.role`; por defecto `CLIENTE`).
4. Aplica RBAC por módulo para operaciones de escritura:

| Módulo | Roles permitidos |
|---|---|
| Compras / Proveedores | `COMPRADOR`, `ADMIN` |
| Inventario / Almacenes | `ALMACEN`, `ADMIN` |
| Ventas / Clientes / Facturas / CxC | `VENDEDOR`, `ADMIN` |
| Contabilidad | `CONTADOR`, `ADMIN` |
| RRHH / Nómina | `RRHH`, `ADMIN` |
| Reportería | `GERENTE`, `ADMIN` |

- `GET` está permitido para cualquier usuario autenticado (formularios necesitan catálogos).
- Sin token → `401 NO_AUTENTICADO`. Rol insuficiente → `403 SIN_PERMISO`.
- `/health`, `/docs` y `OPTIONS` (CORS) son públicos.

### 1.2 Configuración

En `.env`:

```env
SUPABASE_URL=https://<ref>.supabase.co
SUPABASE_ANON_KEY=<anon-key>
AUTH_REQUIRED=true
```

Reinicia el backend. Si `SUPABASE_URL`/`SUPABASE_ANON_KEY` faltan, responde
`503 AUTH_NO_CONFIGURADA`.

## 2. Frontend

- `AuthService`:
  - Con `supabaseUrl` y `supabaseAnonKey` configurados, hace login contra
    `/auth/v1/token?grant_type=password` y guarda el JWT.
  - Sin configuración, login demo con rol `ADMIN`.
  - Expone `hasRole`, `hasAnyRole` y persiste la sesión en `localStorage`.
- `authInterceptor`: agrega `Authorization: Bearer <jwt>` a todas las peticiones.
- `authGuard`: si Supabase está configurado y no hay token, redirige a `/login`.
- **Menú por rol**: cada opción declara sus roles y el shell filtra las visibles.
- **Página Seguridad** (`/seguridad`): sesión actual, estado de Supabase Auth y matriz
  de permisos por módulo.

### 2.1 Habilitar login real

En `frontend/src/environments/environment.development.ts`:

```ts
supabaseUrl: 'https://<ref>.supabase.co',
supabaseAnonKey: '<anon-key>',
```

Crea usuarios en **Supabase → Authentication** y asigna el rol en
**User Metadata** (`role: ADMIN`, `VENDEDOR`, etc.) o `app_metadata.role`.
Con `AUTH_REQUIRED=true`, el backend hará cumplir los permisos.

## 3. Gestión de usuarios y roles (ADMIN)

La SPA incluye en **Seguridad** las pestañas **Usuarios** y **Roles** (solo visibles para ADMIN).

### 3.1 Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/v1/usuarios` | Lista usuarios de Supabase Auth. |
| POST | `/api/v1/usuarios` | Crea usuario (email, contraseña, nombre, rol). |
| PUT | `/api/v1/usuarios/{id}/rol` | Cambia el rol del usuario. |
| DELETE | `/api/v1/usuarios/{id}` | Elimina el usuario. |
| GET | `/api/v1/roles` | Catálogo de roles. |
| POST | `/api/v1/roles` | Crea un rol nuevo. |

Estos endpoints están **siempre protegidos** y exigen un JWT válido con rol `ADMIN`,
aunque `AUTH_REQUIRED` esté desactivado. El backend usa la `service_role` key para
llamar a la Admin API de Supabase Auth (`/auth/v1/admin/users`), por lo que esa llave
**nunca** llega al frontend.

### 3.2 Requisitos para usarlos

1. Aplicar `supabase/migrations/20261108180000_seguridad_roles.sql` (catálogo de roles).
2. Tener `SUPABASE_URL` y `SUPABASE_SERVICE_ROLE_KEY` en el `.env` del backend.
3. Configurar `supabaseUrl` y `supabaseAnonKey` en `frontend/src/environments/environment.development.ts`.
4. Crear el **primer ADMIN** en Supabase → Authentication → Users y asignarle
   `role: ADMIN` en su metadata.
5. Iniciar sesión en el ERP con ese usuario. Sin sesión real de Supabase, las pestañas
   de Usuarios/Roles responderán `401` (la demo no tiene token).

Los roles nuevos se guardan en el catálogo y pueden asignarse a usuarios. El RBAC del
backend solo tiene permisos de escritura definidos para los roles base; un rol personalizado
podrá consultar (GET) pero no escribir en módulos hasta que se le asigne una regla.

## 4. Verificación

| Verificación | Resultado |
|---|---|
| `sbt test` | 41 pruebas, 0 fallos |
| `ng build` | build correcto |
| Login demo | funciona sin Supabase (rol ADMIN) |
| Modo seguro | token validado + RBAC activable por entorno |

## 5. Pendiente

- Refresh automático de token y cierre de sesión en Supabase.
- Administración de usuarios/roles desde la SPA (hoy se hace en Supabase Dashboard).
- Pruebas end-to-end con usuarios reales de cada rol.
