import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

public class DatePanel extends JPanel {

    // Dark Theme Colors
    private final Color BG_DARK = new Color(24, 32, 43);
    private final Color PANEL_BG = new Color(34, 45, 60);
    private final Color BORDER_LINE = new Color(45, 55, 72);
    private final Color TEXT_TITLE = Color.WHITE;
    private final Color TEXT_SUB = new Color(138, 153, 168);
    private final Color HIGHLIGHT = new Color(52, 152, 219); // Blue for selected day
    private final Color HOLIDAY_COLOR = new Color(231, 76, 60); // Red for holidays/events

    private YearMonth currentMonth;
    private LocalDate selectedDate;
    
    // UI Components
    private JLabel monthYearLabel;
    private JPanel calendarGrid;
    private DefaultListModel<String> eventListModel;
    private JLabel selectedDateLabel;
    private JTextField newEventInput;

    // Data Storage
    private Map<LocalDate, List<String>> eventsMap;

    public DatePanel() {
        setLayout(new BorderLayout(15, 15));
        setBackground(BG_DARK);
        setBorder(new EmptyBorder(20, 20, 20, 20));

        currentMonth = YearMonth.now();
        selectedDate = LocalDate.now();
        eventsMap = new HashMap<>();

        loadPredefinedIndianHolidays();
        loadCustomEventsFromDatabase();

        add(buildCalendarView(), BorderLayout.CENTER);
        add(buildEventSidebar(), BorderLayout.EAST);

        updateCalendar();
        refreshEventList();
    }

    // ==========================================
    // 1. CALENDAR VIEW (LEFT SIDE)
    // ==========================================
    private JPanel buildCalendarView() {
        JPanel calendarPanel = new JPanel(new BorderLayout());
        calendarPanel.setBackground(BG_DARK);

        // Header (Prev / Month / Next)
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_DARK);
        header.setBorder(new EmptyBorder(0, 0, 15, 0));

        JButton btnPrev = createButton("< Prev Month", PANEL_BG);
        JButton btnNext = createButton("Next Month >", PANEL_BG);
        
        btnPrev.addActionListener(e -> { currentMonth = currentMonth.minusMonths(1); updateCalendar(); });
        btnNext.addActionListener(e -> { currentMonth = currentMonth.plusMonths(1); updateCalendar(); });

        monthYearLabel = new JLabel("", SwingConstants.CENTER);
        monthYearLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        monthYearLabel.setForeground(TEXT_TITLE);

        header.add(btnPrev, BorderLayout.WEST);
        header.add(monthYearLabel, BorderLayout.CENTER);
        header.add(btnNext, BorderLayout.EAST);

        // Grid (Days of Week + Dates)
        calendarGrid = new JPanel(new GridLayout(0, 7, 5, 5));
        calendarGrid.setBackground(BG_DARK);

        calendarPanel.add(header, BorderLayout.NORTH);
        calendarPanel.add(calendarGrid, BorderLayout.CENTER);

