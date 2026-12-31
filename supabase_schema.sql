-- =============================================================================
-- MON BET — Schéma PostgreSQL pour Supabase (Mode Test / Prototype 18+)
-- À coller et exécuter dans : Supabase Dashboard -> SQL Editor -> New query
-- =============================================================================

-- 1) Catalogue des matchs (lecture publique autorisée, écriture réservée serveur/admin)
create table if not exists public.matches (
  id integer primary key,
  sport text not null check (sport in ('FOOTBALL','BASKETBALL','TENNIS','VOLLEYBALL','HANDBALL','RUGBY','HOCKEY','ESPORTS')),
  scope text not null check (scope in ('NATIONAL','INTERNATIONAL')),
  region text not null default 'EUROPE' check (region in ('AFRICA','EUROPE','AMERICAS','ASIA_OCEANIA')),
  country_label text not null default '',
  league_name text not null,
  home_team text not null,
  away_team text not null,
  home_initials text not null,
  away_initials text not null,
  kickoff_label text not null,
  odd_home numeric(5,2) not null check (odd_home >= 1.01),
  odd_draw numeric(5,2) check (odd_draw is null or odd_draw = 0 or odd_draw >= 1.01),
  odd_away numeric(5,2) not null check (odd_away >= 1.01),
  has_draw_market boolean not null default true,
  is_match_of_the_day boolean not null default false,
  is_live boolean not null default false,
  live_score text,
  live_minute integer,
  updated_at timestamptz not null default now()
);

-- Migration sûre si la table matches existait déjà
alter table public.matches add column if not exists region text not null default 'EUROPE';
alter table public.matches add column if not exists country_label text not null default '';
alter table public.matches add column if not exists has_draw_market boolean not null default true;
alter table public.matches alter column odd_draw drop not null;

-- 1b) Comparateur multi-bookmakers par match (lecture publique, écriture serveur)
create table if not exists public.bookmaker_odds (
  id uuid primary key default gen_random_uuid(),
  match_id integer not null references public.matches(id) on delete cascade,
  bookmaker_key text not null,
  bookmaker_name text not null,
  region_tag text not null default 'INTL',
  odd_home numeric(5,2) not null check (odd_home >= 1.01),
  odd_draw numeric(5,2) check (odd_draw is null or odd_draw = 0 or odd_draw >= 1.01),
  odd_away numeric(5,2) not null check (odd_away >= 1.01),
  updated_at timestamptz not null default now(),
  unique (match_id, bookmaker_key)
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
  status text not null default 'PENDING' check (status in ('PENDING','WON','LOST','CASHED_OUT')),
  currency text not null check (currency in ('CDF','USD')),
  stake_amount numeric(14,2) not null check (stake_amount > 0),
  combined_odds numeric(10,2) not null check (combined_odds >= 1.0),
  potential_gain numeric(14,2) not null check (potential_gain > 0),
  picks_summary jsonb not null default '[]'::jsonb,
  created_at timestamptz not null default now()
);

-- Migration sûre si bet_tickets existait déjà
alter table public.bet_tickets drop constraint if exists bet_tickets_status_check;
alter table public.bet_tickets
  add constraint bet_tickets_status_check
  check (status in ('PENDING','WON','LOST','CASHED_OUT'));

-- 4) Journal des opérations portefeuille (Mobile Money)
create table if not exists public.wallet_transactions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  tx_type text not null check (tx_type in ('DEPOSIT','WITHDRAW','BONUS','BET_SIMULATION','WIN_SIMULATION','CASH_OUT')),
  label text not null,
  amount numeric(14,2) not null check (amount > 0),
  currency text not null check (currency in ('CDF','USD')),
  created_at timestamptz not null default now()
);

-- Migration sûre si wallet_transactions existait déjà
alter table public.wallet_transactions drop constraint if exists wallet_transactions_tx_type_check;
alter table public.wallet_transactions
  add constraint wallet_transactions_tx_type_check
  check (tx_type in ('DEPOSIT','WITHDRAW','BONUS','BET_SIMULATION','WIN_SIMULATION','CASH_OUT'));

-- =============================================================================
-- Sécurité : Row Level Security (RLS) activé sur toutes les tables
-- =============================================================================
alter table public.matches enable row level security;
alter table public.bookmaker_odds enable row level security;
alter table public.profiles enable row level security;
alter table public.bet_tickets enable row level security;
alter table public.wallet_transactions enable row level security;

-- Matchs : lecture publique (anon + authenticated), aucune écriture client
drop policy if exists "matches_public_read" on public.matches;
create policy "matches_public_read"
  on public.matches for select
  to anon, authenticated
  using (true);

