import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.*;
import java.net.Socket;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.text.*;

public class ChatPanel extends JPanel {

    private final Color BG_DARK = new Color(24, 32, 43);
    private final Color PANEL_BG = new Color(34, 45, 60);
    private final Color HOVER_BG = new Color(45, 55, 72);
    private final Color ACTIVE_BG = new Color(60, 80, 105);
    private final Color BORDER_LINE = new Color(45, 55, 72);
    private final Color TEXT_TITLE = Color.WHITE;
    private final Color TEXT_SUB = new Color(138, 153, 168);
    private final Color TAG_COLOR = new Color(52, 152, 219); 
    
    private final String CURRENT_USER = "Shubhankar"; // The logged-in user

    private JTextPane chatPane;
    private JTextField messageInput;
    private StyledDocument doc;
    private JLabel activeChatHeader;
    
    private List<JPanel> contactCards;
    private JPanel activeContactCard;

    private String currentChatTarget = "Dev Team";
    private Map<String, List<LocalChatMessage>> chatHistories;
    
    private Style regularStyle, tagStyle, senderStyle, systemStyle;

    // Networking Components
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    public ChatPanel() {
        setLayout(new BorderLayout());
        setBackground(BG_DARK);

        contactCards = new ArrayList<>();
        chatHistories = new HashMap<>();

        buildTopContactsArea();
        buildChatArea();
        buildInputArea();
        
        if (!contactCards.isEmpty()) {
            setActiveContactCard(contactCards.get(0), "Dev Team");
        }

        connectToServer();
    }

