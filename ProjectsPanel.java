import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

public class ProjectsPanel extends JPanel {

    private CardLayout cardLayout;
    private JPanel mainContent;

    // View Containers
    private JPanel folderContainer;
    private JPanel fileContainer;

    // State Tracking
    private JLabel currentProjectLabel;
    private JLabel currentNoteLabel;
    private JTextArea noteEditorArea;
    private int currentProjectId = -1;
    private String currentProjectName = "";
    private int currentNoteId = -1;

    // Dark Theme Colors
    private final Color BG_DARK = new Color(24, 32, 43);
    private final Color ITEM_HOVER = new Color(34, 45, 60);
    private final Color BORDER_LINE = new Color(45, 55, 72);
    private final Color TEXT_TITLE = Color.WHITE;

    public ProjectsPanel() {
        setLayout(new BorderLayout());
        setBackground(BG_DARK);

        cardLayout = new CardLayout();
        mainContent = new JPanel(cardLayout);
        mainContent.setBackground(BG_DARK);

        buildFolderView();
        buildFileListView();
        buildNotepadView();

        add(mainContent, BorderLayout.CENTER);
        refreshFolderList();
    }

    // ==========================================
    // 1. FOLDER VIEW (PROJECTS)
    // ==========================================
    private void buildFolderView() {
        JPanel folderView = new JPanel(new BorderLayout());
        folderView.setBackground(BG_DARK);

        folderContainer = new JPanel();
        folderContainer.setLayout(new BoxLayout(folderContainer, BoxLayout.Y_AXIS));
        folderContainer.setBackground(BG_DARK);

        JScrollPane scroll = new JScrollPane(folderContainer);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT));
        header.setBackground(BG_DARK);
        header.setBorder(new MatteBorder(0, 0, 1, 0, BORDER_LINE));

        JButton btnCreate = createButton("+ New Project", new Color(46, 204, 113));
        btnCreate.addActionListener(e -> {
            String name = JOptionPane.showInputDialog(this, "Enter Project Name:", "New Project", JOptionPane.PLAIN_MESSAGE);
            if (name != null && !name.trim().isEmpty()) {
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("INSERT INTO projects (project_name) VALUES (?)")) {
                    stmt.setString(1, name.trim());
                    stmt.executeUpdate();
                    refreshFolderList();
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Could not create project:\n" + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        header.add(btnCreate);
        folderView.add(header, BorderLayout.NORTH);
        folderView.add(scroll, BorderLayout.CENTER);

        mainContent.add(folderView, "FOLDERS");
    }

    private void refreshFolderList() {
        folderContainer.removeAll();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT id, project_name FROM projects ORDER BY project_name");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                folderContainer.add(createFolderItem(rs.getInt("id"), rs.getString("project_name")));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        folderContainer.add(Box.createVerticalGlue());
        folderContainer.revalidate();
        folderContainer.repaint();
    }

    private JPanel createFolderItem(int projectId, String projectName) {
        JPanel panel = new JPanel(new BorderLayout(15, 0));
        panel.setBackground(BG_DARK);
        panel.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, BORDER_LINE), new EmptyBorder(15, 20, 15, 20)));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        JLabel iconAndTitle = new JLabel("📁  " + projectName);
        iconAndTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        iconAndTitle.setForeground(TEXT_TITLE);
        iconAndTitle.setCursor(new Cursor(Cursor.HAND_CURSOR));

        iconAndTitle.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { openProjectFiles(projectId, projectName); }
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton btnModify = createButton("Modify", new Color(52, 152, 219));
        JButton btnDelete = createButton("Delete", new Color(231, 76, 60));

        btnModify.addActionListener(e -> {
            String newName = (String) JOptionPane.showInputDialog(this, "Rename Project:", "Modify", JOptionPane.PLAIN_MESSAGE, null, null, projectName);
            if (newName != null && !newName.trim().isEmpty()) {
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("UPDATE projects SET project_name = ? WHERE id = ?")) {
                    stmt.setString(1, newName.trim());
                    stmt.setInt(2, projectId);
                    stmt.executeUpdate();
                    refreshFolderList();
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Could not rename project:\n" + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        btnDelete.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "Delete project and ALL notes inside?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("DELETE FROM projects WHERE id = ?")) {
                    stmt.setInt(1, projectId);
                    stmt.executeUpdate();
                    refreshFolderList();
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Could not delete project:\n" + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        actions.add(btnModify);
        actions.add(btnDelete);

        panel.add(iconAndTitle, BorderLayout.CENTER);
        panel.add(actions, BorderLayout.EAST);

        panel.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { panel.setBackground(ITEM_HOVER); }
            public void mouseExited(MouseEvent e) { panel.setBackground(BG_DARK); }
        });

        return panel;
    }

    // ==========================================
    // 2. FILE LIST VIEW (NOTES)
    // ==========================================
    private void buildFileListView() {
        JPanel fileView = new JPanel(new BorderLayout());
        fileView.setBackground(BG_DARK);

        fileContainer = new JPanel();
        fileContainer.setLayout(new BoxLayout(fileContainer, BoxLayout.Y_AXIS));
        fileContainer.setBackground(BG_DARK);

        JScrollPane scroll = new JScrollPane(fileContainer);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        header.setBackground(BG_DARK);
        header.setBorder(new MatteBorder(0, 0, 1, 0, BORDER_LINE));

        JButton btnBack = createButton("<- Back", new Color(52, 73, 94));
        btnBack.addActionListener(e -> {
            refreshFolderList();
            cardLayout.show(mainContent, "FOLDERS");
        });

        currentProjectLabel = new JLabel("Project Files");
        currentProjectLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        currentProjectLabel.setForeground(TEXT_TITLE);

        JButton btnCreateFile = createButton("+ New Note", new Color(46, 204, 113));
        btnCreateFile.addActionListener(e -> {
            String name = JOptionPane.showInputDialog(this, "Note Name:", "New Note", JOptionPane.PLAIN_MESSAGE);
            if (name != null && !name.trim().isEmpty()) {
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("INSERT INTO project_notes (project_id, note_title, content) VALUES (?, ?, ?)")) {
                    stmt.setInt(1, currentProjectId);
                    stmt.setString(2, name.trim());
                    stmt.setString(3, "");
                    stmt.executeUpdate();
                    openProjectFiles(currentProjectId, currentProjectName);
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Could not create note:\n" + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        header.add(btnBack);
        header.add(currentProjectLabel);
        header.add(btnCreateFile);

        fileView.add(header, BorderLayout.NORTH);
        fileView.add(scroll, BorderLayout.CENTER);

        mainContent.add(fileView, "FILES");
    }

    private void openProjectFiles(int projectId, String projectName) {
        currentProjectId = projectId;
        currentProjectName = projectName;
        currentProjectLabel.setText(projectName + " - Notes  ");
        fileContainer.removeAll();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT id, note_title FROM project_notes WHERE project_id = ? ORDER BY note_title")) {
            stmt.setInt(1, projectId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    fileContainer.add(createFileItem(rs.getInt("id"), rs.getString("note_title")));
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        fileContainer.add(Box.createVerticalGlue());
        fileContainer.revalidate();
        fileContainer.repaint();
        cardLayout.show(mainContent, "FILES");
    }

    private JPanel createFileItem(int noteId, String noteTitle) {
        JPanel panel = new JPanel(new BorderLayout(15, 0));
        panel.setBackground(BG_DARK);
        panel.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, BORDER_LINE), new EmptyBorder(15, 20, 15, 20)));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        JLabel iconAndTitle = new JLabel("📄  " + noteTitle);
        iconAndTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        iconAndTitle.setForeground(TEXT_TITLE);
        iconAndTitle.setCursor(new Cursor(Cursor.HAND_CURSOR));

        iconAndTitle.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { openNotepad(noteId, noteTitle); }
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton btnModify = createButton("Modify", new Color(52, 152, 219));
        JButton btnDelete = createButton("Delete", new Color(231, 76, 60));

        btnModify.addActionListener(e -> {
            String newName = (String) JOptionPane.showInputDialog(this, "Rename Note:", "Modify", JOptionPane.PLAIN_MESSAGE, null, null, noteTitle);
            if (newName != null && !newName.trim().isEmpty()) {
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("UPDATE project_notes SET note_title = ? WHERE id = ?")) {
                    stmt.setString(1, newName.trim());
                    stmt.setInt(2, noteId);
                    stmt.executeUpdate();
                    openProjectFiles(currentProjectId, currentProjectName);
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Could not rename note:\n" + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        btnDelete.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "Delete this note?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                try (Connection conn = DatabaseConnection.getConnection();
                     PreparedStatement stmt = conn.prepareStatement("DELETE FROM project_notes WHERE id = ?")) {
                    stmt.setInt(1, noteId);
                    stmt.executeUpdate();
                    openProjectFiles(currentProjectId, currentProjectName);
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Could not delete note:\n" + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        actions.add(btnModify);
        actions.add(btnDelete);

        panel.add(iconAndTitle, BorderLayout.CENTER);
        panel.add(actions, BorderLayout.EAST);

        panel.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { panel.setBackground(ITEM_HOVER); }
            public void mouseExited(MouseEvent e) { panel.setBackground(BG_DARK); }
        });

        return panel;
    }

    // ==========================================
    // 3. NOTEPAD EDITOR VIEW
    // ==========================================
    private void buildNotepadView() {
        JPanel editorView = new JPanel(new BorderLayout());
        editorView.setBackground(BG_DARK);

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        header.setBackground(BG_DARK);
        header.setBorder(new MatteBorder(0, 0, 1, 0, BORDER_LINE));

        JButton btnBack = createButton("<- Back to Notes", new Color(52, 73, 94));
        btnBack.addActionListener(e -> openProjectFiles(currentProjectId, currentProjectName));

        currentNoteLabel = new JLabel("Editing Note");
        currentNoteLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        currentNoteLabel.setForeground(TEXT_TITLE);

        JButton btnSave = createButton("Save File", new Color(46, 204, 113));
        btnSave.addActionListener(e -> {
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement("UPDATE project_notes SET content = ? WHERE id = ?")) {
                stmt.setString(1, noteEditorArea.getText());
                stmt.setInt(2, currentNoteId);
                stmt.executeUpdate();
                JOptionPane.showMessageDialog(this, "Note Saved Successfully.");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Could not save note:\n" + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        header.add(btnBack);
        header.add(currentNoteLabel);
        header.add(btnSave);

        noteEditorArea = new JTextArea();
        noteEditorArea.setBackground(new Color(30, 40, 54));
        noteEditorArea.setForeground(Color.WHITE);
        noteEditorArea.setFont(new Font("Monospaced", Font.PLAIN, 15));
        noteEditorArea.setCaretColor(Color.WHITE);
        noteEditorArea.setBorder(new EmptyBorder(15, 15, 15, 15));
        noteEditorArea.setLineWrap(true);
        noteEditorArea.setWrapStyleWord(true);

        JScrollPane scroll = new JScrollPane(noteEditorArea);
        scroll.setBorder(null);

        editorView.add(header, BorderLayout.NORTH);
        editorView.add(scroll, BorderLayout.CENTER);

        mainContent.add(editorView, "NOTEPAD");
    }

    private void openNotepad(int noteId, String noteTitle) {
        currentNoteId = noteId;
        currentNoteLabel.setText("Editing: " + noteTitle + "  ");
        noteEditorArea.setText("");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT content FROM project_notes WHERE id = ?")) {
            stmt.setInt(1, noteId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String content = rs.getString("content");
                    noteEditorArea.setText(content != null ? content : "");
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        cardLayout.show(mainContent, "NOTEPAD");
    }

    // ==========================================
    // UTILITIES
    // ==========================================
    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(6, 12, 6, 12));
        return btn;
    }
}
