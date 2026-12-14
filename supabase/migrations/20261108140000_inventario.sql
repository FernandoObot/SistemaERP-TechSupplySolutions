-- Sprint 3 — Inventario: movimientos completos, alertas, conteos y reportes
-- Aplicar con: npx supabase db push  (o pegarlo en el SQL Editor de Supabase)

-- ---------------------------------------------------------------------------
-- Ajustes a tablas existentes
-- ---------------------------------------------------------------------------

alter table public.stock
  add column if not exists reservado integer not null default 0
  check (reservado >= 0);

alter table public.movimientos_inventario
  add column if not exists motivo text;

create index if not exists idx_mov_inv_tipo on public.movimientos_inventario (tipo, fecha desc);
create index if not exists idx_mov_inv_fecha on public.movimientos_inventario (fecha desc);
create index if not exists idx_stock_almacen on public.stock (almacen_id);

-- ---------------------------------------------------------------------------
-- Alertas de inventario (stock bajo / máximo / obsolescencia)
-- ---------------------------------------------------------------------------

create table if not exists public.alertas_inventario (
  id          uuid primary key default gen_random_uuid(),
  producto_id uuid not null references public.productos(id),
  almacen_id  uuid not null references public.almacenes(id),
  tipo        text not null check (tipo in ('STOCK_BAJO','STOCK_MAXIMO','OBSOLESCENCIA')),
  mensaje     text not null,
  atendida    boolean not null default false,
  fecha       timestamptz not null default now(),
  created_at  timestamptz not null default now()
);

create index if not exists idx_alertas_pendientes
  on public.alertas_inventario (atendida, fecha desc)
  where atendida = false;
create index if not exists idx_alertas_producto
  on public.alertas_inventario (producto_id, almacen_id, tipo);

-- ---------------------------------------------------------------------------
-- Conteos cíclicos con ajuste auditado
-- ---------------------------------------------------------------------------

create table if not exists public.conteos (
  id            uuid primary key default gen_random_uuid(),
  almacen_id    uuid not null references public.almacenes(id),
  observaciones text,
  usuario_id    text,
  fecha         timestamptz not null default now(),
  created_at    timestamptz not null default now(),
  updated_at    timestamptz not null default now()
);

create index if not exists idx_conteos_almacen on public.conteos (almacen_id, fecha desc);

create table if not exists public.detalles_conteo (
  id              uuid primary key default gen_random_uuid(),
  conteo_id       uuid not null references public.conteos(id) on delete cascade,
  producto_id     uuid not null references public.productos(id),
  stock_anterior  integer not null check (stock_anterior >= 0),
  cantidad_fisica integer not null check (cantidad_fisica >= 0),
  diferencia      integer not null,
  ajustado        boolean not null default false,
  created_at      timestamptz not null default now()
);

create index if not exists idx_detalles_conteo_conteo on public.detalles_conteo (conteo_id);
create index if not exists idx_detalles_conteo_prod on public.detalles_conteo (producto_id);

-- ---------------------------------------------------------------------------
-- Triggers de updated_at y auditoría
-- ---------------------------------------------------------------------------

create trigger conteos_updated_at
  before update on public.conteos
  for each row execute function public.set_updated_at();

create trigger movimientos_inventario_audit
  after insert or update or delete on public.movimientos_inventario
  for each row execute function public.audit_row();

create trigger conteos_audit
  after insert or update or delete on public.conteos
  for each row execute function public.audit_row();

-- ---------------------------------------------------------------------------
-- RLS: lectura para autenticados; escritura vía API (service_role)
-- ---------------------------------------------------------------------------

do $$
declare
  t text;
begin
  foreach t in array array['alertas_inventario', 'conteos', 'detalles_conteo'] loop
    execute format('alter table public.%I enable row level security', t);
    execute format(
      'create policy %I on public.%I for select to authenticated using (true)',
      t || '_select', t
    );
  end loop;
end;
$$;
