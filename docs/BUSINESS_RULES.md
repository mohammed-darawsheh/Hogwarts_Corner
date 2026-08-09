# Business Rules

Hogwarts Corner is a gift shop management system that organizes staff, sections, items, suppliers, customers, sales, and inventory movements.

## Staff and roles

- Every staff member has a unique staff ID, username, email address, and phone number.
- Staff members have exactly one role: **General Manager**, **Section Manager**, or **Cashier**.
- Only active staff members may log in.
- Passwords are stored as BCrypt hashes, not plain text.
- The General Manager has the broadest system permissions.

## Cashiers

- Every cashier has a shift type.
- Only cashiers process sales.
- Cashiers can register customers and apply loyalty-point redemption during a sale.

## Section managers and sections

- A Section Manager may manage at most one section and may temporarily have no assigned section.
- Each section has a unique ID, name, and 3-letter code.
- Each section is managed by at most one Section Manager.
- Section Managers can work with items, sales, inventory transactions, and reports for their assigned section.

## Items and suppliers

- Every item has a unique ID and SKU in the `HGC-YY-XXX` format used by the application.
- Stock quantity cannot be negative.
- Selling price must be greater than or equal to cost price.
- Active items must belong to a section.
- An item may have at most one current supplier.
- Suppliers have unique IDs, 4-letter codes, email addresses, and phone numbers.

## Customers and loyalty

- Customer accounts are optional for sales.
- Registered customers have a unique customer ID and phone number.
- Registered customers earn loyalty points from completed purchases.
- Loyalty redemption follows the project rule: **1 ILS spent = 1 point** and **100 points = 5 ILS discount**.

## Sales

- Every sale is processed by exactly one cashier.
- A sale may be associated with at most one registered customer.
- A sale contains one or more sale-item lines.
- Only active items with available stock can be sold.
- Completing a sale decreases item stock.
- Sale-item records preserve item name, quantity, and unit price at the time of sale.

## Inventory transactions

- Inventory transactions record stock-in and stock-out operations.
- Each transaction is associated with one item and one staff member.
- Quantity changes must be positive values; the transaction type determines whether stock increases or decreases.
