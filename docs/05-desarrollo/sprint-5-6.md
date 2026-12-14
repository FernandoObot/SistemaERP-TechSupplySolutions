# Sprint 5-6 — Ventas

**Fase 3 · Sprints 5 y 6.** Implementa el ciclo comercial: catálogo de clientes,
cotizaciones con vigencia, órdenes de venta con validación de crédito y reserva de
stock, facturación con IVA, cuentas por cobrar y registro de pagos.

## 1. Alcance

| Sprint | Módulo | Entregado |
|---|---|---|
| 5 | Clientes + Cotizaciones | CRUD de clientes con límite de crédito; cotizaciones con vigencia y conversión. |
| 6 | Órdenes y cobranza | OV con crédito y reserva de stock, factura, CxC y pagos. |

## 2. Backend

### 2.1 Dominio y reglas puras

- `domain.maestra.Cliente`: alta, crédito y saldo.
- `domain.ventas`: `Cotizacion`, `OrdenVenta`, `DetalleVenta`, `Factura`,
  `CuentaPorCobrar`, `Pago` y sus estados.
- `Ventas.calcular`: subtotal, IVA (16 %) y total redondeados a 2 decimales.
- `Ventas.creditoDisponible`: límite − saldo − comprometido.
- `Ventas.vigente`: una cotización vencida no se convierte.
- Validadores: cliente (nombre, crédito, email), cotización (líneas, vigencia,
  descuento ≤ importe) y pago (monto > 0, medio).

### 2.2 Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| GET/POST | `/api/v1/clientes` | Lista / crea cliente. |
| GET/PUT/DELETE | `/api/v1/clientes/{id}` | Consulta / actualiza / desactiva. |
| GET/POST | `/api/v1/cotizaciones` | Lista / crea cotización con líneas. |
| GET | `/api/v1/cotizaciones/{id}` | Cotización con detalle. |
| POST | `/api/v1/cotizaciones/{id}/convertir` | Convierte en OV (elige almacén). |
| GET | `/api/v1/ordenes-venta` | Lista órdenes de venta. |
| GET | `/api/v1/ordenes-venta/{id}` | OV con detalle. |
| POST | `/api/v1/ordenes-venta/{id}/confirmar` | Valida crédito y reserva stock. |
| POST | `/api/v1/ordenes-venta/{id}/facturar` | Descuenta stock, factura y crea CxC. |
| GET | `/api/v1/facturas` | Lista facturas. |
| GET | `/api/v1/cuentas-por-cobrar` | Lista cuentas por cobrar. |
| POST | `/api/v1/cuentas-por-cobrar/{id}/pagos` | Registra pago y actualiza saldo. |

Swagger: <http://localhost:8080/docs> · OpenAPI: `/docs/docs.yaml`
(copia versionada en `api/openapi/api.yaml`, 44 operaciones).

### 2.3 Reglas de negocio

- **Totales:** subtotal = Σ(cantidad × precio − descuento); IVA = 16 %; total = subtotal + IVA.
- **Conversión:** una cotización vencida o ya convertida no genera OV.
- **Crédito:** al confirmar se calcula `límite − saldo − OV confirmadas`; si el total
  excede, se rechaza con `422 REGLA_NEGOCIO`.
- **Reserva de stock:** al confirmar se valida `cantidad − reservado` de cada línea
  con bloqueo (`SELECT … FOR UPDATE`) y se incrementa `stock.reservado`.
- **Facturación:** descuenta `stock.cantidad` y `stock.reservado`, registra movimiento
  `SALIDA` con el folio de la OV, emite factura, crea la cuenta por cobrar (vence a 30
  días) y suma el total al saldo del cliente. Todo en una transacción.
- **Pagos:** no pueden exceder el saldo; actualizan la cuenta y el saldo del cliente.

## 3. Base de datos

Migración: `20261108150000_ventas.sql`.

- Secuencias y folios `COT-`, `OV-`, `FAC-`.
- `cotizaciones` + `detalles_cotizacion`.
- `ordenes_venta` + `detalles_ov`.
- `facturas`, `cuentas_por_cobrar` y `pagos`.
- Triggers de `updated_at` y auditoría (idempotentes con `drop trigger if exists`).
- RLS de lectura para `authenticated` en todas las tablas nuevas.

Aplicar en Supabase (SQL Editor) o con `npx supabase db push`.

## 4. Frontend

- **Clientes** (`/clientes`): tabla con crédito/saldo y diálogo de alta/edición.
- **Ventas** (`/ventas`) con pestañas:
  - **Cotizaciones:** listado, alta con líneas y cálculo de IVA/total, y conversión a OV
    eligiendo almacén.
  - **Órdenes de venta:** confirmar (crédito + reserva) y facturar.
  - **Facturas y cobranza:** facturas emitidas, cuentas por cobrar y registro de pagos.
- Menú lateral habilita **Clientes** y **Ventas**.

## 5. Verificación

| Verificación | Resultado |
|---|---|
| `sbt test` | 27 pruebas, 0 fallos (8 nuevas de ventas) |
| `ng build` | build correcto |
| OpenAPI | 44 operaciones (16 nuevas) |

## 6. Pendiente / riesgos

- **Autenticación JWT:** aún no se valida el token; se hará en el sprint de Seguridad.
- **Asientos contables:** la factura y la recepción aún no generan asientos
  (Sprint 7-8).
- **Detalle en UI:** las tablas muestran folios/totales; el detalle de líneas está
  disponible por API (`GET /cotizaciones/{id}`, `GET /ordenes-venta/{id}`).
- **Paginación UI:** se muestran las primeras 50 filas; falta el paginador de C-02.

## 7. Siguiente: Sprint 7-8 — Contabilidad

1. Plan de cuentas jerárquico.
2. Asientos automáticos desde recepción (CxP) y facturación (CxC/ingresos/IVA).
3. Mayor general y balance de prueba.
4. Estados financieros básicos.