    // ==========================================
    // NETWORKING LOGIC
    // ==========================================
    private void connectToServer() {
        try {
            socket = new Socket("localhost", 5555);
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());

            // Send registration message to server
            out.writeObject(new ChatMessage(CURRENT_USER, "SERVER", "REGISTER", null, null));

            // Start background thread to listen for incoming messages
            new Thread(() -> {
                try {
                    while (true) {
                        ChatMessage incomingMsg = (ChatMessage) in.readObject();
                        SwingUtilities.invokeLater(() -> receiveNetworkMessage(incomingMsg));
                    }
                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> appendMessageToPane("System", "Disconnected from server.", null, systemStyle));
                }
            }).start();

        } catch (IOException e) {
            appendMessageToPane("System", "Could not connect to Chat Server. Offline mode active.", null, systemStyle);
        }
    }

    private void transmitMessage(String text, File file) {
        byte[] fileBytes = null;
        String fileName = null;

        if (file != null) {
            try {
                fileBytes = Files.readAllBytes(file.toPath());
                fileName = file.getName();
            } catch (IOException e) { e.printStackTrace(); }
        }

        ChatMessage netMsg = new ChatMessage(CURRENT_USER, currentChatTarget, text, fileBytes, fileName);
        
        // Render locally instantly
        saveAndRenderMessage(CURRENT_USER, text, file, senderStyle, currentChatTarget);

        // Send over network
        if (out != null) {
            try {
                out.writeObject(netMsg);
                out.flush();
            } catch (IOException e) { e.printStackTrace(); }
        }
    }

    private void receiveNetworkMessage(ChatMessage msg) {
        // Determine which chat history this belongs to
        String targetHistory = msg.target.contains("Team") || msg.target.contains("Group") ? msg.target : msg.sender;
        
        File tempFile = null;
        if (msg.fileBytes != null && msg.fileName != null) {
            try {
                // Reconstruct file from byte array
                tempFile = new File(System.getProperty("java.io.tmpdir") + File.separator + msg.fileName);
                Files.write(tempFile.toPath(), msg.fileBytes);
            } catch (IOException e) { e.printStackTrace(); }
        }

        // Save to background history
        chatHistories.computeIfAbsent(targetHistory, k -> new ArrayList<>()).add(new LocalChatMessage(msg.sender, msg.text, tempFile));

        // Render to screen if the user is currently viewing that specific chat
        if (targetHistory.equals(currentChatTarget)) {
            appendMessageToPane(msg.sender, msg.text, tempFile, regularStyle);
        }
    }

    // ==========================================
    // UI BUILDERS
    // ==========================================
    private void buildTopContactsArea() {
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(BG_DARK);
        topPanel.setBorder(new MatteBorder(0, 0, 1, 0, BORDER_LINE));

        JLabel titleLabel = new JLabel("  Active Contacts & Groups");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        titleLabel.setForeground(TEXT_SUB);
        titleLabel.setBorder(new EmptyBorder(10, 5, 5, 5));

        JPanel contactsContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        contactsContainer.setBackground(BG_DARK);

        contactsContainer.add(createContactCard("Dev Team", "group@crm.local", true));
        contactsContainer.add(createContactCard("alice", "alice@crm.local", false));
        contactsContainer.add(createContactCard("bob_smith", "bob@crm.local", false));

        JScrollPane scrollPane = new JScrollPane(contactsContainer);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(null);
        scrollPane.setPreferredSize(new Dimension(0, 80)); 

        topPanel.add(titleLabel, BorderLayout.NORTH);
        topPanel.add(scrollPane, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);
    }

    private JPanel createContactCard(String name, String email, boolean isGroup) {
        JPanel card = new JPanel(new GridLayout(2, 1));
        card.setBackground(PANEL_BG);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER_LINE), new EmptyBorder(5, 15, 5, 15)));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel nameLabel = new JLabel((isGroup ? "👥 " : "👤 ") + name);
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        nameLabel.setForeground(TEXT_TITLE);

        JLabel emailLabel = new JLabel(email);
        emailLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        emailLabel.setForeground(TEXT_SUB);

        card.add(nameLabel);
        card.add(emailLabel);

        card.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { setActiveContactCard(card, name); }
            public void mouseEntered(MouseEvent e) { if (card != activeContactCard) card.setBackground(HOVER_BG); }
            public void mouseExited(MouseEvent e) { if (card != activeContactCard) card.setBackground(PANEL_BG); }
        });

        contactCards.add(card);
        return card;
    }

    private void setActiveContactCard(JPanel card, String targetName) {
        if (activeContactCard != null) activeContactCard.setBackground(PANEL_BG);
        activeContactCard = card;
        activeContactCard.setBackground(ACTIVE_BG);
        switchChat(targetName);
    }

    private void buildChatArea() {
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(BG_DARK);

        activeChatHeader = new JLabel("Chatting with: Dev Team");
        activeChatHeader.setFont(new Font("Segoe UI", Font.BOLD, 16));
        activeChatHeader.setForeground(TEXT_TITLE);
        activeChatHeader.setBorder(new EmptyBorder(10, 15, 10, 15));

        chatPane = new JTextPane();
        chatPane.setEditable(false);
        chatPane.setBackground(BG_DARK);
        chatPane.setBorder(new EmptyBorder(5, 15, 15, 15));
        
        doc = chatPane.getStyledDocument();
        setupStyles();

        JScrollPane scrollPane = new JScrollPane(chatPane);
        scrollPane.setBorder(null);
        centerPanel.add(activeChatHeader, BorderLayout.NORTH);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);
    }

    private void setupStyles() {
        regularStyle = chatPane.addStyle("Regular", null);
        StyleConstants.setForeground(regularStyle, TEXT_TITLE);
        StyleConstants.setFontFamily(regularStyle, "Segoe UI");
        StyleConstants.setFontSize(regularStyle, 15);

        tagStyle = chatPane.addStyle("Tag", null);
        StyleConstants.setForeground(tagStyle, TAG_COLOR);
        StyleConstants.setFontFamily(tagStyle, "Segoe UI");
        StyleConstants.setFontSize(tagStyle, 15);
        StyleConstants.setBold(tagStyle, true);

        senderStyle = chatPane.addStyle("Sender", null);
        StyleConstants.setForeground(senderStyle, new Color(46, 204, 113));
        StyleConstants.setFontFamily(senderStyle, "Segoe UI");
        StyleConstants.setFontSize(senderStyle, 15);
        StyleConstants.setBold(senderStyle, true);

        systemStyle = chatPane.addStyle("System", null);
        StyleConstants.setForeground(systemStyle, TEXT_SUB);
        StyleConstants.setFontFamily(systemStyle, "Segoe UI");
        StyleConstants.setFontSize(systemStyle, 13);
        StyleConstants.setItalic(systemStyle, true);
    }

    private void buildInputArea() {
        JPanel bottomPanel = new JPanel(new BorderLayout(10, 0));
        bottomPanel.setBackground(PANEL_BG);
        bottomPanel.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(1, 0, 0, 0, BORDER_LINE), new EmptyBorder(15, 15, 15, 15)));

        JButton btnMedia = new JButton("📎 Media");
        btnMedia.setBackground(new Color(52, 73, 94));
        btnMedia.setForeground(Color.WHITE);
        btnMedia.setFocusPainted(false);
        btnMedia.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setAcceptAllFileFilterUsed(true);
            if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                transmitMessage("Shared a file:", fileChooser.getSelectedFile());
            }
        });

        messageInput = new JTextField();
        messageInput.setBackground(BG_DARK);
        messageInput.setForeground(Color.WHITE);
        messageInput.setCaretColor(Color.WHITE);
        messageInput.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        messageInput.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER_LINE), new EmptyBorder(8, 10, 8, 10)));

        JButton btnSend = new JButton("Send");
        btnSend.setBackground(new Color(46, 204, 113));
        btnSend.setForeground(Color.WHITE);
        btnSend.setFocusPainted(false);

        btnSend.addActionListener(e -> {
            if (!messageInput.getText().trim().isEmpty()) {
                transmitMessage(messageInput.getText().trim(), null);
                messageInput.setText("");
            }
        });
        messageInput.addActionListener(e -> btnSend.doClick());

        bottomPanel.add(btnMedia, BorderLayout.WEST);
        bottomPanel.add(messageInput, BorderLayout.CENTER);
        bottomPanel.add(btnSend, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void switchChat(String targetName) {
        currentChatTarget = targetName;
        activeChatHeader.setText("Chatting with: " + targetName);
        try { doc.remove(0, doc.getLength()); } catch (BadLocationException e) {}

        List<LocalChatMessage> history = chatHistories.computeIfAbsent(targetName, k -> new ArrayList<>());
        if (history.isEmpty()) {
            appendMessageToPane("System", "Secure network chat initialized with " + targetName, null, systemStyle);
        } else {
            for (LocalChatMessage msg : history) appendMessageToPane(msg.sender, msg.text, msg.media, getStyleFor(msg.sender));
        }
    }

    private void saveAndRenderMessage(String sender, String text, File mediaFile, Style textStyle, String targetHistory) {
        chatHistories.get(targetHistory).add(new LocalChatMessage(sender, text, mediaFile));
        appendMessageToPane(sender, text, mediaFile, textStyle);
    }

    private void appendMessageToPane(String sender, String text, File mediaFile, Style textStyle) {
        try {
            doc.insertString(doc.getLength(), sender + ": ", getStyleFor(sender));
            for (String word : text.split(" ")) {
                doc.insertString(doc.getLength(), word + " ", (word.startsWith("@") && word.length() > 1) ? tagStyle : textStyle);
            }
            doc.insertString(doc.getLength(), "\n", textStyle);

            if (mediaFile != null) {
                String fileName = mediaFile.getName().toLowerCase();
                if (fileName.endsWith(".png") || fileName.endsWith(".jpg") || fileName.endsWith(".jpeg") || fileName.endsWith(".gif")) {
                    ImageIcon icon = new ImageIcon(mediaFile.getAbsolutePath());
                    if (icon.getIconWidth() > 250) icon = new ImageIcon(icon.getImage().getScaledInstance(250, -1, Image.SCALE_SMOOTH));
                    chatPane.setCaretPosition(doc.getLength());
                    chatPane.insertIcon(icon);
                    doc.insertString(doc.getLength(), "\n", regularStyle);
                } else {
                    doc.insertString(doc.getLength(), " 📄 [Attached Document: " + mediaFile.getName() + "]\n", systemStyle);
                }
            }
            doc.insertString(doc.getLength(), "\n", regularStyle); 
            chatPane.setCaretPosition(doc.getLength()); 
        } catch (BadLocationException e) { e.printStackTrace(); }
    }

    private Style getStyleFor(String sender) {
        if (sender.equals("System")) return systemStyle;
        if (sender.equals(CURRENT_USER)) return senderStyle;
        return regularStyle;
    }

    private static class LocalChatMessage {
        String sender, text; File media;
        public LocalChatMessage(String sender, String text, File media) {
            this.sender = sender; this.text = text; this.media = media;
        }
    }
}