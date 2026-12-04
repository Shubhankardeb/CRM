import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

public class AnnouncementsPanel extends JPanel {

    // Dark Theme Colors
    private final Color BG_DARK = new Color(24, 32, 43);
    private final Color PANEL_BG = new Color(34, 45, 60);
    private final Color BORDER_LINE = new Color(45, 55, 72);
    private final Color TEXT_TITLE = Color.WHITE;
    private final Color TEXT_SUB = new Color(138, 153, 168);
    
    // 24 Hours in Milliseconds
    private final long EXPIRATION_TIME_MS = 24L * 60 * 60 * 1000;

    private JPanel feedContainer;
    private JTextField announcementInput;
    private JComboBox<String> typeSelector;
    private List<Announcement> activeAnnouncements;

    public AnnouncementsPanel() {
        setLayout(new BorderLayout());
        setBackground(BG_DARK);
        
        activeAnnouncements = new ArrayList<>();

        buildUI();
        
        // Load existing announcements and clean up expired ones
        loadAndCleanAnnouncements();
        
        // Background timer: Checks for expired announcements every 1 minute
        Timer expirationTimer = new Timer(60000, e -> loadAndCleanAnnouncements());
        expirationTimer.start();
    }

    private void buildUI() {
        // --- TOP: POST CREATION AREA ---
        JPanel postPanel = new JPanel(new BorderLayout(10, 10));
        postPanel.setBackground(PANEL_BG);
        postPanel.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(0, 0, 1, 0, BORDER_LINE),
            new EmptyBorder(20, 20, 20, 20)
        ));

        JLabel titleLabel = new JLabel("Live Announcements");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(TEXT_TITLE);

        JPanel inputArea = new JPanel(new BorderLayout(10, 0));
        inputArea.setOpaque(false);

        String[] types = {"📢 General", "🎂 Happy Birthday", "🤝 Meeting", "🚨 Urgent"};
        typeSelector = new JComboBox<>(types);
        typeSelector.setFont(new Font("Segoe UI", Font.BOLD, 13));
        typeSelector.setBackground(BG_DARK);
        typeSelector.setForeground(Color.WHITE);

        announcementInput = new JTextField();
        announcementInput.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        announcementInput.setBackground(BG_DARK);
        announcementInput.setForeground(Color.WHITE);
        announcementInput.setCaretColor(Color.WHITE);
        announcementInput.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_LINE),
            new EmptyBorder(8, 10, 8, 10)
        ));

        JButton btnPost = createButton("Post Announcement", new Color(46, 204, 113));
        btnPost.addActionListener(e -> postAnnouncement());
        announcementInput.addActionListener(e -> postAnnouncement()); // Post on Enter key

        inputArea.add(typeSelector, BorderLayout.WEST);
        inputArea.add(announcementInput, BorderLayout.CENTER);
        inputArea.add(btnPost, BorderLayout.EAST);

        postPanel.add(titleLabel, BorderLayout.NORTH);
        postPanel.add(inputArea, BorderLayout.CENTER);

        // --- CENTER: FEED AREA ---
        feedContainer = new JPanel();
        feedContainer.setLayout(new BoxLayout(feedContainer, BoxLayout.Y_AXIS));
        feedContainer.setBackground(BG_DARK);
        
        JScrollPane scrollPane = new JScrollPane(feedContainer);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(postPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
    }

    private void postAnnouncement() {
        String text = announcementInput.getText().trim();
        if (text.isEmpty()) return;

        String type = (String) typeSelector.getSelectedItem();
        long timestamp = System.currentTimeMillis();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO announcements (post_timestamp, category, message) VALUES (?, ?, ?)")) {
            stmt.setLong(1, timestamp);
            stmt.setString(2, type);
            stmt.setString(3, text);
            stmt.executeUpdate();
            activeAnnouncements.add(0, new Announcement(timestamp, type, text));
            announcementInput.setText("");
            refreshFeedUI();
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Database error saving announcement:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadAndCleanAnnouncements() {
        activeAnnouncements.clear();
        long cutoff = System.currentTimeMillis() - EXPIRATION_TIME_MS;

        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement deleteStmt = conn.prepareStatement(
                    "DELETE FROM announcements WHERE post_timestamp < ?")) {
                deleteStmt.setLong(1, cutoff);
                deleteStmt.executeUpdate();
            }

            try (PreparedStatement selectStmt = conn.prepareStatement(
                    "SELECT post_timestamp, category, message FROM announcements ORDER BY post_timestamp DESC");
                 ResultSet rs = selectStmt.executeQuery()) {
                while (rs.next()) {
                    activeAnnouncements.add(new Announcement(
                            rs.getLong("post_timestamp"),
                            rs.getString("category"),
                            rs.getString("message")));
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        refreshFeedUI();
    }

    private void refreshFeedUI() {
        feedContainer.removeAll();
        
        if (activeAnnouncements.isEmpty()) {
            JLabel emptyLabel = new JLabel("No active announcements right now.", SwingConstants.CENTER);
            emptyLabel.setFont(new Font("Segoe UI", Font.ITALIC, 15));
            emptyLabel.setForeground(TEXT_SUB);
            emptyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            emptyLabel.setBorder(new EmptyBorder(50, 0, 0, 0));
            feedContainer.add(emptyLabel);
        } else {
            for (Announcement a : activeAnnouncements) {
                feedContainer.add(createAnnouncementCard(a));
                feedContainer.add(Box.createRigidArea(new Dimension(0, 10))); // Spacing between cards
            }
        }
        
        feedContainer.add(Box.createVerticalGlue());
        feedContainer.revalidate();
        feedContainer.repaint();
    }

    private JPanel createAnnouncementCard(Announcement a) {
        JPanel card = new JPanel(new BorderLayout(15, 5));
        card.setBackground(PANEL_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_LINE, 1, true),
            new EmptyBorder(15, 20, 15, 20)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        // Format the time it was posted
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, hh:mm a");
        String timeString = sdf.format(new Date(a.timestamp));

        // Header (Type + Time)
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        
        JLabel typeLabel = new JLabel(a.type);
        typeLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        typeLabel.setForeground(getCategoryColor(a.type));

        JLabel timeLabel = new JLabel("Posted: " + timeString);
        timeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        timeLabel.setForeground(TEXT_SUB);

        headerPanel.add(typeLabel, BorderLayout.WEST);
        headerPanel.add(timeLabel, BorderLayout.EAST);

        // Body (The actual message)
        JTextArea messageArea = new JTextArea(a.text);
        messageArea.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        messageArea.setForeground(TEXT_TITLE);
        messageArea.setBackground(PANEL_BG);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setEditable(false);
        messageArea.setFocusable(false);

        card.add(headerPanel, BorderLayout.NORTH);
        card.add(messageArea, BorderLayout.CENTER);

        return card;
    }

    private Color getCategoryColor(String type) {
        if (type.contains("Birthday")) return new Color(253, 121, 168); // Pink
        if (type.contains("Meeting")) return new Color(116, 185, 255);  // Blue
        if (type.contains("Urgent")) return new Color(231, 76, 60);     // Red
        return new Color(46, 204, 113);                                 // Green (General)
    }

    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(8, 15, 8, 15));
        
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(bg.brighter()); }
            public void mouseExited(MouseEvent e) { btn.setBackground(bg); }
        });
        return btn;
    }

    // Simple data class to hold announcement data
    private static class Announcement {
        long timestamp;
        String type;
        String text;

        public Announcement(long timestamp, String type, String text) {
            this.timestamp = timestamp;
            this.type = type;
            this.text = text;
        }
    }
}