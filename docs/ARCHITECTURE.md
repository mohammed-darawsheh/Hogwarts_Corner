# Architecture

Hogwarts Corner is a desktop application built with a straightforward layered structure.

```text
JavaFX FXML + CSS
        |
        v
JavaFX Controllers
        |
        v
JDBC / DBConnection
        |
        v
PostgreSQL (gift_shop schema)

Controllers -> JasperReports -> Printable operational reports/invoices
```

## Source layout

- `src/main/java/.../controller` — JavaFX screen and workflow controllers.
- `src/main/java/.../model` — table/view models used by the UI.
- `src/main/java/.../report` — JasperReports viewers.
- `src/main/java/.../security` — BCrypt password hashing and verification.
- `src/main/resources/.../views` — FXML layouts.
- `src/main/resources/.../css` — JavaFX styling.
- `src/main/resources/.../images` — application branding and UI assets.
- `src/main/resources/.../reports` — JRXML report templates.
- `database/schema.sql` — source-controlled PostgreSQL schema only.

## Access model

The login flow validates the user's password hash and active state, then routes the user to a role-specific main screen. Section Manager queries are scoped to the manager's assigned section, while General Manager screens provide store-wide access.
