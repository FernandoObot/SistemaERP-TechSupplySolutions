# Backend (API Scala)

## Requisitos

- JDK 21 LTS
- sbt 1.13.x (el runner descarga la versión declarada en `project/build.properties`)
- `DATABASE_URL` (Postgres de Supabase) en el entorno o en `.env`

## Comandos

```bash
./run-dev.sh     # carga ../.env y arranca la API en http://localhost:8080
sbt compile      # compila todos los módulos
sbt test         # pruebas unitarias
```

Si prefieres hacerlo manualmente:

```bash
set -a; source ../.env; set +a
sbt "server/run"
```

## Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/health` | Estado del servicio. |
| GET/POST | `/api/v1/proveedores` | Lista / crea proveedor. |
| GET/PUT/DELETE | `/api/v1/proveedores/{id}` | Consulta / actualiza / desactiva. |
| GET/POST | `/api/v1/productos` | Lista / crea producto. |
| GET/PUT/DELETE | `/api/v1/productos/{id}` | Consulta / actualiza / desactiva. |
| GET/POST | `/api/v1/almacenes` | Lista / crea almacén. |
| GET/PUT/DELETE | `/api/v1/almacenes/{id}` | Consulta / actualiza / desactiva. |
| GET/POST | `/api/v1/ordenes-compra` | Lista / crea orden de compra. |
| GET | `/api/v1/ordenes-compra/{id}` | Orden con detalle. |
| POST | `/api/v1/ordenes-compra/{id}/recepciones` | Registra recepción. |
| GET | `/api/v1/ordenes-compra/{id}/recepciones` | Historial de recepciones. |
| POST | `/api/v1/inventario/movimientos` | Registra entrada, salida o ajuste. |
| GET | `/api/v1/inventario/movimientos` | Movimientos paginados y filtrables. |
| GET | `/api/v1/inventario/stock` | Stock por producto/almacén. |
| GET | `/api/v1/inventario/alertas` | Alertas de stock. |
| PATCH | `/api/v1/inventario/alertas/{id}/atender` | Atiende una alerta. |
| POST | `/api/v1/inventario/conteos` | Conteo cíclico con ajustes. |
| GET | `/api/v1/inventario/reportes/rotacion` | Rotación y clasificación ABC. |
| GET/POST | `/api/v1/clientes` | Lista / crea cliente. |
| GET/PUT/DELETE | `/api/v1/clientes/{id}` | Consulta / actualiza / desactiva. |
| GET/POST | `/api/v1/cotizaciones` | Lista / crea cotización. |
| GET | `/api/v1/cotizaciones/{id}` | Cotización con detalle. |
| POST | `/api/v1/cotizaciones/{id}/convertir` | Convierte la cotización en OV. |
| GET | `/api/v1/ordenes-venta` | Lista órdenes de venta. |
| GET | `/api/v1/ordenes-venta/{id}` | OV con detalle. |
| POST | `/api/v1/ordenes-venta/{id}/confirmar` | Valida crédito y reserva stock. |
| POST | `/api/v1/ordenes-venta/{id}/facturar` | Factura y genera cuenta por cobrar. |
| GET | `/api/v1/facturas` | Lista facturas. |
| GET | `/api/v1/cuentas-por-cobrar` | Lista cuentas por cobrar. |
| POST | `/api/v1/cuentas-por-cobrar/{id}/pagos` | Registra un pago. |
| GET/POST | `/api/v1/plan-cuentas` | Lista / crea cuenta contable. |
| GET/PUT/DELETE | `/api/v1/plan-cuentas/{id}` | Consulta / actualiza / desactiva. |
| GET | `/api/v1/asientos` | Lista asientos. |
| GET | `/api/v1/asientos/{id}` | Asiento con líneas. |
| POST | `/api/v1/asientos` | Asiento manual. |
| GET | `/api/v1/contabilidad/balance-prueba` | Balance de prueba. |
| GET | `/api/v1/contabilidad/estado-resultados` | Estado de resultados. |
| GET | `/api/v1/contabilidad/balance-general` | Balance general. |
| GET | `/api/v1/reportes/dashboard` | KPIs del dashboard. |
| GET | `/api/v1/reportes/ventas-por-cliente` | Ventas por cliente. |
| GET | `/api/v1/reportes/ventas-por-linea` | Ventas por línea. |
| GET | `/api/v1/reportes/top-productos` | Productos más vendidos. |
| GET | `/api/v1/reportes/cartera` | Cartera de cuentas por cobrar. |
| GET/POST | `/api/v1/empleados` | Lista / crea empleado. |
| GET/PUT/DELETE | `/api/v1/empleados/{id}` | Consulta / actualiza / desactiva. |
| GET | `/api/v1/nominas` | Lista nóminas. |
| GET | `/api/v1/nominas/{id}` | Nómina con detalle. |
| POST | `/api/v1/nominas` | Genera nómina por periodo. |
| GET | `/api/v1/rrhh/costo-por-departamento` | Costo de personal por departamento. |
| GET/POST | `/api/v1/usuarios` | Lista / crea usuarios (ADMIN, Supabase Auth Admin). |
| PUT | `/api/v1/usuarios/{id}/rol` | Cambia el rol de un usuario (ADMIN). |
| DELETE | `/api/v1/usuarios/{id}` | Elimina un usuario (ADMIN). |
| GET/POST | `/api/v1/roles` | Lista / crea roles (ADMIN). |
| GET | `/docs` | Swagger UI. |
| GET | `/docs/docs.yaml` | OpenAPI generado. |

## Módulos

- `domain`: modelo y reglas puras (Producto, Proveedor, Almacén, Cliente, OrdenCompra,
  Recepción, Movimiento, Stock, Alerta, Conteo, Cotizacion, OrdenVenta, Factura,
  PlanCuenta, Asiento, LineaAsiento).
- `application`: puertos, validación y casos de uso.
- `adapters`: HTTP (Tapir/http4s) y persistencia (Skunk).
- `infrastructure`: configuración de entorno.
- `server`: `Main`, pool de base de datos y arranque de Ember.

## Notas

- `DbConfig` parsea `DATABASE_URL`.
- En desarrollo se usa `SSL.Trusted` para Postgres; en producción usar `SSL.System`
  con la CA correspondiente en el truststore.
- **Autenticación:** `AuthMiddleware` valida el JWT contra Supabase Auth y aplica RBAC
  cuando `AUTH_REQUIRED=true`. Por defecto está desactivada para la demo.
  Requiere `SUPABASE_URL` y `SUPABASE_ANON_KEY` en `.env`.
- `GET` requiere usuario autenticado; las escrituras por módulo exigen el rol
  correspondiente (COMPRADOR, ALMACEN, VENDEDOR, CONTADOR, RRHH, ADMIN).
