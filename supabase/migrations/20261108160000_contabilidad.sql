-- Sprint 7 — Contabilidad: plan de cuentas, asientos, mayor y reportes
-- Aplicar en el SQL Editor de Supabase (o con npx supabase db push).

-- ---------------------------------------------------------------------------
-- Folio de asientos
-- ---------------------------------------------------------------------------

create sequence if not exists public.asiento_numero_seq;

create or replace function public.next_asiento_numero()
returns text language sql as $$
  select 'ASI-' || to_char(now(), 'YYYYMMDD') || '-' ||
         lpad(nextval('public.asiento_numero_seq')::text, 5, '0');
$$;

-- ---------------------------------------------------------------------------
-- Plan de cuentas
-- ---------------------------------------------------------------------------

create table if not exists public.plan_cuentas (
  id         uuid primary key default gen_random_uuid(),
  codigo     text not null unique,
  nombre     text not null,
  tipo       text not null check (tipo in ('ACTIVO','PASIVO','CAPITAL','INGRESO','GASTO')),
  naturaleza text not null check (naturaleza in ('DEUDORA','ACREEDORA')),
  nivel      integer not null default 1 check (nivel >= 1),
  padre_id   uuid references public.plan_cuentas(id),
  activa     boolean not null default true,
  version    integer not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_plan_cuentas_tipo on public.plan_cuentas (tipo);
create index if not exists idx_plan_cuentas_padre on public.plan_cuentas (padre_id);

-- Cuentas base (necesarias para los asientos automáticos)
insert into public.plan_cuentas (codigo, nombre, tipo, naturaleza, nivel) values
  ('1101', 'Caja',                    'ACTIVO',  'DEUDORA',   1),
  ('1102', 'Bancos',                  'ACTIVO',  'DEUDORA',   1),
  ('1201', 'Cuentas por cobrar',      'ACTIVO',  'DEUDORA',   1),
  ('1301', 'Inventario',              'ACTIVO',  'DEUDORA',   1),
  ('2101', 'Cuentas por pagar',       'PASIVO',  'ACREEDORA', 1),
  ('2102', 'IVA por pagar',           'PASIVO',  'ACREEDORA', 1),
  ('3101', 'Capital',                 'CAPITAL', 'ACREEDORA', 1),
  ('4101', 'Ingresos por ventas',     'INGRESO', 'ACREEDORA', 1),
  ('5101', 'Costo de ventas',         'GASTO',   'DEUDORA',   1),
  ('5201', 'Gastos generales',        'GASTO',   'DEUDORA',   1)
on conflict (codigo) do nothing;

-- ---------------------------------------------------------------------------
-- Asientos y líneas
-- ---------------------------------------------------------------------------

create table if not exists public.asientos (
  id          uuid primary key default gen_random_uuid(),
  numero      text not null unique default public.next_asiento_numero(),
  fecha       timestamptz not null default now(),
  descripcion text not null,
  referencia  text,
  origen      text not null default 'MANUAL'
              check (origen in ('MANUAL','COMPRA','VENTA','PAGO','NOMINA','AJUSTE')),
  estado      text not null default 'REGISTRADO'
              check (estado in ('REGISTRADO','ANULADO')),
  created_at  timestamptz not null default now(),
  updated_at  timestamptz not null default now()
);

create index if not exists idx_asientos_fecha on public.asientos (fecha desc);
create index if not exists idx_asientos_origen on public.asientos (origen);
create index if not exists idx_asientos_referencia on public.asientos (referencia);

create table if not exists public.lineas_asiento (
  id          uuid primary key default gen_random_uuid(),
  asiento_id  uuid not null references public.asientos(id) on delete cascade,
  cuenta_id   uuid not null references public.plan_cuentas(id),
  debe        numeric(14,2) not null default 0 check (debe >= 0),
  haber       numeric(14,2) not null default 0 check (haber >= 0),
  descripcion text,
  created_at  timestamptz not null default now(),
  check (debe > 0 or haber > 0)
);

create index if not exists idx_lineas_asiento_asiento on public.lineas_asiento (asiento_id);
create index if not exists idx_lineas_asiento_cuenta on public.lineas_asiento (cuenta_id);

-- Cada asiento debe cuadrar (debe = haber). Se valida al hacer commit.
create or replace function public.validar_asiento_cuadre()
returns trigger
language plpgsql
as $$
declare
  v_asiento uuid;
  v_debe numeric(14,2);
  v_haber numeric(14,2);
begin
  v_asiento := coalesce(new.asiento_id, old.asiento_id);
  select coalesce(sum(debe), 0), coalesce(sum(haber), 0)
    into v_debe, v_haber
    from public.lineas_asiento
   where asiento_id = v_asiento;
  if v_debe <> v_haber then
    raise exception 'Asiento % descuadrado: debe=% haber=%', v_asiento, v_debe, v_haber;
  end if;
  return null;
end;
$$;

drop trigger if exists lineas_asiento_cuadre on public.lineas_asiento;
create constraint trigger lineas_asiento_cuadre
  after insert or update or delete on public.lineas_asiento
  deferrable initially deferred
  for each row execute function public.validar_asiento_cuadre();

-- ---------------------------------------------------------------------------
-- Triggers de updated_at y auditoría
-- ---------------------------------------------------------------------------

drop trigger if exists plan_cuentas_updated_at on public.plan_cuentas;
create trigger plan_cuentas_updated_at
  before update on public.plan_cuentas
  for each row execute function public.set_updated_at();
drop trigger if exists plan_cuentas_audit on public.plan_cuentas;
create trigger plan_cuentas_audit
  after insert or update or delete on public.plan_cuentas
  for each row execute function public.audit_row();

drop trigger if exists asientos_updated_at on public.asientos;
create trigger asientos_updated_at
  before update on public.asientos
  for each row execute function public.set_updated_at();
drop trigger if exists asientos_audit on public.asientos;
create trigger asientos_audit
  after insert or update or delete on public.asientos
  for each row execute function public.audit_row();

-- ---------------------------------------------------------------------------
-- RLS: lectura para autenticados; escritura vía API (service_role)
-- ---------------------------------------------------------------------------

do $$
declare
  t text;
begin
  foreach t in array array['plan_cuentas', 'asientos', 'lineas_asiento'] loop
    execute format('alter table public.%I enable row level security', t);
    execute format('drop policy if exists %I on public.%I', t || '_select', t);
    execute format(
      'create policy %I on public.%I for select to authenticated using (true)',
      t || '_select', t
    );
  end loop;
end;
$$;
