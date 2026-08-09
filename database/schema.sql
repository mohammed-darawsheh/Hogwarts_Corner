-- Hogwarts Corner - PostgreSQL schema
-- Safe for source control: schema definitions only, no database users or seed data.
-- Run this script against a fresh database.

BEGIN;

CREATE SCHEMA IF NOT EXISTS gift_shop;
SET search_path TO gift_shop, public;

create type staff_role as enum ('general_manager','cashier','section_manager');
create type active_state as enum ('ACTIVE','INACTIVE');

create table staff_member (

staff_id serial primary key,
first_name varchar(50) not null,
last_name varchar(50) not null,
phone_number varchar(20) unique not null,
email varchar(100) unique not null,
username varchar(50) unique not null,
password_hash varchar (255) not null,
staff_role staff_role not null,
staff_state active_state not null default 'ACTIVE',
Hire_Date Date not null default current_date,
salary numeric(10,2) not null constraint check_salary check (salary >= 1880 and salary <= 15000)

);

create type shift as enum ('Rotating full-time','fixed part-time','fixed split-shift');

create table cashier (

cashier_id integer primary key,
staff_id integer unique not null ,
shift_type shift not null,

foreign key(staff_id) references staff_member(staff_id),
constraint check_id check (cashier_id=staff_id)

);

create table section_manager (

manager_id integer primary key ,
staff_id integer unique not null ,
office_phone_number varchar(20) unique not null,

foreign key(staff_id) references staff_member(staff_id),
constraint check_id check ( manager_id=staff_id)

);

create table "section" (

section_id serial primary key,
code char(3) unique not null,
name varchar(50) not null,

constraint check_code check (code ~'^[A-Z]{3}$')

);

create table "manager-section" (

section_id integer unique not null,
manager_id integer unique not null ,

foreign key(section_id)  references "section"(section_id) on delete cascade,
foreign key(manager_id) references section_manager(manager_id),
constraint pk primary key (section_id,manager_id)

);

create table item (

item_id serial primary key,
SKU char(9) unique not null,
name varchar(50) not null,
item_state active_state not null default 'ACTIVE',
stock_quantity integer not null constraint quantity_check check(stock_quantity>=0),
low_stock_threshold integer not null default 0 constraint threshold_check check (low_stock_threshold>=0),
cost_price  numeric(9,2) not null constraint cost_price_check check (cost_price>=0),
selling_price numeric(9,2) not null constraint selling_price_check check (selling_price >= cost_price)

);

create type payment as enum ('cash','card');

create table sale (

sale_id serial primary key,
sale_date date not null default current_date,
sale_time time not null default current_time,
redeemed_points integer not null default 0,
payment_method payment not null,
cashier_id integer not null ,

foreign key(cashier_id) references cashier(cashier_id)

);

create table customer (

customer_id serial primary key,
first_name varchar(50) not null,
last_name varchar(50) not null,
phone_number varchar(20) unique not null,
loyalty_points_balance integer not null default 0

);

create table "customer-sale" (

customer_id integer not null ,
sale_id integer unique not null,

foreign key(customer_id) references customer(customer_id),
foreign key(sale_id)  references sale(sale_id),
primary key (customer_id,sale_id)

);

create table sale_item (

sale_id integer not null ,
line_number integer not null,
item_name varchar(50) not null,
unit_price numeric(9,2) not null,
quantity integer not null constraint quantity_check check (quantity > 0),
item_id integer not null,

foreign key(sale_id) references sale(sale_id),
foreign key(item_id)  references item(item_id),
primary key (sale_id,line_number)

);

create type transaction_type as enum ('Stock in','Stock out');

create table inventory_transaction (

transaction_id serial primary key,
transaction_date date not null default current_date,
transaction_time time not null default current_time,
note varchar(200),
quantity_changed integer not null constraint quantity_check check ( quantity_changed > 0),
staff_id integer not null ,
"type" transaction_type not null,
item_id integer not null ,

foreign key(staff_id) references staff_member(staff_id),
foreign key(item_id) references item(item_id)

);

create table supplier (

supplier_id serial primary key ,
code char(4) unique not null,
name varchar(50) not null,
email varchar(100) unique not null,
phone_number varchar(20) unique not null,

constraint check_code check (code~'^[A-Z]{4}$')

);

create table "item-supplier" (

supplier_id integer not null ,
item_id integer unique not null ,

foreign key(supplier_id) references supplier(supplier_id) on delete cascade,
foreign key(item_id) references item(item_id),
primary key (supplier_id,item_id)

);

create table "section-item" (

section_id integer not null,
item_id integer unique not null ,

primary key (section_id,item_id),
foreign key(section_id)  references "section"(section_id) on delete cascade,
foreign key(item_id) references item(item_id)

);

COMMIT;
