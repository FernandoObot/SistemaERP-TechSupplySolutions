-- Sprint 12 — Seguridad: catálogo de roles para administración de usuarios
-- Aplicar en el SQL Editor de Supabase.

create table if not exists public.roles (
  id          uuid primary key default gen_random_uuid(),
  nombre      text not null unique,
  descripcion text,
  activo      boolean not null default true,
  created_at  timestamptz not null default now()
);

insert into public.roles (nombre, descripcion) values
  ('ADMIN',     'Configuración total, usuarios y roles'),
  ('GERENTE',   'Consulta de dashboards, reportes y seguridad'),
  ('COMPRADOR', 'Compras y proveedores'),
  ('ALMACEN',   'Inventario y recepciones'),
  ('VENDEDOR',  'Ventas, clientes y crédito'),
  ('CONTADOR',  'Contabilidad y finanzas'),
  ('RRHH',      'Empleados, nómina y costo de personal'),
  ('CLIENTE',   'Portal: catálogo y sus pedidos')
on conflict (nombre) do nothing;

do $$
begin
  execute 'alter table public.roles enable row level security';
  execute 'drop policy if exists roles_select on public.roles';
  execute 'create policy roles_select on public.roles for select to authenticated using (true)';
end;
$$;
