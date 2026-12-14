-- Sprint 5 — Ventas: cotizaciones, órdenes de venta, facturación, cuentas por cobrar y pagos
-- Aplicar en el SQL Editor de Supabase (o con npx supabase db push).

-- ---------------------------------------------------------------------------
-- Folios
-- ---------------------------------------------------------------------------

create sequence if not exists public.cot_folio_seq;
create sequence if not exists public.ov_folio_seq;
create sequence if not exists public.fac_folio_seq;

create or replace function public.next_cot_folio()
returns text language sql as $$
  select 'COT-' || to_char(now(), 'YYYYMMDD') || '-' ||
         lpad(nextval('public.cot_folio_seq')::text, 4, '0');
$$;

create or replace function public.next_ov_folio()
returns text language sql as $$
  select 'OV-' || to_char(now(), 'YYYYMMDD') || '-' ||
         lpad(nextval('public.ov_folio_seq')::text, 4, '0');
$$;

create or replace function public.next_fac_folio()
returns text language sql as $$
  select 'FAC-' || to_char(now(), 'YYYYMMDD') || '-' ||
         lpad(nextval('public.fac_folio_seq')::text, 4, '0');
$$;

-- ---------------------------------------------------------------------------
-- Cotizaciones
-- ---------------------------------------------------------------------------

create table if not exists public.cotizaciones (
  id            uuid primary key default gen_random_uuid(),
  folio         text not null unique default public.next_cot_folio(),
  cliente_id    uuid not null references public.clientes(id),
  fecha         timestamptz not null default now(),
  vigencia      date not null,
  estado        text not null default 'BORRADOR'
                check (estado in ('BORRADOR','ENVIADA','APROBADA','RECHAZADA','VENCIDA','CONVERTIDA')),
  subtotal      numeric(14,2) not null default 0 check (subtotal >= 0),
  impuestos     numeric(14,2) not null default 0 check (impuestos >= 0),
  total         numeric(14,2) not null default 0 check (total >= 0),
  observaciones text,
  version       integer not null default 1,
  created_at    timestamptz not null default now(),
  updated_at    timestamptz not null default now()
);

create index if not exists idx_cotizaciones_cliente on public.cotizaciones (cliente_id, fecha desc);
create index if not exists idx_cotizaciones_estado  on public.cotizaciones (estado);

create table if not exists public.detalles_cotizacion (
  id              uuid primary key default gen_random_uuid(),
  cotizacion_id   uuid not null references public.cotizaciones(id) on delete cascade,
  producto_id     uuid not null references public.productos(id),
  cantidad        integer not null check (cantidad > 0),
  precio_unitario numeric(14,2) not null check (precio_unitario >= 0),
  descuento       numeric(14,2) not null default 0 check (descuento >= 0),
  subtotal        numeric(14,2) not null check (subtotal >= 0),
  created_at      timestamptz not null default now()
);

create index if not exists idx_detalles_cotizacion on public.detalles_cotizacion (cotizacion_id);

-- ---------------------------------------------------------------------------
-- Órdenes de venta
-- ---------------------------------------------------------------------------

create table if not exists public.ordenes_venta (
  id            uuid primary key default gen_random_uuid(),
  folio         text not null unique default public.next_ov_folio(),
  cliente_id    uuid not null references public.clientes(id),
  cotizacion_id uuid references public.cotizaciones(id),
  almacen_id    uuid not null references public.almacenes(id),
  fecha         timestamptz not null default now(),
  estado        text not null default 'BORRADOR'
                check (estado in ('BORRADOR','CONFIRMADA','FACTURADA','ENTREGADA','CANCELADA')),
  subtotal      numeric(14,2) not null default 0 check (subtotal >= 0),
  impuestos     numeric(14,2) not null default 0 check (impuestos >= 0),
  total         numeric(14,2) not null default 0 check (total >= 0),
  observaciones text,
  version       integer not null default 1,
  created_at    timestamptz not null default now(),
  updated_at    timestamptz not null default now()
);

create index if not exists idx_ov_cliente on public.ordenes_venta (cliente_id, fecha desc);
create index if not exists idx_ov_estado  on public.ordenes_venta (estado);

