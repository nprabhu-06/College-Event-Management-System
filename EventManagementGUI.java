import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class EventManagementGUI extends JFrame {
    
    private JTabbedPane tabbedPane;
    
    // Database connection for Oracle XE
    static final String URL = "jdbc:oracle:thin:@localhost:1521:XE";
    static final String USER = "system";
    static final String PASS = "Ragini@1234";
    static Connection conn;
    
    public EventManagementGUI() {
        setTitle("Event Management System - Connected to Oracle XE");
        setSize(1200, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        tabbedPane = new JTabbedPane();
        
        tabbedPane.addTab("Events", createEventsPanel());
        tabbedPane.addTab("Participants", createParticipantsPanel());
        tabbedPane.addTab("Organizers", createOrganizersPanel());
        tabbedPane.addTab("Winners", createWinnersPanel());
        tabbedPane.addTab("Resources", createResourcesPanel());
        
        add(tabbedPane);
        showWelcomeMessage();
    }
    
    private void showWelcomeMessage() {
        String status = (conn != null) ? "✓ Connected to Oracle XE Database!" : "✗ Database connection failed!";
        JOptionPane.showMessageDialog(this,
            "Welcome to Event Management System!\n\n" +
            status + "\n\n" +
            "You can now Add, Update, Delete, and View records.",
            "Welcome",
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    // ==================== EVENTS PANEL ====================
    private JPanel createEventsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JLabel titleLabel = new JLabel("EVENT MANAGEMENT", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        
        String[] columns = {"Event ID", "Event Name", "Date", "Organizer ID"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        JTable table = new JTable(model);
        table.setRowHeight(25);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        JScrollPane scrollPane = new JScrollPane(table);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        buttonPanel.setBackground(new Color(240, 240, 240));
        
        JButton btnAdd = createStyledButton("Add Event", new Color(46, 204, 113));
        JButton btnUpdate = createStyledButton("Update Event", new Color(52, 152, 219));
        JButton btnDelete = createStyledButton("Delete Event", new Color(231, 76, 60));
        JButton btnRefresh = createStyledButton("Refresh", new Color(149, 165, 166));
        JButton btnViewParticipants = createStyledButton("View Participants", new Color(155, 89, 182));
        JButton btnViewResources = createStyledButton("View Resources", new Color(52, 73, 94));
        JButton btnAddParticipant = createStyledButton("Add Participant to Event", new Color(230, 126, 34));
        JButton btnDeclareWinner = createStyledButton("Declare Winner", new Color(241, 196, 15));
        
        buttonPanel.add(btnAdd);
        buttonPanel.add(btnUpdate);
        buttonPanel.add(btnDelete);
        buttonPanel.add(btnRefresh);
        buttonPanel.add(btnViewParticipants);
        buttonPanel.add(btnViewResources);
        buttonPanel.add(btnAddParticipant);
        buttonPanel.add(btnDeclareWinner);
        
        btnAdd.addActionListener(e -> addEventToDB(model));
        btnUpdate.addActionListener(e -> updateEventInDB(table, model));
        btnDelete.addActionListener(e -> deleteEventFromDB(table, model));
        btnRefresh.addActionListener(e -> loadEventsFromDB(model));
        btnViewParticipants.addActionListener(e -> viewEventParticipants(table));
        btnViewResources.addActionListener(e -> viewEventResources(table));
        btnAddParticipant.addActionListener(e -> addParticipantToEvent(table));
        btnDeclareWinner.addActionListener(e -> declareEventWinner(table));
        
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(titleLabel, BorderLayout.NORTH);
        topPanel.add(buttonPanel, BorderLayout.CENTER);
        
        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        loadEventsFromDB(model);
        
        return panel;
    }
    
    private void loadEventsFromDB(DefaultTableModel model) {
        model.setRowCount(0);
        
        System.out.println("DEBUG: Attempting to load events...");
        
        // Try multiple possible column names to handle schema variations
        String[] possibleQueries = {
            "SELECT event_id, event_name, event_date, organizer_id FROM Event ORDER BY event_date",
            "SELECT EVENT_ID, EVENT_NAME, EVENT_DATE, ORGANIZER_ID FROM EVENT ORDER BY EVENT_DATE",
            "SELECT event_id, event_name, date AS event_date, organizer_id FROM Event ORDER BY date",
            "SELECT EVENT_ID, EVENT_NAME, DATE AS EVENT_DATE, ORGANIZER_ID FROM EVENT ORDER BY DATE"
        };
        
        for (String query : possibleQueries) {
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                
                System.out.println("DEBUG: Query succeeded: " + query);
                int count = 0;
                
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt(1),      // event_id
                        rs.getString(2),   // event_name
                        rs.getDate(3),     // date/event_date
                        rs.getInt(4)       // organizer_id
                    });
                    count++;
                }
                
                System.out.println("✓ Loaded " + count + " events from database");
                
                if (count == 0) {
                    JOptionPane.showMessageDialog(this,
                        "Database is connected but no events found.\n" +
                        "Click 'Add Event' to create your first event!",
                        "No Data",
                        JOptionPane.INFORMATION_MESSAGE);
                }
                
                return; // Success, exit the method
                
            } catch (SQLException e) {
                // Try next query variant
                System.out.println("DEBUG: Query failed, trying next variant...");
                continue;
            }
        }
        
        // If all queries failed
        JOptionPane.showMessageDialog(this, 
            "Error: Could not determine database schema.\n\n" +
            "Please run this SQL to check your Event table structure:\n" +
            "DESC Event;\n\n" +
            "Or: SELECT * FROM user_tab_columns WHERE table_name = 'EVENT';", 
            "Schema Error", 
            JOptionPane.ERROR_MESSAGE);
    }
    
    private void addEventToDB(DefaultTableModel model) {
        JTextField tfEventID = new JTextField(20);
        JTextField tfEventName = new JTextField(20);
        JTextField tfDate = new JTextField(20);
        JTextField tfOrganizer = new JTextField(20);
        
        JPanel panel = new JPanel(new GridLayout(4, 2, 10, 10));
        panel.add(new JLabel("Event ID:"));
        panel.add(tfEventID);
        panel.add(new JLabel("Event Name:"));
        panel.add(tfEventName);
        panel.add(new JLabel("Date (YYYY-MM-DD):"));
        panel.add(tfDate);
        panel.add(new JLabel("Organizer ID:"));
        panel.add(tfOrganizer);
        
        int result = JOptionPane.showConfirmDialog(this, panel, 
            "Add New Event", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        
        if (result == JOptionPane.OK_OPTION) {
            // Try both possible column name variants
            String[] insertQueries = {
                "INSERT INTO Event (event_id, event_name, event_date, organizer_id) VALUES (?, ?, TO_DATE(?, 'YYYY-MM-DD'), ?)",
                "INSERT INTO Event (event_id, event_name, date, organizer_id) VALUES (?, ?, TO_DATE(?, 'YYYY-MM-DD'), ?)",
                "INSERT INTO EVENT (EVENT_ID, EVENT_NAME, EVENT_DATE, ORGANIZER_ID) VALUES (?, ?, TO_DATE(?, 'YYYY-MM-DD'), ?)",
                "INSERT INTO EVENT (EVENT_ID, EVENT_NAME, DATE, ORGANIZER_ID) VALUES (?, ?, TO_DATE(?, 'YYYY-MM-DD'), ?)"
            };
            
            boolean success = false;
            String lastError = "";
            
            for (String insertQuery : insertQueries) {
                try (PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                    pstmt.setInt(1, Integer.parseInt(tfEventID.getText().trim()));
                    pstmt.setString(2, tfEventName.getText().trim());
                    pstmt.setString(3, tfDate.getText().trim());
                    pstmt.setInt(4, Integer.parseInt(tfOrganizer.getText().trim()));
                    
                    int rowsAffected = pstmt.executeUpdate();
                    conn.commit();
                    
                    if (rowsAffected > 0) {
                        System.out.println("✓ Event added successfully using query: " + insertQuery);
                        JOptionPane.showMessageDialog(this, 
                            "Event added successfully to database!", 
                            "Success", 
                            JOptionPane.INFORMATION_MESSAGE);
                        loadEventsFromDB(model);
                        success = true;
                        break;
                    }
                    
                } catch (SQLException e) {
                    lastError = e.getMessage();
                    continue; // Try next query variant
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, 
                        "Please enter valid numbers for Event ID and Organizer ID!", 
                        "Input Error", 
                        JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            
            if (!success) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, 
                    "Error adding event: " + lastError, 
                    "Database Error", 
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void updateEventInDB(JTable table, DefaultTableModel model) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select an event to update.");
            return;
        }
        
        int eventId = (int) model.getValueAt(row, 0);
        String currentName = model.getValueAt(row, 1).toString();
        String currentDate = model.getValueAt(row, 2).toString();
        
        JTextField tfEventName = new JTextField(currentName, 20);
        JTextField tfDate = new JTextField(currentDate, 20);
        
        JPanel panel = new JPanel(new GridLayout(2, 2, 10, 10));
        panel.add(new JLabel("Event Name:"));
        panel.add(tfEventName);
        panel.add(new JLabel("Date (YYYY-MM-DD):"));
        panel.add(tfDate);
        
        int result = JOptionPane.showConfirmDialog(this, panel, 
            "Update Event", JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String[] updateQueries = {
                "UPDATE Event SET event_name = ?, event_date = TO_DATE(?, 'YYYY-MM-DD') WHERE event_id = ?",
                "UPDATE Event SET event_name = ?, date = TO_DATE(?, 'YYYY-MM-DD') WHERE event_id = ?",
                "UPDATE EVENT SET EVENT_NAME = ?, EVENT_DATE = TO_DATE(?, 'YYYY-MM-DD') WHERE EVENT_ID = ?",
                "UPDATE EVENT SET EVENT_NAME = ?, DATE = TO_DATE(?, 'YYYY-MM-DD') WHERE EVENT_ID = ?"
            };
            
            boolean success = false;
            for (String updateQuery : updateQueries) {
                try (PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
                    pstmt.setString(1, tfEventName.getText().trim());
                    pstmt.setString(2, tfDate.getText().trim());
                    pstmt.setInt(3, eventId);
                    
                    int rowsAffected = pstmt.executeUpdate();
                    conn.commit();
                    
                    if (rowsAffected > 0) {
                        JOptionPane.showMessageDialog(this, 
                            "Event updated successfully!", 
                            "Success", 
                            JOptionPane.INFORMATION_MESSAGE);
                        loadEventsFromDB(model);
                        success = true;
                        break;
                    }
                    
                } catch (SQLException e) {
                    continue;
                }
            }
            
            if (!success) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, 
                    "Error updating event. Please check your database schema.", 
                    "Database Error", 
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void deleteEventFromDB(JTable table, DefaultTableModel model) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select an event to delete.");
            return;
        }
        
        int eventId = (int) model.getValueAt(row, 0);
        String eventName = model.getValueAt(row, 1).toString();
        
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete event: " + eventName + "?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                // Delete related records first
                String deleteRelations = "DELETE FROM Participant_Event WHERE event_id = ?";
                PreparedStatement pstmt1 = conn.prepareStatement(deleteRelations);
                pstmt1.setInt(1, eventId);
                pstmt1.executeUpdate();
                
                String deleteEvent = "DELETE FROM Event WHERE event_id = ?";
                PreparedStatement pstmt2 = conn.prepareStatement(deleteEvent);
                pstmt2.setInt(1, eventId);
                int rowsAffected = pstmt2.executeUpdate();
                
                conn.commit();
                
                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(this, 
                        "Event deleted successfully!", 
                        "Success", 
                        JOptionPane.INFORMATION_MESSAGE);
                    loadEventsFromDB(model);
                }
                
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, 
                    "Error deleting event: " + e.getMessage(), 
                    "Database Error", 
                    JOptionPane.ERROR_MESSAGE);
                e.printStackTrace();
            }
        }
    }
    
    private void viewEventParticipants(JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select an event.");
            return;
        }
        
        int eventId = (int) table.getModel().getValueAt(row, 0);
        String eventName = table.getModel().getValueAt(row, 1).toString();
        
        String query = "SELECT p.roll_number, p.name, p.email " +
                      "FROM Participant p " +
                      "JOIN Participant_Event pe ON p.roll_number = pe.roll_number " +
                      "WHERE pe.event_id = ?";
        
        String[] columns = {"Roll Number", "Name", "Email"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, eventId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getString("roll_number"),
                    rs.getString("name"),
                    rs.getString("email")
                });
            }
            
            JTable participantTable = new JTable(model);
            participantTable.setRowHeight(25);
            JScrollPane scrollPane = new JScrollPane(participantTable);
            scrollPane.setPreferredSize(new Dimension(600, 300));
            
            JOptionPane.showMessageDialog(this, scrollPane,
                "Participants for: " + eventName, JOptionPane.INFORMATION_MESSAGE);
                
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, 
                "Error loading participants: " + e.getMessage(), 
                "Database Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void viewEventResources(JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select an event.");
            return;
        }
        
        int eventId = (int) table.getModel().getValueAt(row, 0);
        String eventName = table.getModel().getValueAt(row, 1).toString();
        
        String[] queries = {
            "SELECT er.resource_id, er.name, er.quantity, er.room_number " +
            "FROM Event_Resource er " +
            "JOIN Event_Resource_Relation err ON er.resource_id = err.resource_id " +
            "WHERE err.event_id = ?",
            
            "SELECT er.RESOURCE_ID, er.NAME, er.QUANTITY, er.ROOM_NUMBER " +
            "FROM EVENT_RESOURCE er " +
            "JOIN EVENT_RESOURCE_RELATION err ON er.RESOURCE_ID = err.RESOURCE_ID " +
            "WHERE err.EVENT_ID = ?"
        };
        
        String[] columns = {"Resource ID", "Name", "Quantity", "Room Number"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        
        boolean success = false;
        for (String query : queries) {
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, eventId);
                ResultSet rs = pstmt.executeQuery();
                
                int count = 0;
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt(1),
                        rs.getString(2),
                        rs.getInt(3),
                        rs.getString(4)
                    });
                    count++;
                }
                
                JTable resourceTable = new JTable(model);
                resourceTable.setRowHeight(25);
                JScrollPane scrollPane = new JScrollPane(resourceTable);
                scrollPane.setPreferredSize(new Dimension(600, 300));
                
                if (count == 0) {
                    JOptionPane.showMessageDialog(this,
                        "No resources are currently assigned to this event.",
                        "Resources for: " + eventName,
                        JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, scrollPane,
                        "Resources for: " + eventName, JOptionPane.INFORMATION_MESSAGE);
                }
                
                success = true;
                break;
                
            } catch (SQLException e) {
                continue;
            }
        }
        
        if (!success) {
            JOptionPane.showMessageDialog(this, 
                "Error loading resources for this event.",
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void addParticipantToEvent(JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select an event first.");
            return;
        }
        
        int eventId = (int) table.getModel().getValueAt(row, 0);
        String eventName = table.getModel().getValueAt(row, 1).toString();
        
        // Ask user: existing or new participant?
        String[] options = {"Select Existing Participant", "Create New Participant"};
        int choice = JOptionPane.showOptionDialog(this,
            "How would you like to add a participant to: " + eventName + "?",
            "Add Participant",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.QUESTION_MESSAGE,
            null,
            options,
            options[0]);
        
        if (choice == 0) {
            // Select existing participant
            addExistingParticipantToEvent(eventId, eventName);
        } else if (choice == 1) {
            // Create new participant and register
            createAndRegisterNewParticipant(eventId, eventName);
        }
    }
    
    private void addExistingParticipantToEvent(int eventId, String eventName) {
        // Get list of all participants
        String query = "SELECT roll_number, name, email FROM Participant ORDER BY roll_number";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            java.util.ArrayList<String> participantList = new java.util.ArrayList<>();
            java.util.HashMap<String, String> participantMap = new java.util.HashMap<>();
            
            while (rs.next()) {
                String rollNo = rs.getString("roll_number");
                String name = rs.getString("name");
                String email = rs.getString("email");
                String displayText = rollNo + " - " + name + " (" + email + ")";
                participantList.add(displayText);
                participantMap.put(displayText, rollNo);
            }
            
            if (participantList.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                    "No participants found in the database.\n" +
                    "Please create a new participant instead.",
                    "No Participants",
                    JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            
            // Create selection dialog
            JComboBox<String> participantCombo = new JComboBox<>(participantList.toArray(new String[0]));
            participantCombo.setPreferredSize(new Dimension(400, 25));
            
            JPanel panel = new JPanel(new GridLayout(2, 1, 10, 10));
            panel.add(new JLabel("Select Participant to add to: " + eventName));
            panel.add(participantCombo);
            
            int result = JOptionPane.showConfirmDialog(this, panel,
                "Add Existing Participant", JOptionPane.OK_CANCEL_OPTION);
            
            if (result == JOptionPane.OK_OPTION) {
                String selectedDisplay = (String) participantCombo.getSelectedItem();
                String rollNo = participantMap.get(selectedDisplay);
                
                // Check if already registered
                String checkQuery = "SELECT COUNT(*) FROM Participant_Event WHERE roll_number = ? AND event_id = ?";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkQuery)) {
                    checkStmt.setString(1, rollNo);
                    checkStmt.setInt(2, eventId);
                    ResultSet checkRs = checkStmt.executeQuery();
                    
                    if (checkRs.next() && checkRs.getInt(1) > 0) {
                        JOptionPane.showMessageDialog(this,
                            "This participant is already registered for this event!",
                            "Already Registered",
                            JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                }
                
                // Add participant to event
                String insertQuery = "INSERT INTO Participant_Event (roll_number, event_id) VALUES (?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                    pstmt.setString(1, rollNo);
                    pstmt.setInt(2, eventId);
                    
                    pstmt.executeUpdate();
                    conn.commit();
                   
                    JOptionPane.showMessageDialog(this,
                        "Participant successfully added to " + eventName + "!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                    
                } catch (SQLException e) {
                    try { conn.rollback(); } catch (SQLException ex) { }
                    JOptionPane.showMessageDialog(this,
                        "Error adding participant: " + e.getMessage(),
                        "Database Error",
                        JOptionPane.ERROR_MESSAGE);
                }
            }
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Error loading participants: " + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void createAndRegisterNewParticipant(int eventId, String eventName) {
        JTextField tfRollNo = new JTextField(20);
        JTextField tfName = new JTextField(20);
        JTextField tfEmail = new JTextField(20);
        
        JPanel panel = new JPanel(new GridLayout(4, 2, 10, 10));
        panel.add(new JLabel("Roll Number:"));
        panel.add(tfRollNo);
        panel.add(new JLabel("Name:"));
        panel.add(tfName);
        panel.add(new JLabel("Email:"));
        panel.add(tfEmail);
        panel.add(new JLabel(""));
        panel.add(new JLabel("(Will be registered for: " + eventName + ")"));
        
        int result = JOptionPane.showConfirmDialog(this, panel,
            "Create New Participant & Register for Event", JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String rollNo = tfRollNo.getText().trim();
            String name = tfName.getText().trim();
            String email = tfEmail.getText().trim();
            
            if (rollNo.isEmpty() || name.isEmpty() || email.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                    "All fields are required!",
                    "Input Error",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            try {
                // First, create the participant
                String insertParticipant = "INSERT INTO Participant (roll_number, name, email) VALUES (?, ?, ?)";
                try (PreparedStatement pstmt1 = conn.prepareStatement(insertParticipant)) {
                    pstmt1.setString(1, rollNo);
                    pstmt1.setString(2, name);
                    pstmt1.setString(3, email);
                    pstmt1.executeUpdate();
                }
                
                // Then, register them for the event
                String insertRegistration = "INSERT INTO Participant_Event (roll_number, event_id) VALUES (?, ?)";
                try (PreparedStatement pstmt2 = conn.prepareStatement(insertRegistration)) {
                    pstmt2.setString(1, rollNo);
                    pstmt2.setInt(2, eventId);
                    pstmt2.executeUpdate();
                }
                
                conn.commit();
                
                JOptionPane.showMessageDialog(this,
                    "Success!\n\n" +
                    "✓ New participant created: " + name + "\n" +
                    "✓ Registered for event: " + eventName,
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE);
                
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ex) { }
                
                String errorMsg = e.getMessage();
                if (errorMsg.contains("unique constraint") || errorMsg.contains("duplicate")) {
                    JOptionPane.showMessageDialog(this,
                        "A participant with roll number '" + rollNo + "' already exists!\n" +
                        "Please use a different roll number or select the existing participant.",
                        "Duplicate Roll Number",
                        JOptionPane.ERROR_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this,
                        "Error: " + errorMsg,
                        "Database Error",
                        JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }
    
    private void declareEventWinner(JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select an event first.");
            return;
        }
        
        int eventId = (int) table.getModel().getValueAt(row, 0);
        String eventName = table.getModel().getValueAt(row, 1).toString();
        
        // Get participants registered for this event
        String query = "SELECT p.roll_number, p.name, p.email " +
                      "FROM Participant p " +
                      "JOIN Participant_Event pe ON p.roll_number = pe.roll_number " +
                      "WHERE pe.event_id = ? " +
                      "ORDER BY p.roll_number";
        
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, eventId);
            ResultSet rs = pstmt.executeQuery();
            
            java.util.ArrayList<String> participantList = new java.util.ArrayList<>();
            java.util.HashMap<String, String> participantMap = new java.util.HashMap<>();
            
            while (rs.next()) {
                String rollNo = rs.getString("roll_number");
                String name = rs.getString("name");
                String email = rs.getString("email");
                String displayText = rollNo + " - " + name + " (" + email + ")";
                participantList.add(displayText);
                participantMap.put(displayText, rollNo);
            }
            
            if (participantList.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                    "No participants are registered for this event!\n" +
                    "Please add participants first before declaring winners.",
                    "No Participants",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            // Create selection dialog
            JComboBox<String> participantCombo = new JComboBox<>(participantList.toArray(new String[0]));
            participantCombo.setPreferredSize(new Dimension(400, 25));
            
            JPanel panel = new JPanel(new GridLayout(2, 1, 10, 10));
            panel.add(new JLabel("Select Winner for: " + eventName));
            panel.add(participantCombo);
            
            int result = JOptionPane.showConfirmDialog(this, panel,
                "Declare Event Winner", JOptionPane.OK_CANCEL_OPTION);
            
            if (result == JOptionPane.OK_OPTION) {
                String selectedDisplay = (String) participantCombo.getSelectedItem();
                String rollNo = participantMap.get(selectedDisplay);
                
                // Generate winner_id automatically
                String maxIdQuery = "SELECT NVL(MAX(winner_id), 0) + 1 AS next_id FROM Winner_List";
                int winnerId = 1;
                
                try (Statement stmt = conn.createStatement();
                     ResultSet maxRs = stmt.executeQuery(maxIdQuery)) {
                    if (maxRs.next()) {
                        winnerId = maxRs.getInt("next_id");
                    }
                }
                
                // Check if already a winner
                String checkQuery = "SELECT COUNT(*) FROM Winner_List WHERE roll_number = ?";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkQuery)) {
                    checkStmt.setString(1, rollNo);
                    ResultSet checkRs = checkStmt.executeQuery();
                    
                    if (checkRs.next() && checkRs.getInt(1) > 0) {
                        int confirm = JOptionPane.showConfirmDialog(this,
                            "This participant is already in the Winners list!\n" +
                            "Do you want to add them as a winner again for this event?",
                            "Already a Winner",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE);
                        
                        if (confirm != JOptionPane.YES_OPTION) {
                            return;
                        }
                    }
                }
                
                // Add to Winner_List
                String insertQuery = "INSERT INTO Winner_List (winner_id, roll_number) VALUES (?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertQuery)) {
                    insertStmt.setInt(1, winnerId);
                    insertStmt.setString(2, rollNo);
                    insertStmt.executeUpdate();
                    conn.commit();
                    
                    // Get winner name for confirmation
                    String nameQuery = "SELECT name FROM Participant WHERE roll_number = ?";
                    String winnerName = "";
                    try (PreparedStatement nameStmt = conn.prepareStatement(nameQuery)) {
                        nameStmt.setString(1, rollNo);
                        ResultSet nameRs = nameStmt.executeQuery();
                        if (nameRs.next()) {
                            winnerName = nameRs.getString("name");
                        }
                    }
                    
                    JOptionPane.showMessageDialog(this,
                        "🏆 Winner Declared! 🏆\n\n" +
                        "Event: " + eventName + "\n" +
                        "Winner: " + winnerName + " (" + rollNo + ")\n\n" +
                        "Winner has been added to the Winners List!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                    
                } catch (SQLException e) {
                    try { conn.rollback(); } catch (SQLException ex) { }
                    JOptionPane.showMessageDialog(this,
                        "Error declaring winner: " + e.getMessage(),
                        "Database Error",
                        JOptionPane.ERROR_MESSAGE);
                }
            }
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Error loading participants: " + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    // ==================== PARTICIPANTS PANEL ====================
    private JPanel createParticipantsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JLabel titleLabel = new JLabel("PARTICIPANT MANAGEMENT", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        
        String[] columns = {"Roll Number", "Name", "Email"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        JTable table = new JTable(model);
        table.setRowHeight(25);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        JScrollPane scrollPane = new JScrollPane(table);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        buttonPanel.setBackground(new Color(240, 240, 240));
        
        JButton btnAdd = createStyledButton("Add Participant", new Color(46, 204, 113));
        JButton btnUpdate = createStyledButton("Update Info", new Color(52, 152, 219));
        JButton btnDelete = createStyledButton("Delete", new Color(231, 76, 60));
        JButton btnRefresh = createStyledButton("Refresh", new Color(149, 165, 166));
        JButton btnRegister = createStyledButton("Register for Event", new Color(241, 196, 15));
        
        buttonPanel.add(btnAdd);
        buttonPanel.add(btnUpdate);
        buttonPanel.add(btnDelete);
        buttonPanel.add(btnRefresh);
        buttonPanel.add(btnRegister);
        
        btnAdd.addActionListener(e -> addParticipantToDB(model));
        btnUpdate.addActionListener(e -> updateParticipantInDB(table, model));
        btnDelete.addActionListener(e -> deleteParticipantFromDB(table, model));
        btnRefresh.addActionListener(e -> loadParticipantsFromDB(model));
        btnRegister.addActionListener(e -> registerParticipantForEvent(table));
        
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(titleLabel, BorderLayout.NORTH);
        topPanel.add(buttonPanel, BorderLayout.CENTER);
        
        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        loadParticipantsFromDB(model);
        
        return panel;
    }
    
    private void loadParticipantsFromDB(DefaultTableModel model) {
        model.setRowCount(0);
        String query = "SELECT roll_number, name, email FROM Participant ORDER BY roll_number";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getString("roll_number"),
                    rs.getString("name"),
                    rs.getString("email")
                });
            }
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, 
                "Error loading participants: " + e.getMessage(), 
                "Database Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void addParticipantToDB(DefaultTableModel model) {
        JTextField tfRoll = new JTextField(20);
        JTextField tfName = new JTextField(20);
        JTextField tfEmail = new JTextField(20);
        
        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.add(new JLabel("Roll Number:"));
        panel.add(tfRoll);
        panel.add(new JLabel("Name:"));
        panel.add(tfName);
        panel.add(new JLabel("Email:"));
        panel.add(tfEmail);
        
        int result = JOptionPane.showConfirmDialog(this, panel,
            "Add New Participant", JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String insertQuery = "INSERT INTO Participant VALUES (?, ?, ?)";
            
            try (PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                pstmt.setString(1, tfRoll.getText().trim());
                pstmt.setString(2, tfName.getText().trim());
                pstmt.setString(3, tfEmail.getText().trim());
                
                pstmt.executeUpdate();
                conn.commit();
                
                JOptionPane.showMessageDialog(this, "Participant added successfully!");
                loadParticipantsFromDB(model);
                
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, 
                    "Error adding participant: " + e.getMessage(), 
                    "Database Error", 
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void updateParticipantInDB(JTable table, DefaultTableModel model) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a participant.");
            return;
        }
        
        String rollNo = model.getValueAt(row, 0).toString();
        
        JTextField tfName = new JTextField(model.getValueAt(row, 1).toString(), 20);
        JTextField tfEmail = new JTextField(model.getValueAt(row, 2).toString(), 20);
        
        JPanel panel = new JPanel(new GridLayout(2, 2, 10, 10));
        panel.add(new JLabel("Name:"));
        panel.add(tfName);
        panel.add(new JLabel("Email:"));
        panel.add(tfEmail);
        
        int result = JOptionPane.showConfirmDialog(this, panel,
            "Update Participant", JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String updateQuery = "UPDATE Participant SET name = ?, email = ? WHERE roll_number = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
                pstmt.setString(1, tfName.getText().trim());
                pstmt.setString(2, tfEmail.getText().trim());
                pstmt.setString(3, rollNo);
                
                pstmt.executeUpdate();
                conn.commit();
                
                JOptionPane.showMessageDialog(this, "Participant updated successfully!");
                loadParticipantsFromDB(model);
                
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, 
                    "Error updating participant: " + e.getMessage(), 
                    "Database Error", 
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void deleteParticipantFromDB(JTable table, DefaultTableModel model) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a participant.");
            return;
        }
        
        String rollNo = model.getValueAt(row, 0).toString();
        String name = model.getValueAt(row, 1).toString();
        
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete: " + name + "?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                String deleteRelations = "DELETE FROM Participant_Event WHERE roll_number = ?";
                PreparedStatement pstmt1 = conn.prepareStatement(deleteRelations);
                pstmt1.setString(1, rollNo);
                pstmt1.executeUpdate();
                
                String deleteParticipant = "DELETE FROM Participant WHERE roll_number = ?";
                PreparedStatement pstmt2 = conn.prepareStatement(deleteParticipant);
                pstmt2.setString(1, rollNo);
                pstmt2.executeUpdate();
                
                conn.commit();
                
                JOptionPane.showMessageDialog(this, "Participant deleted successfully!");
                loadParticipantsFromDB(model);
                
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, 
                    "Error deleting participant: " + e.getMessage(), 
                    "Database Error", 
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void registerParticipantForEvent(JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a participant.");
            return;
        }
        
        String rollNo = table.getModel().getValueAt(row, 0).toString();
        String name = table.getModel().getValueAt(row, 1).toString();
        
        JTextField tfEventID = new JTextField(20);
        JPanel panel = new JPanel(new GridLayout(1, 2, 10, 10));
        panel.add(new JLabel("Event ID:"));
        panel.add(tfEventID);
        
        int result = JOptionPane.showConfirmDialog(this, panel,
            "Register " + name + " for Event", JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String insertQuery = "INSERT INTO Participant_Event VALUES (?, ?)";
            
            try (PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                pstmt.setString(1, rollNo);
                pstmt.setInt(2, Integer.parseInt(tfEventID.getText().trim()));
                
                pstmt.executeUpdate();
                conn.commit();
                
                JOptionPane.showMessageDialog(this, name + " registered successfully!");
                
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, 
                    "Error registering: " + e.getMessage(), 
                    "Database Error", 
                    JOptionPane.ERROR_MESSAGE);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, 
                    "Please enter a valid Event ID!", 
                    "Input Error", 
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    // ==================== ORGANIZERS PANEL ====================
    private JPanel createOrganizersPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JLabel titleLabel = new JLabel("ORGANIZER MANAGEMENT", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        
        String[] columns = {"Organizer ID", "Name", "Admin ID"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        JTable table = new JTable(model);
        table.setRowHeight(25);
        JScrollPane scrollPane = new JScrollPane(table);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        JButton btnRefresh = createStyledButton("Refresh", new Color(149, 165, 166));
        buttonPanel.add(btnRefresh);
        
        btnRefresh.addActionListener(e -> loadOrganizersFromDB(model));
        
        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        loadOrganizersFromDB(model);
        return panel;
    }
    
    private void loadOrganizersFromDB(DefaultTableModel model) {
        model.setRowCount(0);
        String query = "SELECT organizer_id, name, admin_id FROM Organizer ORDER BY organizer_id";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("organizer_id"),
                    rs.getString("name"),
                    rs.getInt("admin_id")
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading organizers: " + e.getMessage());
        }
    }
    
    // ==================== WINNERS PANEL ====================
    private JPanel createWinnersPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JLabel titleLabel = new JLabel("WINNERS LIST", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        
        String[] columns = {"Winner ID", "Roll Number", "Name"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        JTable table = new JTable(model);
        table.setRowHeight(25);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        JScrollPane scrollPane = new JScrollPane(table);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        buttonPanel.setBackground(new Color(240, 240, 240));
        
        JButton btnAdd = createStyledButton("Add Winner", new Color(46, 204, 113));
        JButton btnDelete = createStyledButton("Remove Winner", new Color(231, 76, 60));
        JButton btnRefresh = createStyledButton("Refresh", new Color(149, 165, 166));
        JButton btnViewEvents = createStyledButton("View Winner's Events", new Color(155, 89, 182));
        
        buttonPanel.add(btnAdd);
        buttonPanel.add(btnDelete);
        buttonPanel.add(btnRefresh);
        buttonPanel.add(btnViewEvents);
        
        btnAdd.addActionListener(e -> addWinnerToDB(model));
        btnDelete.addActionListener(e -> deleteWinnerFromDB(table, model));
        btnRefresh.addActionListener(e -> loadWinnersFromDB(model));
        btnViewEvents.addActionListener(e -> viewWinnerEvents(table));
        
        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        loadWinnersFromDB(model);
        return panel;
    }
    
    private void loadWinnersFromDB(DefaultTableModel model) {
        model.setRowCount(0);
        String query = "SELECT w.winner_id, w.roll_number, p.name " +
                      "FROM Winner_List w JOIN Participant p ON w.roll_number = p.roll_number";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("winner_id"),
                    rs.getString("roll_number"),
                    rs.getString("name")
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading winners: " + e.getMessage());
        }
    }
    
    private void addWinnerToDB(DefaultTableModel model) {
        JTextField tfWinnerID = new JTextField(20);
        JTextField tfRollNo = new JTextField(20);
        
        JPanel panel = new JPanel(new GridLayout(2, 2, 10, 10));
        panel.add(new JLabel("Winner ID:"));
        panel.add(tfWinnerID);
        panel.add(new JLabel("Roll Number:"));
        panel.add(tfRollNo);
        
        int result = JOptionPane.showConfirmDialog(this, panel, "Add Winner", JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String insertQuery = "INSERT INTO Winner_List VALUES (?, ?)";
            
            try (PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                pstmt.setInt(1, Integer.parseInt(tfWinnerID.getText().trim()));
                pstmt.setString(2, tfRollNo.getText().trim());
                pstmt.executeUpdate();
                conn.commit();
                
                JOptionPane.showMessageDialog(this, "Winner added successfully!");
                loadWinnersFromDB(model);
                
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, "Error adding winner: " + e.getMessage());
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Please enter valid numbers!");
            }
        }
    }
    
    private void deleteWinnerFromDB(JTable table, DefaultTableModel model) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a winner to remove.");
            return;
        }
        
        int winnerId = (int) model.getValueAt(row, 0);
        String rollNo = model.getValueAt(row, 1).toString();
        String name = model.getValueAt(row, 2).toString();
        
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to remove " + name + " from the winners list?",
            "Confirm Remove", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        
        if (confirm == JOptionPane.YES_OPTION) {
            String deleteQuery = "DELETE FROM Winner_List WHERE winner_id = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(deleteQuery)) {
                pstmt.setInt(1, winnerId);
                pstmt.executeUpdate();
                conn.commit();
                
                JOptionPane.showMessageDialog(this, "Winner removed successfully!");
                loadWinnersFromDB(model);
                
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, "Error removing winner: " + e.getMessage());
            }
        }
    }
    
    private void viewWinnerEvents(JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a winner to view their events.");
            return;
        }
        
        String rollNo = table.getModel().getValueAt(row, 1).toString();
        String winnerName = table.getModel().getValueAt(row, 2).toString();
        
        // Get all events this winner participated in
        String[] queries = {
            "SELECT e.event_id, e.event_name, e.event_date " +
            "FROM Event e " +
            "JOIN Participant_Event pe ON e.event_id = pe.event_id " +
            "WHERE pe.roll_number = ? " +
            "ORDER BY e.event_date DESC",
            
            "SELECT e.event_id, e.event_name, e.date AS event_date " +
            "FROM Event e " +
            "JOIN Participant_Event pe ON e.event_id = pe.event_id " +
            "WHERE pe.roll_number = ? " +
            "ORDER BY e.date DESC",
            
            "SELECT e.EVENT_ID, e.EVENT_NAME, e.EVENT_DATE " +
            "FROM EVENT e " +
            "JOIN PARTICIPANT_EVENT pe ON e.EVENT_ID = pe.EVENT_ID " +
            "WHERE pe.ROLL_NUMBER = ? " +
            "ORDER BY e.EVENT_DATE DESC"
        };
        
        String[] columns = {"Event ID", "Event Name", "Date"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        
        boolean success = false;
        for (String query : queries) {
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, rollNo);
                ResultSet rs = pstmt.executeQuery();
                
                int count = 0;
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt(1),
                        rs.getString(2),
                        rs.getDate(3)
                    });
                    count++;
                }
                
                JTable eventTable = new JTable(model);
                eventTable.setRowHeight(25);
                eventTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
                JScrollPane scrollPane = new JScrollPane(eventTable);
                scrollPane.setPreferredSize(new Dimension(600, 300));
                
                if (count == 0) {
                    JOptionPane.showMessageDialog(this,
                        winnerName + " hasn't participated in any events yet.",
                        "Events Won by: " + winnerName,
                        JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, scrollPane,
                        "🏆 Events by Winner: " + winnerName + " (Total: " + count + ")",
                        JOptionPane.INFORMATION_MESSAGE);
                }
                
                success = true;
                break;
                
            } catch (SQLException e) {
                continue;
            }
        }
        
        if (!success) {
            JOptionPane.showMessageDialog(this,
                "Error loading events for this winner.",
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    // ==================== RESOURCES PANEL ====================
    private JPanel createResourcesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JLabel titleLabel = new JLabel("RESOURCE MANAGEMENT", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        
        String[] columns = {"Resource ID", "Name", "Quantity", "Room Number"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        JTable table = new JTable(model);
        table.setRowHeight(25);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        JScrollPane scrollPane = new JScrollPane(table);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        buttonPanel.setBackground(new Color(240, 240, 240));
        
        JButton btnAdd = createStyledButton("Add Resource", new Color(46, 204, 113));
        JButton btnUpdate = createStyledButton("Update Resource", new Color(52, 152, 219));
        JButton btnDelete = createStyledButton("Delete Resource", new Color(231, 76, 60));
        JButton btnRefresh = createStyledButton("Refresh", new Color(149, 165, 166));
        JButton btnLinkToEvent = createStyledButton("Link to Event", new Color(241, 196, 15));
        JButton btnViewEvents = createStyledButton("View Events Using This", new Color(155, 89, 182));
        
        buttonPanel.add(btnAdd);
        buttonPanel.add(btnUpdate);
        buttonPanel.add(btnDelete);
        buttonPanel.add(btnRefresh);
        buttonPanel.add(btnLinkToEvent);
        buttonPanel.add(btnViewEvents);
        
        btnAdd.addActionListener(e -> addResourceToDB(model));
        btnUpdate.addActionListener(e -> updateResourceInDB(table, model));
        btnDelete.addActionListener(e -> deleteResourceFromDB(table, model));
        btnRefresh.addActionListener(e -> loadResourcesFromDB(model));
        btnLinkToEvent.addActionListener(e -> linkResourceToEvent(table));
        btnViewEvents.addActionListener(e -> viewResourceEvents(table));
        
        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        loadResourcesFromDB(model);
        return panel;
    }
    
    private void loadResourcesFromDB(DefaultTableModel model) {
        model.setRowCount(0);
        
        // Try both possible table names
        String[] queries = {
            "SELECT resource_id, name, quantity, room_number FROM Event_Resource ORDER BY resource_id",
            "SELECT resource_id, name, quantity, room_number FROM EVENT_RESOURCE ORDER BY resource_id",
            "SELECT RESOURCE_ID, NAME, QUANTITY, ROOM_NUMBER FROM EVENT_RESOURCE ORDER BY RESOURCE_ID"
        };
        
        boolean success = false;
        for (String query : queries) {
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                
                int count = 0;
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt(1),      // resource_id
                        rs.getString(2),   // name
                        rs.getInt(3),      // quantity
                        rs.getString(4)    // room_number
                    });
                    count++;
                }
                
                System.out.println("✓ Loaded " + count + " resources from Event_Resource table");
                success = true;
                break;
                
            } catch (SQLException e) {
                // Try next query variant
                continue;
            }
        }
        
        if (!success) {
            JOptionPane.showMessageDialog(this, 
                "Error loading resources. Table 'Event_Resource' not found or empty.",
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void addResourceToDB(DefaultTableModel model) {
        JTextField tfResourceID = new JTextField(20);
        JTextField tfName = new JTextField(20);
        JTextField tfQuantity = new JTextField(20);
        JTextField tfRoomNumber = new JTextField(20);
        
        JPanel panel = new JPanel(new GridLayout(4, 2, 10, 10));
        panel.add(new JLabel("Resource ID:"));
        panel.add(tfResourceID);
        panel.add(new JLabel("Resource Name:"));
        panel.add(tfName);
        panel.add(new JLabel("Quantity:"));
        panel.add(tfQuantity);
        panel.add(new JLabel("Room Number:"));
        panel.add(tfRoomNumber);
        
        int result = JOptionPane.showConfirmDialog(this, panel,
            "Add New Resource", JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String[] insertQueries = {
                "INSERT INTO Event_Resource (resource_id, name, quantity, room_number) VALUES (?, ?, ?, ?)",
                "INSERT INTO EVENT_RESOURCE (RESOURCE_ID, NAME, QUANTITY, ROOM_NUMBER) VALUES (?, ?, ?, ?)"
            };
            
            boolean success = false;
            for (String insertQuery : insertQueries) {
                try (PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                    pstmt.setInt(1, Integer.parseInt(tfResourceID.getText().trim()));
                    pstmt.setString(2, tfName.getText().trim());
                    pstmt.setInt(3, Integer.parseInt(tfQuantity.getText().trim()));
                    pstmt.setString(4, tfRoomNumber.getText().trim());
                    
                    pstmt.executeUpdate();
                    conn.commit();
                    
                    JOptionPane.showMessageDialog(this, "Resource added successfully!");
                    loadResourcesFromDB(model);
                    success = true;
                    break;
                    
                } catch (SQLException e) {
                    continue;
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, 
                        "Please enter valid numbers for Resource ID and Quantity!",
                        "Input Error",
                        JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            
            if (!success) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, 
                    "Error adding resource. Please check your database.",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void updateResourceInDB(JTable table, DefaultTableModel model) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a resource to update.");
            return;
        }
        
        int resourceId = (int) model.getValueAt(row, 0);
        String currentName = model.getValueAt(row, 1).toString();
        int currentQty = (int) model.getValueAt(row, 2);
        String currentRoom = model.getValueAt(row, 3).toString();
        
        JTextField tfName = new JTextField(currentName, 20);
        JTextField tfQuantity = new JTextField(String.valueOf(currentQty), 20);
        JTextField tfRoomNumber = new JTextField(currentRoom, 20);
        
        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.add(new JLabel("Resource Name:"));
        panel.add(tfName);
        panel.add(new JLabel("Quantity:"));
        panel.add(tfQuantity);
        panel.add(new JLabel("Room Number:"));
        panel.add(tfRoomNumber);
        
        int result = JOptionPane.showConfirmDialog(this, panel,
            "Update Resource", JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String[] updateQueries = {
                "UPDATE Event_Resource SET name = ?, quantity = ?, room_number = ? WHERE resource_id = ?",
                "UPDATE EVENT_RESOURCE SET NAME = ?, QUANTITY = ?, ROOM_NUMBER = ? WHERE RESOURCE_ID = ?"
            };
            
            boolean success = false;
            for (String updateQuery : updateQueries) {
                try (PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
                    pstmt.setString(1, tfName.getText().trim());
                    pstmt.setInt(2, Integer.parseInt(tfQuantity.getText().trim()));
                    pstmt.setString(3, tfRoomNumber.getText().trim());
                    pstmt.setInt(4, resourceId);
                    
                    pstmt.executeUpdate();
                    conn.commit();
                    
                    JOptionPane.showMessageDialog(this, "Resource updated successfully!");
                    loadResourcesFromDB(model);
                    success = true;
                    break;
                    
                } catch (SQLException e) {
                    continue;
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, 
                        "Please enter a valid number for Quantity!",
                        "Input Error",
                        JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            
            if (!success) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, 
                    "Error updating resource.",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void deleteResourceFromDB(JTable table, DefaultTableModel model) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a resource to delete.");
            return;
        }
        
        int resourceId = (int) model.getValueAt(row, 0);
        String resourceName = model.getValueAt(row, 1).toString();
        
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to delete resource: " + resourceName + "?",
            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                // Delete relations first
                String[] deleteRelQueries = {
                    "DELETE FROM Event_Resource_Relation WHERE resource_id = ?",
                    "DELETE FROM EVENT_RESOURCE_RELATION WHERE RESOURCE_ID = ?"
                };
                
                for (String query : deleteRelQueries) {
                    try {
                        PreparedStatement pstmt1 = conn.prepareStatement(query);
                        pstmt1.setInt(1, resourceId);
                        pstmt1.executeUpdate();
                        break;
                    } catch (SQLException e) {
                        continue;
                    }
                }
                
                // Delete the resource
                String[] deleteResQueries = {
                    "DELETE FROM Event_Resource WHERE resource_id = ?",
                    "DELETE FROM EVENT_RESOURCE WHERE RESOURCE_ID = ?"
                };
                
                boolean success = false;
                for (String query : deleteResQueries) {
                    try {
                        PreparedStatement pstmt2 = conn.prepareStatement(query);
                        pstmt2.setInt(1, resourceId);
                        int rowsAffected = pstmt2.executeUpdate();
                        
                        if (rowsAffected > 0) {
                            success = true;
                            break;
                        }
                    } catch (SQLException e) {
                        continue;
                    }
                }
                
                conn.commit();
                
                if (success) {
                    JOptionPane.showMessageDialog(this, 
                        "Resource deleted successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);
                    loadResourcesFromDB(model);
                }
                
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, 
                    "Error deleting resource: " + e.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void linkResourceToEvent(JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a resource to link.");
            return;
        }
        
        int resourceId = (int) table.getModel().getValueAt(row, 0);
        String resourceName = table.getModel().getValueAt(row, 1).toString();
        
        JTextField tfEventID = new JTextField(20);
        JPanel panel = new JPanel(new GridLayout(1, 2, 10, 10));
        panel.add(new JLabel("Event ID:"));
        panel.add(tfEventID);
        
        int result = JOptionPane.showConfirmDialog(this, panel,
            "Link " + resourceName + " to Event", JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String[] insertQueries = {
                "INSERT INTO Event_Resource_Relation (event_id, resource_id) VALUES (?, ?)",
                "INSERT INTO EVENT_RESOURCE_RELATION (EVENT_ID, RESOURCE_ID) VALUES (?, ?)"
            };
            
            boolean success = false;
            for (String insertQuery : insertQueries) {
                try (PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                    pstmt.setInt(1, Integer.parseInt(tfEventID.getText().trim()));
                    pstmt.setInt(2, resourceId);
                    
                    pstmt.executeUpdate();
                    conn.commit();
                    
                    JOptionPane.showMessageDialog(this, 
                        resourceName + " linked to event successfully!");
                    success = true;
                    break;
                    
                } catch (SQLException e) {
                    continue;
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, 
                        "Please enter a valid Event ID!",
                        "Input Error",
                        JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            
            if (!success) {
                try { conn.rollback(); } catch (SQLException ex) { }
                JOptionPane.showMessageDialog(this, 
                    "Error linking resource. Check if Event ID exists.",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void viewResourceEvents(JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a resource.");
            return;
        }
        
        int resourceId = (int) table.getModel().getValueAt(row, 0);
        String resourceName = table.getModel().getValueAt(row, 1).toString();
        
        String[] queries = {
            "SELECT e.event_id, e.event_name, e.event_date " +
            "FROM Event e " +
            "JOIN Event_Resource_Relation err ON e.event_id = err.event_id " +
            "WHERE err.resource_id = ?",
            
            "SELECT e.event_id, e.event_name, e.date AS event_date " +
            "FROM Event e " +
            "JOIN Event_Resource_Relation err ON e.event_id = err.event_id " +
            "WHERE err.resource_id = ?",
            
            "SELECT e.EVENT_ID, e.EVENT_NAME, e.EVENT_DATE " +
            "FROM EVENT e " +
            "JOIN EVENT_RESOURCE_RELATION err ON e.EVENT_ID = err.EVENT_ID " +
            "WHERE err.RESOURCE_ID = ?"
        };
        
        String[] columns = {"Event ID", "Event Name", "Date"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        
        boolean success = false;
        for (String query : queries) {
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, resourceId);
                ResultSet rs = pstmt.executeQuery();
                
                int count = 0;
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt(1),
                        rs.getString(2),
                        rs.getDate(3)
                    });
                    count++;
                }
                
                JTable eventTable = new JTable(model);
                eventTable.setRowHeight(25);
                JScrollPane scrollPane = new JScrollPane(eventTable);
                scrollPane.setPreferredSize(new Dimension(600, 300));
                
                if (count == 0) {
                    JOptionPane.showMessageDialog(this,
                        "No events are currently using this resource.",
                        "Events for: " + resourceName,
                        JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, scrollPane,
                        "Events using: " + resourceName, JOptionPane.INFORMATION_MESSAGE);
                }
                
                success = true;
                break;
                
            } catch (SQLException e) {
                continue;
            }
        }
        
        if (!success) {
            JOptionPane.showMessageDialog(this, 
                "Error loading events for this resource.",
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    // ==================== UTILITY METHODS ====================
    private JButton createStyledButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setBackground(color);
        button.setForeground(Color.BLACK);
        button.setFocusPainted(false);
        button.setFont(new Font("Arial", Font.BOLD, 12));
        button.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        button.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                button.setBackground(color.darker());
            }
            public void mouseExited(MouseEvent e) {
                button.setBackground(color);
            }
        });
        
        return button;
    }
    
    // ==================== MAIN METHOD ====================
    public static void main(String[] args) {
        try {
            // Load Oracle JDBC Driver
            Class.forName("oracle.jdbc.driver.OracleDriver");
            
            // Establish connection to Oracle XE
            conn = DriverManager.getConnection(URL, USER, PASS);
            conn.setAutoCommit(false); // Enable manual commit for transaction control
            
            System.out.println("✓ Database connected successfully to Oracle XE!");
            
            // Set Look and Feel
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            
        } catch (ClassNotFoundException e) {
            System.err.println("✗ Oracle JDBC Driver not found!");
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, 
                "Oracle JDBC Driver not found!\n\n" +
                "Please add ojdbc8.jar or ojdbc11.jar to your classpath.\n\n" +
                "Steps:\n" +
                "1. Download ojdbc jar from Oracle website\n" +
                "2. Add to project: Right-click project → Build Path → Add External JARs\n" +
                "3. Or add to lib folder and include in classpath", 
                "Driver Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        } catch (SQLException e) {
            System.err.println("✗ Database connection failed!");
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, 
                "Database connection failed!\n\n" +
                "Error: " + e.getMessage() + "\n\n" +
                "Please check:\n" +
                "1. Oracle Listener is running (lsnrctl start)\n" +
                "2. Oracle XE service is running\n" +
                "3. Connection details are correct:\n" +
                "   URL: " + URL + "\n" +
                "   User: " + USER, 
                "Connection Error", 
                JOptionPane.ERROR_MESSAGE);
            return;
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // Launch GUI
        SwingUtilities.invokeLater(() -> {
            EventManagementGUI gui = new EventManagementGUI();
            gui.setVisible(true);
        });
        
        // Add shutdown hook to close connection
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                if (conn != null && !conn.isClosed()) {
                    conn.close();
                    System.out.println("Database connection closed.");
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }));
    }
}

