# Sistema ERP — TechSupply Solutions

ERP académico para una distribuidora de componentes electrónicos y suministros de TI.
Construido con **Angular + Scala funcional + Supabase** y organizado por capas
(hexagonal) con componentes reutilizables, API REST documentada y base de datos
normalizada.

## Estado

| Fase | Descripción | Estado |
|---|---|---|
| 1 | Análisis y diseño arquitectónico (4+1 vistas, SRS, casos de uso) | ✅ Documentada |
| 2 | Componentes reutilizables (7) | ✅ Documentada |
| 3 | Desarrollo incremental (Sprints 0 a 12) | ✅ Implementada |
| 4 | Pruebas y validación | 🚧 Pruebas unitarias y SQL validadas; pendiente E2E/carga |

## Módulos

- **Gestión maestra:** productos, proveedores, clientes, almacenes y empleados.
- **Compras:** órdenes de compra, recepción, cuentas por pagar y asiento automático.
- **Inventario:** movimientos, stock, alertas, conteos cíclicos y rotación ABC.
- **Ventas:** cotizaciones, órdenes de venta con crédito y reserva de stock, facturas,
  cuentas por cobrar y pagos.
- **Contabilidad:** plan de cuentas, asientos automáticos/manuales, balance de prueba,
  estado de resultados y balance general.
- **Recursos Humanos:** empleados, nómina con asiento contable y costo por departamento.
- **Reportería:** dashboard en tiempo real, ventas por cliente/línea, top productos,
  cartera y exportación CSV.
- **Seguridad:** Supabase Auth (JWT), RBAC, guardas/interceptor Angular y administración
  de usuarios y roles.

## Stack

- **Frontend:** Angular 22 (standalone) + TypeScript + Angular Material + RxJS.
- **Backend:** Scala 3.9 + http4s + Tapir + Cats Effect + Circe + Skunk (sbt 1.13, JDK 21).
- **Datos/Auth:** Supabase (PostgreSQL 15+, Auth, RLS).
- **Reportes:** dashboard y reportes propios con export CSV (Metabase/JasperReports como mejora).
- **Documentación:** Markdown + PlantUML + OpenAPI 3.1 (Swagger UI generado por Tapir).
- **CI:** GitHub Actions (backend, frontend y diagramas).

## Estructura

```
backend/     API Scala 3 (sbt multi-módulo: domain, application, adapters, infrastructure, server)
frontend/    Angular 22 + Angular Material
supabase/    config.toml + migraciones SQL
api/         OpenAPI generado desde Tapir
docs/        SRS, SAD, componentes, diagramas y documentación por sprint
```

## Arranque rápido

### 1. Supabase (web)

1. Crea un proyecto en <https://supabase.com/dashboard>.
2. En **SQL Editor**, ejecuta en orden las migraciones de `supabase/migrations/`:
   - `20261108120000_init_maestra.sql`
   - `20261108130000_compras.sql`
   - `20261108140000_inventario.sql`
   - `20261108150000_ventas.sql`
   - `20261108160000_contabilidad.sql`
   - `20261108170000_rrhh.sql`
   - `20261108180000_seguridad_roles.sql`
3. Copia `.env.example` a `.env` y completa `SUPABASE_URL`, `SUPABASE_ANON_KEY`,
   `SUPABASE_SERVICE_ROLE_KEY` y `DATABASE_URL` (cadena de Postgres del proyecto).

### 2. Backend

```bash
cd backend
./run-dev.sh        # http://localhost:8080 · Swagger en /docs
sbt test            # pruebas unitarias
```

### 3. Frontend

```bash
cd frontend
npm ci
npm start           # http://localhost:4200
npm run build
npm test -- --watch=false
```

### 4. Seguridad (opcional)

- La app funciona en modo demo (login con rol `ADMIN`) sin configurar Auth.
- Para login real: coloca `supabaseUrl` y `supabaseAnonKey` en
  `frontend/src/environments/environment.development.ts`.
