-- V3 — Preserva o histórico das compras:
--   * guarda o nome do produto no momento da compra;
--   * permite excluir um produto sem apagar a compra (product_id vira NULL).

alter table purchases add column product_name varchar(100);

update purchases p
set product_name = pr.name
from products pr
where p.product_id = pr.id;

update purchases
set product_name = 'Produto removido'
where product_name is null;

alter table purchases alter column product_name set not null;

alter table purchases alter column product_id drop not null;

alter table purchases drop constraint fk_purchases_product;
alter table purchases add constraint fk_purchases_product
    foreign key (product_id) references products (id) on delete set null;
