# Banking Management System

This is a simple Java Swing banking project with MySQL storage.

## Features

- User registration and login
- Secure password hashing using PBKDF2
- Basic session management after login
- Account creation with an initial deposit
- Deposit money
- Transfer money between accounts
- OTP verification before transfer
- Transaction history
- Alerts after important actions
- Input validation and exception handling

## Run

1. Run `database/schema.sql` in MySQL.
2. Update MySQL username/password in `DatabaseConnection.java` if needed.
3. Run:

```bash
mvn clean compile exec:java
```