-- Cotes multi-bookmakers : lecture publique (anon + authenticated), écriture serveur
drop policy if exists "bookmaker_odds_public_read" on public.bookmaker_odds;
create policy "bookmaker_odds_public_read"
  on public.bookmaker_odds for select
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

-- Permet au propriétaire de régler / effectuer un Cash-out en mode démo
-- (En production argent réel, cette transition doit être faite par Edge Function / RPC.)
drop policy if exists "tickets_owner_update" on public.bet_tickets;
create policy "tickets_owner_update"
  on public.bet_tickets for update
  to authenticated
  using (auth.uid() = user_id)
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
-- Données initiales fictives mondiales (Europe, Amériques, Asie/Océanie, Afrique)
-- =============================================================================
insert into public.matches
  (id, sport, scope, region, country_label, league_name, home_team, away_team, home_initials, away_initials, kickoff_label, odd_home, odd_draw, odd_away, has_draw_market, is_match_of_the_day, is_live, live_score, live_minute)
values
  (1, 'FOOTBALL', 'NATIONAL', 'AFRICA', 'RD Congo', 'Linafoot (Fictif RDC)', 'Lubumbashi FC', 'Kinshasa United', 'LF', 'KU', '16:30', 1.85, 3.20, 4.10, true, true, true, '1 - 0', 58),
  (2, 'FOOTBALL', 'NATIONAL', 'AFRICA', 'RD Congo', 'Linafoot (Fictif RDC)', 'Étoile du Sud', 'AS du Nord', 'ÉS', 'AN', '19:00', 2.10, 3.05, 3.40, true, false, false, null, null),
  (3, 'BASKETBALL', 'NATIONAL', 'AFRICA', 'RD Congo', 'Ligue Basket RDC (Fictif)', 'Copper Stars', 'City Hoopers', 'CS', 'CH', '20:15', 1.72, null, 2.05, false, false, true, '48 - 44', 24),
  (4, 'FOOTBALL', 'NATIONAL', 'AFRICA', 'Afrique', 'Coupe d''Afrique (Fictif)', 'Casablanca Atlas', 'Dakar Lions', 'CA', 'DL', '21:00', 1.90, 3.15, 3.95, true, true, false, null, null),
  (101, 'FOOTBALL', 'INTERNATIONAL', 'EUROPE', 'Espagne / France', 'Coupe d''Europe (Fictif)', 'Madrid Royal', 'Paris Métropole', 'MR', 'PM', '21:00', 2.05, 3.30, 3.45, true, true, false, null, null),
  (102, 'FOOTBALL', 'INTERNATIONAL', 'EUROPE', 'Angleterre / Italie', 'Coupe d''Europe (Fictif)', 'London Blues', 'Milano Nero', 'LB', 'MN', '21:00', 1.95, 3.25, 3.80, true, false, true, '2 - 1', 71),
  (201, 'FOOTBALL', 'INTERNATIONAL', 'AMERICAS', 'Brésil', 'Brasileirão (Fictif)', 'Rio Flamengo FC', 'São Paulo Vert', 'RF', 'SP', '23:00', 1.88, 3.35, 3.90, true, true, false, null, null),
  (202, 'BASKETBALL', 'INTERNATIONAL', 'AMERICAS', 'États-Unis', 'NBA (Fictif)', 'LA Lakers Gold', 'Boston Clover', 'LA', 'BC', '02:00', 1.92, null, 1.92, false, false, false, null, null),
  (301, 'FOOTBALL', 'INTERNATIONAL', 'ASIA_OCEANIA', 'Japon', 'J1 League (Fictif)', 'Tokyo Bleu', 'Yokohama Ports', 'TB', 'YP', '11:00', 2.15, 3.20, 3.30, true, false, false, null, null),
  (302, 'FOOTBALL', 'INTERNATIONAL', 'ASIA_OCEANIA', 'Arabie saoudite', 'Saudi Pro League (Fictif)', 'Riyad Étoiles', 'Jeddah Tigres', 'RE', 'JT', '18:00', 1.78, 3.55, 4.20, true, false, false, null, null)
on conflict (id) do update set
  region = excluded.region,
  country_label = excluded.country_label,
  odd_home = excluded.odd_home,
  odd_draw = excluded.odd_draw,
  odd_away = excluded.odd_away,
  has_draw_market = excluded.has_draw_market,
  is_live = excluded.is_live,
  live_score = excluded.live_score,
  live_minute = excluded.live_minute,
  updated_at = now();
