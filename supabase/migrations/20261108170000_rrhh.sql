-- Sprint 9 — RRHH: nómina simplificada y costo por departamento
-- Aplicar en el SQL Editor de Supabase (o con npx supabase db push).

-- Cuentas contables para la nómina (requiere la migración de contabilidad)
insert into public.plan_cuentas (codigo, nombre, tipo, naturaleza, nivel) values
  ('5102', 'Gastos de personal', 'GASTO',  'DEUDORA',   1),
  ('2103', 'Sueldos por pagar',  'PASIVO', 'ACREEDORA', 1)
on conflict (codigo) do nothing;

-- ---------------------------------------------------------------------------
-- Nóminas
-- ---------------------------------------------------------------------------

create table if not exists public.nominas (
  id         uuid primary key default gen_random_uuid(),
  periodo    text not null unique,
  fecha      timestamptz not null default now(),
  total      numeric(14,2) not null default 0 check (total >= 0),
  estado     text not null default 'REGISTRADA'
             check (estado in ('REGISTRADA','PAGADA','ANULADA')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_nominas_periodo on public.nominas (periodo);

create table if not exists public.detalles_nomina (
  id            uuid primary key default gen_random_uuid(),
  nomina_id     uuid not null references public.nominas(id) on delete cascade,
  empleado_id   uuid not null references public.empleados(id),
  salario_base  numeric(14,2) not null check (salario_base >= 0),
  percepciones  numeric(14,2) not null check (percepciones >= 0),
  deducciones   numeric(14,2) not null default 0 check (deducciones >= 0),
  neto          numeric(14,2) not null check (neto >= 0),
  created_at    timestamptz not null default now()
);

create index if not exists idx_detalles_nomina_nomina on public.detalles_nomina (nomina_id);
create index if not exists idx_detalles_nomina_empleado on public.detalles_nomina (empleado_id);

-- ---------------------------------------------------------------------------
-- Triggers
-- ---------------------------------------------------------------------------

drop trigger if exists nominas_updated_at on public.nominas;
create trigger nominas_updated_at
  before update on public.nominas
  for each row execute function public.set_updated_at();

drop trigger if exists nominas_audit on public.nominas;
create trigger nominas_audit
  after insert or update or delete on public.nominas
  for each row execute function public.audit_row();

-- ---------------------------------------------------------------------------
-- RLS
-- ---------------------------------------------------------------------------

do $$
declare
  t text;
begin
  foreach t in array array['nominas', 'detalles_nomina'] loop
    execute format('alter table public.%I enable row level security', t);
    execute format('drop policy if exists %I on public.%I', t || '_select', t);
    execute format(
      'create policy %I on public.%I for select to authenticated using (true)',
      t || '_select', t
    );
  end loop;
end;
$$;
