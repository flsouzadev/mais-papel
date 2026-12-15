-- V6 — Refresh tokens opacos para sessões de longa duração.
-- Apenas o hash SHA-256 é armazenado; o valor bruto vai no cookie httpOnly.

create table refresh_tokens (
    id uuid primary key,
    user_id uuid not null,
    token_hash varchar(64) not null,
    expires_at timestamptz not null,
    revoked_at timestamptz,
    created_at timestamptz not null default now(),
    constraint uk_refresh_tokens_token_hash unique (token_hash),
    constraint fk_refresh_tokens_user foreign key (user_id) references users (id) on delete cascade
);

create index idx_refresh_tokens_user_id on refresh_tokens (user_id);
