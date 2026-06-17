package com.example.banking;

import java.math.BigDecimal;

public class Account {
    private int accountId;
    private String accountNumber;
    private BigDecimal balance;

    public Account(int accountId, String accountNumber, BigDecimal balance) {
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.balance = balance;
    }

    public int getAccountId() {
        return accountId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public String toString() {
        return accountNumber + " | Balance: " + balance;
    }
}
