-- PawBook şeması. Supabase panelinde SQL Editor'a yapıştırılıp çalıştırılır (önce bu dosya, sonra policies.sql).
-- Kullanıcılar Supabase Auth'ta (auth.users) durur, burada ayrı bir users tablosu yok.
-- user_id sütunları giriş yapan kullanıcının kimliğini (auth.uid()) kendiliğinden alır, Android'in göndermesine gerek yok.

create table public.pets (
  id          bigint generated always as identity primary key,
  user_id     uuid not null default auth.uid() references auth.users (id) on delete cascade,
  name        text not null check (char_length(btrim(name)) > 0),
  species     text not null check (species in ('DOG', 'CAT', 'BIRD', 'RABBIT', 'FISH')),
  breed       text,
  birth_date  date not null check (birth_date <= current_date),
  weight      numeric(6, 2) check (weight > 0),
  note        text,
  photo       text,
  created_at  timestamptz not null default now()
);

create table public.events (
  id           bigint generated always as identity primary key,
  user_id      uuid not null default auth.uid() references auth.users (id) on delete cascade,
  pet_id       bigint not null references public.pets (id) on delete cascade,
  type         text not null check (type in ('VACCINE', 'CHECKUP', 'MEDICINE', 'OTHER')),
  title        text not null check (char_length(btrim(title)) > 0),
  date_time    timestamptz not null,
  note         text,
  done         boolean not null default false,
  repeat_type  text not null default 'NONE' check (repeat_type in ('NONE', 'DAILY', 'WEEKLY', 'MONTHLY')),
  created_at   timestamptz not null default now()
);

-- Fotoğraf sıkıştırılmış JPEG olarak base64 metin tutulur (uzun kenar en fazla 800 px)
create table public.memories (
  id          bigint generated always as identity primary key,
  user_id     uuid not null default auth.uid() references auth.users (id) on delete cascade,
  pet_id      bigint not null references public.pets (id) on delete cascade,
  photo       text not null,
  note        text not null check (char_length(btrim(note)) > 0),
  date        date not null,
  created_at  timestamptz not null default now()
);

create index pets_user_id_idx     on public.pets (user_id);
create index events_user_id_idx   on public.events (user_id);
create index events_pet_id_idx    on public.events (pet_id);
create index events_date_time_idx on public.events (date_time);
create index memories_user_id_idx on public.memories (user_id);
create index memories_pet_id_idx  on public.memories (pet_id);