        return calendarPanel;
    }

    private void updateCalendar() {
        calendarGrid.removeAll();
        monthYearLabel.setText(currentMonth.getMonth().name() + " " + currentMonth.getYear());

        // Day of Week Headers
        String[] days = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        for (String day : days) {
            JLabel lbl = new JLabel(day, SwingConstants.CENTER);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
            lbl.setForeground(TEXT_SUB);
            calendarGrid.add(lbl);
        }

        // Calculate empty slots before the 1st of the month
        LocalDate firstDay = currentMonth.atDay(1);
        int startDayIndex = firstDay.getDayOfWeek().getValue() % 7; // Sunday = 0

        for (int i = 0; i < startDayIndex; i++) {
            calendarGrid.add(new JLabel(""));
        }

        // Add buttons for each day
        int daysInMonth = currentMonth.lengthOfMonth();
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = currentMonth.atDay(day);
            JButton dayBtn = new JButton(String.valueOf(day));
            dayBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
            dayBtn.setFocusPainted(false);
            dayBtn.setBorder(BorderFactory.createLineBorder(BORDER_LINE));
            dayBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

            // Default styling
            dayBtn.setBackground(PANEL_BG);
            dayBtn.setForeground(TEXT_TITLE);

            // Highlight if it has events/holidays
            if (eventsMap.containsKey(date) && !eventsMap.get(date).isEmpty()) {
                dayBtn.setForeground(HOLIDAY_COLOR);
            }

            // Highlight selected date
            if (date.equals(selectedDate)) {
                dayBtn.setBackground(HIGHLIGHT);
                dayBtn.setForeground(Color.WHITE);
            }

            dayBtn.addActionListener(e -> {
                selectedDate = date;
                updateCalendar(); // Re-render to show new selection highlight
                refreshEventList();
            });

            calendarGrid.add(dayBtn);
        }

        // Fill remaining grid slots to maintain uniform height
        int totalCells = startDayIndex + daysInMonth;
        while (totalCells % 7 != 0) {
            calendarGrid.add(new JLabel(""));
            totalCells++;
        }

        calendarGrid.revalidate();
        calendarGrid.repaint();
    }

    // ==========================================
    // 2. EVENT MANAGER SIDEBAR (RIGHT SIDE)
    // ==========================================
    private JPanel buildEventSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 15));
        sidebar.setBackground(PANEL_BG);
        sidebar.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(0, 1, 0, 0, BORDER_LINE),
            new EmptyBorder(15, 15, 15, 15)
        ));
        sidebar.setPreferredSize(new Dimension(300, 0));

        // Selected Date Header
        selectedDateLabel = new JLabel();
        selectedDateLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        selectedDateLabel.setForeground(HIGHLIGHT);
        sidebar.add(selectedDateLabel, BorderLayout.NORTH);

        // Event List
        eventListModel = new DefaultListModel<>();
        JList<String> eventList = new JList<>(eventListModel);
        eventList.setBackground(BG_DARK);
        eventList.setForeground(TEXT_TITLE);
        eventList.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        
        // Custom rendering to style holidays differently if we wanted
        eventList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setBorder(new EmptyBorder(5, 5, 5, 5));
                if (value.toString().contains("(Holiday)")) {
                    setForeground(HOLIDAY_COLOR);
                }
                return c;
            }
        });

        JScrollPane scroll = new JScrollPane(eventList);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_LINE));
        sidebar.add(scroll, BorderLayout.CENTER);

        // Add Event Input Area
        JPanel addEventPanel = new JPanel(new BorderLayout(5, 0));
        addEventPanel.setBackground(PANEL_BG);

        newEventInput = new JTextField();
        newEventInput.setBackground(BG_DARK);
        newEventInput.setForeground(Color.WHITE);
        newEventInput.setCaretColor(Color.WHITE);
        newEventInput.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_LINE),
            new EmptyBorder(5, 5, 5, 5)
        ));

        JButton btnAddEvent = createButton("Add", new Color(46, 204, 113));
        
        btnAddEvent.addActionListener(e -> addCustomEvent());
        newEventInput.addActionListener(e -> addCustomEvent()); // Pressing Enter adds event

        addEventPanel.add(newEventInput, BorderLayout.CENTER);
        addEventPanel.add(btnAddEvent, BorderLayout.EAST);

        sidebar.add(addEventPanel, BorderLayout.SOUTH);

        return sidebar;
    }

    private void refreshEventList() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy");
        selectedDateLabel.setText(selectedDate.format(formatter));
        
        eventListModel.clear();
        
        if (eventsMap.containsKey(selectedDate) && !eventsMap.get(selectedDate).isEmpty()) {
            for (String event : eventsMap.get(selectedDate)) {
                eventListModel.addElement("• " + event);
            }
        } else {
            eventListModel.addElement("No events scheduled.");
        }
    }

    private void addCustomEvent() {
        String text = newEventInput.getText().trim();
        if (!text.isEmpty()) {
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(
                         "INSERT INTO calendar_events (event_date, description) VALUES (?, ?)")) {
                stmt.setDate(1, java.sql.Date.valueOf(selectedDate));
                stmt.setString(2, text);
                stmt.executeUpdate();
                eventsMap.computeIfAbsent(selectedDate, k -> new ArrayList<>()).add(text);
                newEventInput.setText("");
                refreshEventList();
                updateCalendar();
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Database error saving event:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ==========================================
    // 3. DATA & HOLIDAY MANAGEMENT
    // ==========================================
    private void loadPredefinedIndianHolidays() {
        int currentY = YearMonth.now().getYear();
        
        // Static National Holidays
        addHoliday(LocalDate.of(currentY, 1, 26), "Republic Day (Holiday)");
        addHoliday(LocalDate.of(currentY, 8, 15), "Independence Day (Holiday)");
        addHoliday(LocalDate.of(currentY, 10, 2), "Gandhi Jayanti (Holiday)");
        addHoliday(LocalDate.of(currentY, 12, 25), "Christmas Day (Holiday)");
        addHoliday(LocalDate.of(currentY, 1, 1), "New Year's Day (Holiday)");
        
        // Approximate major dynamic holidays for 2026 Context
        addHoliday(LocalDate.of(2026, 3, 3), "Holi (Holiday)");
        addHoliday(LocalDate.of(2026, 11, 8), "Diwali (Holiday)");
        addHoliday(LocalDate.of(2026, 10, 19), "Dussehra (Holiday)");
    }

    private void addHoliday(LocalDate date, String name) {
        eventsMap.computeIfAbsent(date, k -> new ArrayList<>()).add(name);
    }

    private void loadCustomEventsFromDatabase() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT event_date, description FROM calendar_events");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                java.sql.Date sqlDate = rs.getDate("event_date");
                if (sqlDate != null) {
                    eventsMap.computeIfAbsent(sqlDate.toLocalDate(), k -> new ArrayList<>())
                             .add(rs.getString("description"));
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    // Utility Button Creator
    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(8, 12, 8, 12));
        
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(bg.brighter()); }
            public void mouseExited(MouseEvent e) { btn.setBackground(bg); }
        });
        return btn;
    }
}