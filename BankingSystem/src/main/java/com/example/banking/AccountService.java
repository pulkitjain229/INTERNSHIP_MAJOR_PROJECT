package com.example.banking;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AccountService {
    public Account createAccount(int userId, BigDecimal initialDeposit) throws SQLException {
        if (initialDeposit == null) {
            throw new IllegalArgumentException("Initial deposit is required.");
        }
        if (initialDeposit.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Initial deposit cannot be negative.");
        }

        String accountNumber = "AC" + System.currentTimeMillis();
        String sql = "INSERT INTO accounts(user_id, account_number, balance) VALUES (?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setInt(1, userId);
                statement.setString(2, accountNumber);
                statement.setBigDecimal(3, initialDeposit);
                statement.executeUpdate();

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        int accountId = keys.getInt(1);
                        addTransaction(connection, null, accountId, initialDeposit, "CREATE_ACCOUNT", "Account opened");
                        addAlert(connection, userId, "New account created: " + accountNumber);
                        connection.commit();
                        return new Account(accountId, accountNumber, initialDeposit);
                    }
                }

                connection.rollback();
                throw new SQLException("Account creation failed.");
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public List<Account> getAccounts(int userId) throws SQLException {
        String sql = "SELECT account_id, account_number, balance FROM accounts WHERE user_id = ?";
        List<Account> accounts = new ArrayList<Account>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            ResultSet result = statement.executeQuery();

            while (result.next()) {
                accounts.add(new Account(
                        result.getInt("account_id"),
                        result.getString("account_number"),
                        result.getBigDecimal("balance")
                ));
            }
        }

        return accounts;
    }

    public void deposit(int accountId, BigDecimal amount, int userId) throws SQLException {
        validateAmount(amount);
        String sql = "UPDATE accounts SET balance = balance + ? WHERE account_id = ? AND user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setBigDecimal(1, amount);
                statement.setInt(2, accountId);
                statement.setInt(3, userId);

                int rows = statement.executeUpdate();
                if (rows == 0) {
                    throw new IllegalArgumentException("Account not found.");
                }

                addTransaction(connection, null, accountId, amount, "DEPOSIT", "Money deposited");
                addAlert(connection, userId, "Deposit completed: " + amount);
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void transfer(int fromAccountId, String toAccountNumber, BigDecimal amount, int userId) throws SQLException {
        validateAmount(amount);

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                Account fromAccount = findAccountByIdForUser(connection, fromAccountId, userId);
                Account toAccount = findAccountByNumber(connection, toAccountNumber);

                if (fromAccount == null) {
                    throw new IllegalArgumentException("Sender account not found for this user.");
                }
                if (toAccount == null) {
                    throw new IllegalArgumentException("Receiver account not found.");
                }
                if (fromAccount.getAccountId() == toAccount.getAccountId()) {
                    throw new IllegalArgumentException("Cannot transfer money to the same account.");
                }
                if (fromAccount.getBalance().compareTo(amount) < 0) {
                    throw new IllegalArgumentException("Insufficient balance.");
                }

                updateBalance(connection, fromAccountId, amount.negate());
                updateBalance(connection, toAccount.getAccountId(), amount);
                addTransaction(connection, fromAccountId, toAccount.getAccountId(), amount, "TRANSFER", "Fund transfer");
                addAlert(connection, userId, "Transfer completed: " + amount + " to " + toAccountNumber);

                connection.commit();
            } catch (Exception e) {
                connection.rollback();
                if (e instanceof SQLException) {
                    throw (SQLException) e;
                }
                throw new IllegalArgumentException(e.getMessage());
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public String getTransactionHistory(int userId) throws SQLException {
        String sql = "SELECT t.transaction_type, t.amount, t.note, t.created_at, "
                + "fa.account_number AS from_number, ta.account_number AS to_number "
                + "FROM transactions t "
                + "LEFT JOIN accounts fa ON t.from_account_id = fa.account_id "
                + "LEFT JOIN accounts ta ON t.to_account_id = ta.account_id "
                + "WHERE fa.user_id = ? OR ta.user_id = ? "
                + "ORDER BY t.created_at DESC";

        StringBuilder text = new StringBuilder();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, userId);
            ResultSet result = statement.executeQuery();

            while (result.next()) {
                text.append(result.getTimestamp("created_at"));
                text.append(" | ");
                text.append(result.getString("transaction_type"));
                text.append(" | Amount: ");
                text.append(result.getBigDecimal("amount"));
                text.append(" | From: ");
                text.append(result.getString("from_number"));
                text.append(" | To: ");
                text.append(result.getString("to_number"));
                text.append(" | ");
                text.append(result.getString("note"));
                text.append("\n");
            }
        }

        if (text.length() == 0) {
            return "No transactions found.";
        }
        return text.toString();
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
    }

    private Account findAccountByIdForUser(Connection connection, int accountId, int userId) throws SQLException {
        String sql = "SELECT account_id, account_number, balance FROM accounts WHERE account_id = ? AND user_id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, accountId);
            statement.setInt(2, userId);
            ResultSet result = statement.executeQuery();

            if (result.next()) {
                return new Account(
                        result.getInt("account_id"),
                        result.getString("account_number"),
                        result.getBigDecimal("balance")
                );
            }
        }
        return null;
    }

    private Account findAccountByNumber(Connection connection, String accountNumber) throws SQLException {
        String sql = "SELECT account_id, account_number, balance FROM accounts WHERE account_number = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, accountNumber);
            ResultSet result = statement.executeQuery();

            if (result.next()) {
                return new Account(
                        result.getInt("account_id"),
                        result.getString("account_number"),
                        result.getBigDecimal("balance")
                );
            }
        }
        return null;
    }

    private void updateBalance(Connection connection, int accountId, BigDecimal amount) throws SQLException {
        String sql = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, amount);
            statement.setInt(2, accountId);
            statement.executeUpdate();
        }
    }

    private void addTransaction(Integer fromAccountId, Integer toAccountId, BigDecimal amount,
                                String type, String note) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            addTransaction(connection, fromAccountId, toAccountId, amount, type, note);
        }
    }

    private void addTransaction(Connection connection, Integer fromAccountId, Integer toAccountId,
                                BigDecimal amount, String type, String note) throws SQLException {
        String sql = "INSERT INTO transactions(from_account_id, to_account_id, amount, transaction_type, note) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            if (fromAccountId == null) {
                statement.setNull(1, java.sql.Types.INTEGER);
            } else {
                statement.setInt(1, fromAccountId);
            }

            if (toAccountId == null) {
                statement.setNull(2, java.sql.Types.INTEGER);
            } else {
                statement.setInt(2, toAccountId);
            }

            statement.setBigDecimal(3, amount);
            statement.setString(4, type);
            statement.setString(5, note);
            statement.executeUpdate();
        }
    }

    private void addAlert(Connection connection, int userId, String message) throws SQLException {
        String sql = "INSERT INTO alerts(user_id, message) VALUES (?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, message);
            statement.executeUpdate();
        }
    }
}
