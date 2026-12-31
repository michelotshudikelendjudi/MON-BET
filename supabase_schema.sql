-- =============================================================================
-- MON BET — Schéma PostgreSQL pour Supabase (Mode Test / Prototype 18+)
-- À coller et exécuter dans : Supabase Dashboard -> SQL Editor -> New query
-- =============================================================================

-- 1) Catalogue des matchs (lecture publique autorisée, écriture réservée serveur/admin)
create table if not exists public.matches (
  id integer primary key,
  sport text not null check (sport in ('FOOTBALL','BASKETBALL','TENNIS','VOLLEYBALL','HANDBALL','RUGBY','HOCKEY','ESPORTS')),
  scope text not null check (scope in ('NATIONAL','INTERNATIONAL')),
  league_name text not null,
  home_team text not null,
  away_team text not null,
  home_initials text not null,
  away_initials text not null,
  kickoff_label text not null,
  odd_home numeric(5,2) not null check (odd_home >= 1.01),
  odd_draw numeric(5,2) not null check (odd_draw >= 1.01),
  odd_away numeric(5,2) not null check (odd_away >= 1.01),
  is_match_of_the_day boolean not null default false,
  is_live boolean not null default false,
  live_score text,
  live_minute integer,
  updated_at timestamptz not null default now()
);

-- 2) Profils utilisateurs (liés à Supabase Auth)
create table if not exists public.profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  country_iso text not null default 'CD',
  phone_number text not null,
  age_verified_18_plus boolean not null default false,
  used_promo_code text,
  personal_referral_code text not null unique,
  invited_count integer not null default 0,
  demo_balance_cdf numeric(14,2) not null default 50000,
  demo_balance_usd numeric(14,2) not null default 20,
  bonus_balance_cdf numeric(14,2) not null default 0,
  bonus_balance_usd numeric(14,2) not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 3) Historique des bulletins / tickets de paris
create table if not exists public.bet_tickets (
  ticket_id text primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  status text not null default 'PENDING' check (status in ('PENDING','WON','LOST')),
  currency text not null check (currency in ('CDF','USD')),
  stake_amount numeric(14,2) not null check (stake_amount > 0),
  combined_odds numeric(10,2) not null check (combined_odds >= 1.0),
  potential_gain numeric(14,2) not null check (potential_gain > 0),
  picks_summary jsonb not null default '[]'::jsonb,
  created_at timestamptz not null default now()
);

-- 4) Journal des opérations portefeuille (Mobile Money)
create table if not exists public.wallet_transactions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  tx_type text not null check (tx_type in ('DEPOSIT','WITHDRAW','BONUS','BET_SIMULATION','WIN_SIMULATION')),
  label text not null,
  amount numeric(14,2) not null check (amount > 0),
  currency text not null check (currency in ('CDF','USD')),
  created_at timestamptz not null default now()
);

-- =============================================================================
-- Sécurité : Row Level Security (RLS) activé sur toutes les tables
-- =============================================================================
alter table public.matches enable row level security;
alter table public.profiles enable row level security;
alter table public.bet_tickets enable row level security;
alter table public.wallet_transactions enable row level security;

-- Matchs : lecture publique (anon + authenticated), aucune écriture client
drop policy if exists "matches_public_read" on public.matches;
create policy "matches_public_read"
  on public.matches for select
  to anon, authenticated
  using (true);

-- Profils : chaque utilisateur lit/crée/met à jour uniquement son propre profil
-- (Pour un vrai service en argent réel, les soldes doivent être modifiés
--  exclusivement par une Edge Function ou RPC SECURITY DEFINER côté serveur.)
drop policy if exists "profiles_owner_select" on public.profiles;
create policy "profiles_owner_select"
  on public.profiles for select
  to authenticated
  using (auth.uid() = user_id);

drop policy if exists "profiles_owner_insert" on public.profiles;
create policy "profiles_owner_insert"
  on public.profiles for insert
  to authenticated
  with check (auth.uid() = user_id);

drop policy if exists "profiles_owner_update" on public.profiles;
create policy "profiles_owner_update"
  on public.profiles for update
  to authenticated
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

-- Tickets : accès strictement réservé au propriétaire
drop policy if exists "tickets_owner_select" on public.bet_tickets;
create policy "tickets_owner_select"
  on public.bet_tickets for select
  to authenticated
  using (auth.uid() = user_id);

drop policy if exists "tickets_owner_insert" on public.bet_tickets;
create policy "tickets_owner_insert"
  on public.bet_tickets for insert
  to authenticated
  with check (auth.uid() = user_id);

-- Transactions : lecture/insertion strictement réservées au propriétaire
drop policy if exists "wallet_tx_owner_select" on public.wallet_transactions;
create policy "wallet_tx_owner_select"
  on public.wallet_transactions for select
  to authenticated
  using (auth.uid() = user_id);

drop policy if exists "wallet_tx_owner_insert" on public.wallet_transactions;
create policy "wallet_tx_owner_insert"
  on public.wallet_transactions for insert
  to authenticated
  with check (auth.uid() = user_id);

-- =============================================================================
-- Données initiales fictives de démonstration (National/Afrique & International)
-- =============================================================================
insert into public.matches
  (id, sport, scope, league_name, home_team, away_team, home_initials, away_initials, kickoff_label, odd_home, odd_draw, odd_away, is_match_of_the_day, is_live, live_score, live_minute)
values
  (1, 'FOOTBALL', 'NATIONAL', 'Linafoot (Fictif RDC)', 'Lubumbashi FC', 'Kinshasa United', 'LF', 'KU', '16:30', 1.85, 3.20, 4.10, true, true, '1 - 0', 58),
  (2, 'FOOTBALL', 'NATIONAL', 'Linafoot (Fictif RDC)', 'Étoile du Sud', 'AS du Nord', 'ÉS', 'AN', '19:00', 2.10, 3.05, 3.40, false, false, null, null),
  (3, 'BASKETBALL', 'NATIONAL', 'Ligue Basket RDC (Fictif)', 'Copper Stars', 'City Hoopers', 'CS', 'CH', '20:15', 1.72, 3.60, 2.05, false, true, '48 - 44', 24),
  (4, 'FOOTBALL', 'NATIONAL', 'Coupe d''Afrique (Fictif)', 'Casablanca Atlas', 'Dakar Lions', 'CA', 'DL', '21:00', 1.90, 3.15, 3.95, true, false, null, null),
  (101, 'FOOTBALL', 'INTERNATIONAL', 'Coupe d''Europe (Fictif)', 'Madrid Royal', 'Paris Métropole', 'MR', 'PM', '21:00', 2.05, 3.30, 3.45, true, false, null, null),
  (102, 'FOOTBALL', 'INTERNATIONAL', 'Coupe d''Europe (Fictif)', 'London Blues', 'Milano Nero', 'LB', 'MN', '21:00', 1.95, 3.25, 3.80, false, true, '2 - 1', 71)
on conflict (id) do update set
  odd_home = excluded.odd_home,
  odd_draw = excluded.odd_draw,
  odd_away = excluded.odd_away,
  is_live = excluded.is_live,
  live_score = excluded.live_score,
  live_minute = excluded.live_minute,
  updated_at = now();