create table if not exists public.detalles_ov (
  id              uuid primary key default gen_random_uuid(),
  orden_venta_id  uuid not null references public.ordenes_venta(id) on delete cascade,
  producto_id     uuid not null references public.productos(id),
  cantidad        integer not null check (cantidad > 0),
  precio_unitario numeric(14,2) not null check (precio_unitario >= 0),
  descuento       numeric(14,2) not null default 0 check (descuento >= 0),
  subtotal        numeric(14,2) not null check (subtotal >= 0),
  created_at      timestamptz not null default now()
);

create index if not exists idx_detalles_ov on public.detalles_ov (orden_venta_id);

-- ---------------------------------------------------------------------------
-- Facturas, cuentas por cobrar y pagos
-- ---------------------------------------------------------------------------

create table if not exists public.facturas (
  id             uuid primary key default gen_random_uuid(),
  folio          text not null unique default public.next_fac_folio(),
  orden_venta_id uuid not null unique references public.ordenes_venta(id),
  cliente_id     uuid not null references public.clientes(id),
  fecha          timestamptz not null default now(),
  subtotal       numeric(14,2) not null check (subtotal >= 0),
  impuestos      numeric(14,2) not null check (impuestos >= 0),
  total          numeric(14,2) not null check (total >= 0),
  estado         text not null default 'EMITIDA'
                 check (estado in ('EMITIDA','PAGADA','CANCELADA')),
  version        integer not null default 1,
  created_at     timestamptz not null default now(),
  updated_at     timestamptz not null default now()
);

create index if not exists idx_facturas_cliente on public.facturas (cliente_id, fecha desc);

create table if not exists public.cuentas_por_cobrar (
  id                uuid primary key default gen_random_uuid(),
  factura_id        uuid not null unique references public.facturas(id),
  cliente_id        uuid not null references public.clientes(id),
  monto             numeric(14,2) not null check (monto >= 0),
  saldo             numeric(14,2) not null check (saldo >= 0),
  estado            text not null default 'PENDIENTE'
                    check (estado in ('PENDIENTE','PAGADA','ANULADA')),
  fecha_vencimiento date,
  created_at        timestamptz not null default now(),
  updated_at        timestamptz not null default now()
);

create index if not exists idx_cxc_cliente on public.cuentas_por_cobrar (cliente_id, estado);

create table if not exists public.pagos (
  id         uuid primary key default gen_random_uuid(),
  cuenta_id  uuid not null references public.cuentas_por_cobrar(id),
  monto      numeric(14,2) not null check (monto > 0),
  medio      text not null,
  referencia text,
  fecha      timestamptz not null default now(),
  created_at timestamptz not null default now()
);

create index if not exists idx_pagos_cuenta on public.pagos (cuenta_id, fecha desc);

-- ---------------------------------------------------------------------------
-- Triggers de updated_at y auditoría
-- ---------------------------------------------------------------------------

do $$
declare
  t text;
begin
  foreach t in array array['cotizaciones', 'ordenes_venta', 'facturas', 'cuentas_por_cobrar'] loop
    execute format('drop trigger if exists %I on public.%I', t || '_updated_at', t);
    execute format(
      'create trigger %I before update on public.%I for each row execute function public.set_updated_at()',
      t || '_updated_at', t
    );
    execute format('drop trigger if exists %I on public.%I', t || '_audit', t);
    execute format(
      'create trigger %I after insert or update or delete on public.%I for each row execute function public.audit_row()',
      t || '_audit', t
    );
  end loop;

  execute 'drop trigger if exists pagos_audit on public.pagos';
  execute 'create trigger pagos_audit after insert or update or delete on public.pagos for each row execute function public.audit_row()';
end;
$$;

-- ---------------------------------------------------------------------------
-- RLS: lectura para autenticados; escritura vía API (service_role)
-- ---------------------------------------------------------------------------

do $$
declare
  t text;
begin
  foreach t in array array[
    'cotizaciones', 'detalles_cotizacion', 'ordenes_venta', 'detalles_ov',
    'facturas', 'cuentas_por_cobrar', 'pagos'
  ] loop
    execute format('alter table public.%I enable row level security', t);
    execute format('drop policy if exists %I on public.%I', t || '_select', t);
    execute format(
      'create policy %I on public.%I for select to authenticated using (true)',
      t || '_select', t
    );
  end loop;
end;
$$;
