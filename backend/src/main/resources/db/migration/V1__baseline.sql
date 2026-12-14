-- V1 — Baseline do schema do Mais Papel
-- Espelha as entidades JPA atuais: User, Product, Client, Purchase e Address (@Embeddable).
-- A partir daqui, toda alteração de schema é uma nova migration versionada.

create table users (
    id uuid primary key,
    email varchar(255) not null,
    password varchar(255) not null,
    role varchar(255) not null,
    constraint uk_users_email unique (email),
    constraint chk_users_role check (role in ('USER', 'ADMIN'))
);

create table products (
    id uuid primary key,
    name varchar(100) not null,
    price numeric(12, 2) not null
);

create table clients (
    id uuid primary key,
    name varchar(255) not null,
    phone varchar(20) not null,
    shipping_method varchar(255) not null,
    street varchar(255),
    number varchar(255),
    complement varchar(255),
    neighborhood varchar(255),
    city varchar(255),
    state varchar(255),
    cep varchar(255),
    shipping_cost numeric(12, 2),
    delivery_day varchar(255),
    delivery_date date,
    payment_received boolean not null default false,
    product_ready boolean not null default false,
    label_generated boolean not null default false,
    product_posted boolean not null default false,
    tracking_finalized boolean not null default false,
    constraint chk_clients_shipping_method check (shipping_method in ('BETEL', 'CORREIOS', 'TATUI'))
);

create table purchases (
    id uuid primary key,
    client_id uuid not null,
    product_id uuid not null,
    unit_price numeric(12, 2) not null,
    quantity integer not null,
    observations varchar(500),
    constraint fk_purchases_client foreign key (client_id) references clients (id) on delete cascade,
    constraint fk_purchases_product foreign key (product_id) references products (id),
    constraint chk_purchases_quantity check (quantity > 0)
);

create index idx_purchases_client_id on purchases (client_id);
create index idx_purchases_product_id on purchases (product_id);