- Para exigir JWT/RBAC en toda la API: `AUTH_REQUIRED=true` en `.env`.
- Crea el primer administrador en Supabase Auth y asígnale `role: ADMIN` en su metadata.
- La administración de usuarios y roles (pestañas en **Seguridad**) requiere sesión real
  con rol `ADMIN` y usa la `service_role` solo desde el backend.

## Verificación

- `sbt test`: 41 pruebas unitarias.
- `ng build`: compilación de producción correcta.
- `ng test --watch=false`: pruebas del frontend.
- Migraciones SQL validadas en transacción con rollback.
- OpenAPI: 75 operaciones en `/docs/docs.yaml` y en `api/openapi/api.yaml`.

## Documentación

- [Índice completo](docs/README.md)
- [SRS](docs/01-requisitos/srs.md) · [Casos de uso](docs/01-requisitos/casos-de-uso.md)
- [Entrevistas](docs/01-requisitos/entrevistas.md) · [Procesos AS-IS/TO-BE](docs/01-requisitos/procesos.md)
- [SAD — Arquitectura 4+1 vistas](docs/02-arquitectura/sad.md) · [ADR](docs/02-arquitectura/decisiones.md)
- [Componentes reutilizables](docs/02-arquitectura/componentes/README.md)
- [Sprint 0](docs/05-desarrollo/sprint-0.md) · [Sprint 1-2](docs/05-desarrollo/sprint-1-2.md) ·
  [Sprint 3-4](docs/05-desarrollo/sprint-3-4.md) · [Sprint 5-6](docs/05-desarrollo/sprint-5-6.md) ·
  [Sprint 7-8](docs/05-desarrollo/sprint-7-8.md) · [Sprint 9-10](docs/05-desarrollo/sprint-9-10.md) ·
  [RRHH](docs/05-desarrollo/sprint-11-rrhh.md) · [Seguridad](docs/05-desarrollo/sprint-12-seguridad.md)
- [Backend — API Scala](backend/README.md) · [OpenAPI](api/openapi/README.md)
- [Ramas y commits](docs/04-gestion/ramas-y-commits.md) · [Stack](docs/04-gestion/stack-tecnologico.md)

## Diagramas UML

Fuentes PlantUML en `docs/03-diagramas/plantuml/` y PNG renderizados en
`docs/03-diagramas/exportados/`.

| Vista / Diagrama | Archivo |
|---|---|
| Casos de uso | `casos-de-uso.puml` |
| Paquetes (vista lógica) | `paquetes.puml` |
| Clases del dominio | `clases-dominio.puml` |
| Componentes (implementación) | `componentes.puml` |
| Componentes reutilizables (Fase 2) | `componentes-reutilizables.puml` |
| Despliegue | `despliegue.puml` |
| Secuencia — autenticación y RBAC | `secuencia-autenticacion.puml` |
| Secuencia — usuarios y roles | `secuencia-seguridad-usuarios.puml` |
| Secuencia — compras y recepción | `secuencia-compras.puml` |
| Secuencia — movimientos de inventario | `secuencia-inventario.puml` |
| Secuencia — conteo cíclico | `secuencia-conteo-inventario.puml` |
| Secuencia — ventas, facturación y cobro | `secuencia-ventas.puml` |
| Secuencia — contabilidad y reportes | `secuencia-contabilidad.puml` |
| Secuencia — RRHH y nómina | `secuencia-rrhh.puml` |
| Secuencia — reportería y dashboard | `secuencia-reporteria.puml` |

Renderizar todos los PNG:

```bash
plantuml -tpng -o "$(pwd)/docs/03-diagramas/exportados" \
  docs/03-diagramas/plantuml/*.puml
```

## Flujo de trabajo

- `main` protegida y siempre estable.
- Ramas cortas `feat/*`, `fix/*`, `docs/*` y Pull Requests.
- Commits en formato [Conventional Commits](docs/04-gestion/ramas-y-commits.md).
