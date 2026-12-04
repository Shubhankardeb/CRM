import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.*;

public class CRMLoginInterface extends JFrame {

    public CRMLoginInterface() {
        setTitle("MY CRM - Login");
        setSize(350, 350);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); 
        setResizable(false);

        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 10, 10, 10); 

        JLabel titleLabel = new JLabel("MY CRM", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 26));
        titleLabel.setForeground(new Color(41, 128, 185)); 
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 10, 20, 10);
        mainPanel.add(titleLabel, gbc);

        gbc.gridwidth = 1; gbc.gridy = 1; gbc.insets = new Insets(5, 10, 5, 10);
        mainPanel.add(new JLabel("Username:"), gbc);

        gbc.gridx = 1;
        JTextField userField = new JTextField(15);
        mainPanel.add(userField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        mainPanel.add(new JLabel("Password:"), gbc);

        gbc.gridx = 1;
        JPasswordField passField = new JPasswordField(15);
        mainPanel.add(passField, gbc);

        JPanel actionButtonPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        actionButtonPanel.setBackground(Color.WHITE);
        
        JButton loginBtn = new JButton("Login");
        loginBtn.setBackground(new Color(46, 204, 113));
        loginBtn.setForeground(Color.WHITE);
        loginBtn.setFocusPainted(false);
        
        // --- MYSQL AUTHENTICATION LOGIC ---
        loginBtn.addActionListener(e -> {
            String username = userField.getText().trim();
            String password = new String(passField.getPassword());

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter both username and password.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement("SELECT * FROM users WHERE username = ? AND password = ?")) {
                
                stmt.setString(1, username);
                stmt.setString(2, password);
                
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    // Credentials matched a row in the database
                    CRMDashboard dashboard = new CRMDashboard();
                    dashboard.setVisible(true);
                    this.dispose();
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid Username or Password.", "Authentication Failed", JOptionPane.ERROR_MESSAGE);
                }

            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Database Connection Error:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        // ----------------------------------

        JButton signInBtn = new JButton("Sign Up"); 
        signInBtn.setBackground(new Color(52, 152, 219));
        signInBtn.setForeground(Color.WHITE);
        signInBtn.setFocusPainted(false);
        signInBtn.addActionListener(e -> {
            String username = userField.getText().trim();
            String password = new String(passField.getPassword());

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Enter a username and password above to sign up.", "Sign Up", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            String email = JOptionPane.showInputDialog(this, "Enter your email address:", "Sign Up", JOptionPane.PLAIN_MESSAGE);
            if (email == null) {
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement("INSERT INTO users (username, password, email) VALUES (?, ?, ?)")) {
                stmt.setString(1, username);
                stmt.setString(2, password);
                stmt.setString(3, email.trim());
                stmt.executeUpdate();
                JOptionPane.showMessageDialog(this, "Account created! You can now log in.", "Sign Up Successful", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Could not create account:\n" + ex.getMessage(), "Sign Up Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        actionButtonPanel.add(loginBtn);
        actionButtonPanel.add(signInBtn);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        gbc.insets = new Insets(15, 10, 5, 10); 
        mainPanel.add(actionButtonPanel, gbc);

        JButton googleBtn = new JButton("Login with Google");
        googleBtn.setBackground(new Color(219, 68, 55)); 
        googleBtn.setForeground(Color.WHITE);
        googleBtn.setFont(new Font("Arial", Font.BOLD, 12));
        googleBtn.setFocusPainted(false);

        gbc.gridy = 4; gbc.insets = new Insets(5, 10, 20, 10); 
        mainPanel.add(googleBtn, gbc);

        add(mainPanel);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            CRMLoginInterface loginUI = new CRMLoginInterface();
            loginUI.setVisible(true);
        });
    }
}