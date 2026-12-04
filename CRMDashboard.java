import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class CRMDashboard extends JFrame {

    private JPanel mainContent;
    private CardLayout cardLayout;
    private List<JButton> sidebarButtons;
    
    // Theme Colors based on your dark sidebar image
    private final Color SIDEBAR_BG = new Color(20, 20, 25);
    private final Color BUTTON_DEFAULT = new Color(20, 20, 25);
    private final Color BUTTON_HOVER = new Color(45, 45, 55);
    private final Color BUTTON_ACTIVE = new Color(70, 70, 90); // Highlighted state
    private final Color TEXT_DEFAULT = new Color(200, 200, 200);
    private final Color TEXT_ACTIVE = Color.WHITE;

    public CRMDashboard() {
        setTitle("MY CRM - Dashboard");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        sidebarButtons = new ArrayList<>();

        // --- SIDEBAR (Left Panel) ---
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(220, getHeight()));

        JLabel brandLabel = new JLabel("MY CRM");
        brandLabel.setFont(new Font("Arial", Font.BOLD, 22));
        brandLabel.setForeground(Color.WHITE);
        brandLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        brandLabel.setBorder(new EmptyBorder(30, 0, 40, 0));
        sidebar.add(brandLabel);

        // --- MAIN CONTENT AREA (CardLayout) ---
        cardLayout = new CardLayout();
        mainContent = new JPanel(cardLayout);
        mainContent.setBackground(new Color(240, 244, 248));

        // Create the individual pages
        JPanel chatPage = new ChatPanel();
        JPanel projectsPage = new ProjectsPanel();
        JPanel datePage = new DatePanel();
        JPanel announcementsPage = new AnnouncementsPanel();

        // Add pages to the CardLayout
        mainContent.add(chatPage, "CHAT");
        mainContent.add(projectsPage, "PROJECTS");
        mainContent.add(datePage, "DATE");
        mainContent.add(announcementsPage, "ANNOUNCEMENTS");

        // Create Navigation Buttons
        JButton chatBtn = createSidebarButton("Chat", "CHAT");
        JButton projectsBtn = createSidebarButton("Projects", "PROJECTS");
        JButton dateBtn = createSidebarButton("Date", "DATE");
        JButton announcementsBtn = createSidebarButton("Announcements", "ANNOUNCEMENTS");

        sidebar.add(chatBtn);
        sidebar.add(projectsBtn);
        sidebar.add(dateBtn);
        sidebar.add(announcementsBtn);
        
        // This glue pushes everything above it up, and everything below it down
        sidebar.add(Box.createVerticalGlue());

        // --- LOGOUT BUTTON ---
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setBackground(new Color(231, 76, 60)); // Red background
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorderPainted(false);
        logoutBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoutBtn.setMaximumSize(new Dimension(200, 50)); 
        
        // Custom hover effect for the red button
        logoutBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                logoutBtn.setBackground(new Color(192, 57, 43)); // Darker red on hover
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                logoutBtn.setBackground(new Color(231, 76, 60));
            }
        });
        
       logoutBtn.addActionListener(e -> {
            this.dispose(); // Closes the dashboard window
            
            // Open the login window
            SwingUtilities.invokeLater(() -> {
                CRMLoginInterface loginUI = new CRMLoginInterface();
                loginUI.setVisible(true);
            });
        });

        sidebar.add(logoutBtn);
        sidebar.add(Box.createRigidArea(new Dimension(0, 20))); // Adds bottom padding

        add(sidebar, BorderLayout.WEST);
        add(mainContent, BorderLayout.CENTER);

        // Set default active tab
        setActiveTab(chatBtn, "CHAT");
    }

    private JButton createSidebarButton(String text, String cardName) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 15));
        button.setForeground(TEXT_DEFAULT);
        button.setBackground(BUTTON_DEFAULT);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setMaximumSize(new Dimension(220, 50)); 
        
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                if (button.getBackground() != BUTTON_ACTIVE) {
                    button.setBackground(BUTTON_HOVER);
                }
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                if (button.getBackground() != BUTTON_ACTIVE) {
                    button.setBackground(BUTTON_DEFAULT);
                }
            }
        });
        
        button.addActionListener(e -> setActiveTab(button, cardName));
        
        sidebarButtons.add(button);
        return button;
    }

    private void setActiveTab(JButton activeButton, String cardName) {
        for (JButton btn : sidebarButtons) {
            btn.setBackground(BUTTON_DEFAULT);
            btn.setForeground(TEXT_DEFAULT);
        }
        
        activeButton.setBackground(BUTTON_ACTIVE);
        activeButton.setForeground(TEXT_ACTIVE);
        
        cardLayout.show(mainContent, cardName);
    }

    private JPanel createChatPanel() {
        JPanel chatPanel = new JPanel(new BorderLayout());
        chatPanel.setBorder(new EmptyBorder(20, 20, 20, 20)); 
        chatPanel.setBackground(new Color(240, 244, 248));

        JTextArea chatHistory = new JTextArea();
        chatHistory.setEditable(false);
        chatHistory.setLineWrap(true);
        chatHistory.setWrapStyleWord(true);
        chatHistory.setFont(new Font("Monospaced", Font.PLAIN, 14));
        chatHistory.setText("--- Secure CRM Chat Initialized ---\n");
        
        JScrollPane scrollPane = new JScrollPane(chatHistory);
        
        JPanel inputPanel = new JPanel(new BorderLayout(10, 0));
        inputPanel.setOpaque(false);
        inputPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

        JTextField messageInput = new JTextField();
        messageInput.setFont(new Font("Arial", Font.PLAIN, 14));
        
        JButton sendBtn = new JButton("Send");
        sendBtn.setBackground(new Color(46, 204, 113));
        sendBtn.setForeground(Color.WHITE);
        sendBtn.setFocusPainted(false);
        sendBtn.setFont(new Font("Arial", Font.BOLD, 14));

        sendBtn.addActionListener(e -> {
            String text = messageInput.getText().trim();
            if (!text.isEmpty()) {
                chatHistory.append("You: " + text + "\n");
                messageInput.setText(""); 
            }
        });
        
        messageInput.addActionListener(e -> sendBtn.doClick());

        inputPanel.add(messageInput, BorderLayout.CENTER);
        inputPanel.add(sendBtn, BorderLayout.EAST);

        chatPanel.add(scrollPane, BorderLayout.CENTER);
        chatPanel.add(inputPanel, BorderLayout.SOUTH);

        return chatPanel;
    }

    private JPanel createPlaceholderPanel(String text) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(240, 244, 248));
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.PLAIN, 24));
        label.setForeground(Color.GRAY);
        panel.add(label);
        return panel;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            CRMDashboard dashboard = new CRMDashboard();
            dashboard.setVisible(true);
        });
    }
}