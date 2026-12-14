-- V5 — Data de criação e controle de concorrência otimista no cliente.
-- created_at é necessário para relatórios por período; version para o PATCH de status.

alter table clients add column created_at timestamptz not null default now();
alter table clients add column version bigint not null default 0;

-- Índice composto cobre filtros por dono + período (o índice simples de owner fica redundante).
drop index if exists idx_clients_owner_id;
create index idx_clients_owner_created_at on clients (owner_id, created_at);
