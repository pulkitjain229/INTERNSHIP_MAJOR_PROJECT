package com.example.banking;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class BankingApp extends JFrame {
    private CardLayout cardLayout = new CardLayout();
    private JPanel mainPanel = new JPanel(cardLayout);

    private UserService userService = new UserService();
    private AccountService accountService = new AccountService();
    private AlertService alertService = new AlertService();
    private OtpService otpService = new OtpService();

    private JComboBox<Account> accountBox = new JComboBox<Account>();
    private JTextArea outputArea = new JTextArea();

    public BankingApp() {
        setTitle("Banking Management System");
        setSize(760, 520);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        mainPanel.add(createLoginPanel(), "login");
        mainPanel.add(createRegisterPanel(), "register");
        mainPanel.add(createDashboardPanel(), "dashboard");

        add(mainPanel);
        cardLayout.show(mainPanel, "login");
    }

    private JPanel createLoginPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JPanel form = new JPanel(new GridLayout(4, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(80, 140, 80, 140));

        JTextField emailField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JButton loginButton = new JButton("Login");
        JButton registerButton = new JButton("Create New User");

        form.add(new JLabel("Email"));
        form.add(emailField);
        form.add(new JLabel("Password"));
        form.add(passwordField);
        form.add(loginButton);
        form.add(registerButton);

        loginButton.addActionListener(event -> {
            try {
                User user = userService.login(emailField.getText(), new String(passwordField.getPassword()));
                Session.login(user);
                refreshAccounts();
                outputArea.setText("Welcome, " + user.getFullName());
                cardLayout.show(mainPanel, "dashboard");
            } catch (Exception e) {
                showError(e);
            }
        });

        registerButton.addActionListener(event -> cardLayout.show(mainPanel, "register"));
        panel.add(form, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createRegisterPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(70, 140, 70, 140));

        JTextField nameField = new JTextField();
        JTextField emailField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JButton saveButton = new JButton("Register");
        JButton backButton = new JButton("Back To Login");

        form.add(new JLabel("Full Name"));
        form.add(nameField);
        form.add(new JLabel("Email"));
        form.add(emailField);
        form.add(new JLabel("Password"));
        form.add(passwordField);
        form.add(saveButton);
        form.add(backButton);

        saveButton.addActionListener(event -> {
            try {
                User user = userService.register(
                        nameField.getText(),
                        emailField.getText(),
                        new String(passwordField.getPassword())
                );
                Session.login(user);
                refreshAccounts();
                outputArea.setText("Registration successful. Welcome, " + user.getFullName());
                cardLayout.show(mainPanel, "dashboard");
            } catch (Exception e) {
                showError(e);
            }
        });

        backButton.addActionListener(event -> cardLayout.show(mainPanel, "login"));
        panel.add(form, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createDashboardPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JPanel topPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        JPanel buttonPanel = new JPanel(new GridLayout(2, 4, 8, 8));

        JButton createAccountButton = new JButton("Create Account");
        JButton depositButton = new JButton("Deposit");
        JButton transferButton = new JButton("Transfer");
        JButton historyButton = new JButton("Transactions");
        JButton alertsButton = new JButton("Alerts");
        JButton refreshButton = new JButton("Refresh");
        JButton logoutButton = new JButton("Logout");

        buttonPanel.add(createAccountButton);
        buttonPanel.add(depositButton);
        buttonPanel.add(transferButton);
        buttonPanel.add(historyButton);
        buttonPanel.add(alertsButton);
        buttonPanel.add(refreshButton);
        buttonPanel.add(logoutButton);

        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        topPanel.add(accountBox);
        topPanel.add(buttonPanel);

        outputArea.setEditable(false);
        outputArea.setLineWrap(true);

        createAccountButton.addActionListener(event -> createAccount());
        depositButton.addActionListener(event -> depositMoney());
        transferButton.addActionListener(event -> transferMoney());
        historyButton.addActionListener(event -> showTransactions());
        alertsButton.addActionListener(event -> showAlerts());
        refreshButton.addActionListener(event -> refreshAccounts());
        logoutButton.addActionListener(event -> logout());

        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(new JScrollPane(outputArea), BorderLayout.CENTER);
        return panel;
    }

    private void createAccount() {
        try {
            BigDecimal amount = readAmount(JOptionPane.showInputDialog(this, "Initial deposit amount"));
            Account account = accountService.createAccount(Session.getCurrentUser().getUserId(), amount);
            refreshAccounts();
            outputArea.setText("Account created successfully:\n" + account);
        } catch (Exception e) {
            showError(e);
        }
    }

    private void depositMoney() {
        try {
            Account account = getSelectedAccount();
            BigDecimal amount = readAmount(JOptionPane.showInputDialog(this, "Deposit amount"));
            accountService.deposit(account.getAccountId(), amount, Session.getCurrentUser().getUserId());
            refreshAccounts();
            outputArea.setText("Deposit successful.");
        } catch (Exception e) {
            showError(e);
        }
    }

    private void transferMoney() {
        try {
            Account fromAccount = getSelectedAccount();
            String receiver = JOptionPane.showInputDialog(this, "Receiver account number");
            BigDecimal amount = readAmount(JOptionPane.showInputDialog(this, "Transfer amount"));

            String otp = otpService.generateOtp();
            JOptionPane.showMessageDialog(this, "Demo OTP: " + otp);
            String enteredOtp = JOptionPane.showInputDialog(this, "Enter OTP");

            if (!otpService.verifyOtp(enteredOtp)) {
                throw new IllegalArgumentException("Invalid OTP.");
            }

            accountService.transfer(fromAccount.getAccountId(), receiver, amount, Session.getCurrentUser().getUserId());
            refreshAccounts();
            outputArea.setText("Transfer successful.");
        } catch (Exception e) {
            showError(e);
        }
    }

    private void showTransactions() {
        try {
            outputArea.setText(accountService.getTransactionHistory(Session.getCurrentUser().getUserId()));
        } catch (Exception e) {
            showError(e);
        }
    }

    private void showAlerts() {
        try {
            outputArea.setText(alertService.getAlerts(Session.getCurrentUser().getUserId()));
        } catch (Exception e) {
            showError(e);
        }
    }

    private void refreshAccounts() {
        try {
            if (!Session.isLoggedIn()) {
                return;
            }

            List<Account> accounts = accountService.getAccounts(Session.getCurrentUser().getUserId());
            DefaultComboBoxModel<Account> model = new DefaultComboBoxModel<Account>();

            for (Account account : accounts) {
                model.addElement(account);
            }

            accountBox.setModel(model);
        } catch (SQLException e) {
            showError(e);
        }
    }

    private void logout() {
        Session.logout();
        accountBox.setModel(new DefaultComboBoxModel<Account>());
        outputArea.setText("");
        cardLayout.show(mainPanel, "login");
    }

    private Account getSelectedAccount() {
        Account account = (Account) accountBox.getSelectedItem();
        if (account == null) {
            throw new IllegalArgumentException("Please create or select an account first.");
        }
        return account;
    }

    private BigDecimal readAmount(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Amount is required.");
        }
        BigDecimal amount = new BigDecimal(text.trim());
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        return amount;
    }

    private void showError(Exception e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            BankingApp app = new BankingApp();
            app.setVisible(true);
        });
    }
}
