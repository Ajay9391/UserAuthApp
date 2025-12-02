package com.example.auth;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;

public class UserAuthGUI extends JFrame {
    private JTextField regUsername, logUsername;
    private JPasswordField regPassword, logPassword;
    private JButton btnRegister, btnLogin;

    public UserAuthGUI() {
        setTitle("User Authentication");
        setSize(420, 280);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabbedPane = new JTabbedPane();

        // ----- Registration Panel -----
        JPanel regPanel = new JPanel();
        regPanel.setLayout(null);

        JLabel lblRegUsername = new JLabel("Username:");
        lblRegUsername.setBounds(30, 30, 80, 25);
        regPanel.add(lblRegUsername);

        regUsername = new JTextField();
        regUsername.setBounds(120, 30, 220, 25);
        regPanel.add(regUsername);

        JLabel lblRegPassword = new JLabel("Password:");
        lblRegPassword.setBounds(30, 70, 80, 25);
        regPanel.add(lblRegPassword);

        regPassword = new JPasswordField();
        regPassword.setBounds(120, 70, 220, 25);
        regPanel.add(regPassword);

        btnRegister = new JButton("Register");
        btnRegister.setBounds(140, 120, 110, 28);
        regPanel.add(btnRegister);

        btnRegister.addActionListener(e -> registerUser());

        tabbedPane.add("Register", regPanel);

        // ----- Login Panel -----
        JPanel logPanel = new JPanel();
        logPanel.setLayout(null);

        JLabel lblLogUsername = new JLabel("Username:");
        lblLogUsername.setBounds(30, 30, 80, 25);
        logPanel.add(lblLogUsername);

        logUsername = new JTextField();
        logUsername.setBounds(120, 30, 220, 25);
        logPanel.add(logUsername);

        JLabel lblLogPassword = new JLabel("Password:");
        lblLogPassword.setBounds(30, 70, 80, 25);
        logPanel.add(lblLogPassword);

        logPassword = new JPasswordField();
        logPassword.setBounds(120, 70, 220, 25);
        logPanel.add(logPassword);

        btnLogin = new JButton("Login");
        btnLogin.setBounds(140, 120, 110, 28);
        logPanel.add(btnLogin);

        btnLogin.addActionListener(e -> {
            try {
                loginUser();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            }
        });

        tabbedPane.add("Login", logPanel);

        add(tabbedPane);
        setVisible(true);
    }

    // ----- Registration Method -----
    private void registerUser() {
        String username = regUsername.getText().trim();
        String password = String.valueOf(regPassword.getPassword()).trim();

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill all fields!");
            return;
        }

        try {
            long id = UserDAO.createUser(username, password);
            if (id != -1) {
                JOptionPane.showMessageDialog(this, "Registration successful! You may now log in.");
                regUsername.setText("");
                regPassword.setText("");
            } else {
                JOptionPane.showMessageDialog(this, "Registration failed. Try a different username.");
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error during registration: " + ex.getMessage());
        }
    }

    // ----- Login Method (opens ParkingGUI on success) -----
    private void loginUser() throws SQLException {
        String username = logUsername.getText().trim();
        String password = String.valueOf(logPassword.getPassword()).trim();

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill all fields!");
            return;
        }

        String sql = "SELECT id FROM users WHERE username = ? AND password = ?";

        try (var con = DBConnection.getConnection();
             var ps = con.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, password);

            try (var rs = ps.executeQuery()) {
                if (rs.next()) {
                    // Login success -> open ParkingGUI
                    JOptionPane.showMessageDialog(this, "Login successful! Opening Parking System...");
                    SwingUtilities.invokeLater(() -> {
                        try {
                            new ParkingGUI(username);
                        } catch (SQLException ex) {
                            JOptionPane.showMessageDialog(null, "Cannot open Parking GUI: " + ex.getMessage());
                        }
                    });
                    // optional: clear fields and/or close auth window
                    logUsername.setText("");
                    logPassword.setText("");
                    // dispose(); // uncomment if you want the auth window to close after login
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid username or password!");
                }
            }
        } catch (SQLException ex) {
            throw ex; // handled by caller
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(UserAuthGUI::new);
    }
}
