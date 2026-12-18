-- Mevcut projeye fotoğraf eşitlemesini ekler (2026-12-18). schema.sql ve policies.sql daha önce çalıştırıldıysa yalnızca bu dosya çalıştırılır.
-- Hayvan fotoğrafı pets.photo sütununa, anılar fotoğraflarıyla birlikte memories tablosuna gider.
-- Fotoğraflar telefonda sıkıştırılır (uzun kenar en fazla 800 px, JPEG) ve base64 metin olarak tutulur.

alter table public.pets add column if not exists photo text;

create table if not exists public.memories (
  id          bigint generated always as identity primary key,
  user_id     uuid not null default auth.uid() references auth.users (id) on delete cascade,
  pet_id      bigint not null references public.pets (id) on delete cascade,
  photo       text not null,
  note        text not null check (char_length(btrim(note)) > 0),
  date        date not null,
  created_at  timestamptz not null default now()
);

create index if not exists memories_user_id_idx on public.memories (user_id);
create index if not exists memories_pet_id_idx  on public.memories (pet_id);

alter table public.memories enable row level security;
revoke all on public.memories from anon;
grant select, insert, update, delete on public.memories to authenticated;

create policy memories_select on public.memories for select to authenticated using (user_id = (select auth.uid()));
create policy memories_insert on public.memories for insert to authenticated with check (
  user_id = (select auth.uid())
  and exists (select 1 from public.pets p where p.id = pet_id and p.user_id = (select auth.uid()))
);
create policy memories_delete on public.memories for delete to authenticated using (user_id = (select auth.uid()));
