-- V2 — Multi-tenant: cada produto e cliente pertence a um usuário.
--
-- Pré-produção: as tabelas estavam vazias. Em um banco com dados, atribua um dono
-- antes do NOT NULL, por exemplo:
--   update products set owner_id = '<uuid-do-usuario>' where owner_id is null;
--   update clients  set owner_id = '<uuid-do-usuario>' where owner_id is null;

alter table products add column owner_id uuid;
alter table clients add column owner_id uuid;

alter table products alter column owner_id set not null;
alter table clients alter column owner_id set not null;

alter table products add constraint fk_products_owner
    foreign key (owner_id) references users (id);
alter table clients add constraint fk_clients_owner
    foreign key (owner_id) references users (id);

create index idx_products_owner_id on products (owner_id);
create index idx_clients_owner_id on clients (owner_id);
