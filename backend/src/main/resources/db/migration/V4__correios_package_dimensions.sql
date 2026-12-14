-- V4 — Dados de pacote dos Correios que existiam no legado e estavam faltando no novo modelo.

alter table clients add column package_height numeric(12, 2);
alter table clients add column package_length numeric(12, 2);
alter table clients add column package_width numeric(12, 2);
alter table clients add column package_weight numeric(12, 2);
