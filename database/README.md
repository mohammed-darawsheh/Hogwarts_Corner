# Database

`schema.sql` contains the PostgreSQL schema required by the application.

The repository intentionally does **not** contain database accounts, production data, customer/staff records, connection passwords, or password hashes from a live database.

## Setup

1. Create an empty PostgreSQL database, for example `gift_shop_db`.
2. Run `database/schema.sql` against that database.
3. Set `DB_URL`, `DB_USER`, and `DB_PASSWORD` in the environment before starting the application.

The application uses the `gift_shop` schema explicitly in its SQL queries.
