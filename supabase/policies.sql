-- Satır bazlı güvenlik (RLS). schema.sql'den sonra çalıştırılır.
-- Kural: bir kullanıcı yalnızca user_id'si kendi kimliği olan satırları görür ve değiştirir.
-- events ve memories için ayrıca pet_id'nin de kendi hayvanı olması şart (başkasının hayvanına kayıt eklenemez).

alter table public.pets    enable row level security;
alter table public.events  enable row level security;
alter table public.memories enable row level security;

-- Anonim (giriş yapmamış) kullanıcı hiçbir şeye erişemesin, giriş yapanlar tablo işlemlerini yapabilsin.
revoke all on public.pets, public.events, public.memories from anon;
grant select, insert, update, delete on public.pets, public.events, public.memories to authenticated;

-- pets
create policy pets_select on public.pets for select to authenticated using (user_id = (select auth.uid()));
create policy pets_insert on public.pets for insert to authenticated with check (user_id = (select auth.uid()));
create policy pets_update on public.pets for update to authenticated using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));
create policy pets_delete on public.pets for delete to authenticated using (user_id = (select auth.uid()));

-- events
create policy events_select on public.events for select to authenticated using (user_id = (select auth.uid()));
create policy events_insert on public.events for insert to authenticated with check (
  user_id = (select auth.uid())
  and exists (select 1 from public.pets p where p.id = pet_id and p.user_id = (select auth.uid()))
);
create policy events_update on public.events for update to authenticated
  using (user_id = (select auth.uid()))
  with check (
    user_id = (select auth.uid())
    and exists (select 1 from public.pets p where p.id = pet_id and p.user_id = (select auth.uid()))
  );
create policy events_delete on public.events for delete to authenticated using (user_id = (select auth.uid()));

-- memories
create policy memories_select on public.memories for select to authenticated using (user_id = (select auth.uid()));
create policy memories_insert on public.memories for insert to authenticated with check (
  user_id = (select auth.uid())
  and exists (select 1 from public.pets p where p.id = pet_id and p.user_id = (select auth.uid()))
);
create policy memories_delete on public.memories for delete to authenticated using (user_id = (select auth.uid()));
