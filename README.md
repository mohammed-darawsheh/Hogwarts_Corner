<p align="center">
  <img src="src/main/resources/com/example/hogwartscorner/images/goldLogo.png" alt="Hogwarts Corner logo" width="180">
</p>

<h1 align="center">Hogwarts Corner</h1>

<p align="center">
  A JavaFX desktop gift shop management system with role-based workflows, PostgreSQL persistence, inventory tracking, sales processing, customer loyalty, dashboards, and JasperReports reporting.
</p>

## Overview

Hogwarts Corner manages the daily operations of a gift shop through three role-specific workspaces:

| Role | Main capabilities |
|---|---|
| **General Manager** | Store-wide dashboards, staff, sections, items, suppliers, customers, sales, inventory transactions, and management reports |
| **Section Manager** | Section-scoped dashboard, items, sales, inventory movements, and section reports |
| **Cashier** | Cashier dashboard, customer management, sale processing, loyalty redemption, and invoice generation |

The application uses PostgreSQL for persistence, JDBC for database access, JavaFX/FXML for the desktop interface, BCrypt for password hashing, and JasperReports for printable reports.

## Key Features

- Role-based login and navigation.
- Active/inactive staff account enforcement.
- BCrypt password hashing and password reset workflow.
- Item, supplier, section, staff, and customer management.
- Low-stock and out-of-stock indicators.
- Section-aware inventory controls.
- Cash/card sale processing and stock deduction.
- Optional customer association with loyalty points and redemption.
- Sales and inventory history.
- General Manager, Section Manager, and Cashier dashboards.
- JasperReports invoices and operational reports.
- Database credentials loaded from environment variables rather than source code.

## Tech Stack

- **Java 21**
- **JavaFX 21**
- **Maven**
- **PostgreSQL**
- **JDBC**
- **JasperReports 7**
- **BCrypt / jBCrypt**
- **FXML + CSS**

## Project Structure

```text
Hogwarts-Corner/
├── .github/                 # CI and dependency update configuration
├── database/                # Safe PostgreSQL schema (DDL only)
├── docs/                    # Architecture and business rules
├── scripts/                 # Pre-publish security check
├── src/main/java/           # Java application source
├── src/main/resources/      # FXML, CSS, images, and JRXML templates
├── .env.example             # Environment variable template (no secrets)
├── pom.xml                  # Maven configuration
├── mvnw / mvnw.cmd          # Maven Wrapper
└── README.md
```

## Getting Started

### 1. Prerequisites

Install:

- JDK 21
- PostgreSQL
- Git

Maven does not need to be installed separately because the repository includes the Maven Wrapper.

### 2. Create the database

Create an empty PostgreSQL database, for example:

```text
gift_shop_db
```

Run:

```text
database/schema.sql
```

The script creates the `gift_shop` schema and the tables/types used by the application. It intentionally contains **no production data, staff accounts, customer records, or passwords**.

### 3. Configure database access

The application expects the following environment variables:

```text
DB_URL=jdbc:postgresql://localhost:5432/gift_shop_db
DB_USER=your_database_user
DB_PASSWORD=your_database_password
```

`.env.example` is documentation only; Java does not automatically load it. Add these variables to your shell or IDE run configuration.

**PowerShell example:**

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/gift_shop_db"
$env:DB_USER="postgres"
$env:DB_PASSWORD="your-password"
.\mvnw.cmd clean javafx:run
```

**Linux/macOS example:**

```bash
export DB_URL="jdbc:postgresql://localhost:5432/gift_shop_db"
export DB_USER="postgres"
export DB_PASSWORD="your-password"
./mvnw clean javafx:run
```

### 4. Create the first staff account

The public schema file does not include a default administrator because committing reusable credentials is unsafe. Create the initial `general_manager` record in your own database using a BCrypt password hash generated in a trusted local environment.

## Reports

The application includes JRXML templates for:

- Sale invoice
- Store health report
- Staff management report
- Section inventory report
- Section performance report
- Section sales report

Templates are stored under `src/main/resources/com/example/hogwartscorner/reports/`.

## Security

No real database credentials are committed to this repository. `DBConnection` reads runtime credentials from environment variables. The repository also ignores common key, certificate, `.env`, IDE, build, and generated-report files.

Before publishing changes, run:

```bash
python scripts/pre_publish_check.py
```

See [SECURITY.md](SECURITY.md) for additional guidance.

## Documentation

- [Business Rules](docs/BUSINESS_RULES.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Database Setup](database/README.md)

## Academic / Fan Project Notice

This project was developed for educational and portfolio purposes. "Hogwarts" and related Wizarding World names or visual references belong to their respective rights holders. This repository is not affiliated with or endorsed by Warner Bros. Discovery or the Wizarding World franchise.
