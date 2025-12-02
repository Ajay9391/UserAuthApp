package com.example.auth;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ParkingGUI extends JFrame {
    private final long userId;
    private final String username;

    private JSpinner dateSpinner;
    private JComboBox<String> cbTimeSlots;
    private JButton btnBook, btnRefresh, btnCancel;
    private JTable tblBookings;
    private DefaultTableModel tblModel;

    // Example time slots (change as needed)
    private final String[] TIME_SLOTS = {
            "08:00-09:00", "09:00-10:00", "10:00-11:00", "11:00-12:00",
            "12:00-13:00", "13:00-14:00", "14:00-15:00", "15:00-16:00",
            "16:00-17:00", "17:00-18:00"
    };

    public ParkingGUI(String username) throws SQLException {
        this.username = username;
        this.userId = UserDAO.getUserIdByUsername(username);

        if (userId == -1) {
            throw new IllegalArgumentException("User not found: " + username);
        }

        setTitle("Parking System - " + username);
        setSize(760, 480);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        initComponents();
        loadUserBookings();
        setVisible(true);
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        // Top panel for booking controls
        JPanel top = new JPanel();
        top.setLayout(null);
        top.setPreferredSize(new Dimension(720, 120));

        JLabel lblDate = new JLabel("Date:");
        lblDate.setBounds(20, 15, 50, 25);
        top.add(lblDate);

        // Date spinner
        SpinnerDateModel dateModel = new SpinnerDateModel(new Date(), null, null, java.util.Calendar.DAY_OF_MONTH);
        dateSpinner = new JSpinner(dateModel);
        dateSpinner.setBounds(80, 15, 140, 25);
        JSpinner.DateEditor dateEditor = new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd");
        dateSpinner.setEditor(dateEditor);
        top.add(dateSpinner);

        JLabel lblTime = new JLabel("Time Slot:");
        lblTime.setBounds(240, 15, 80, 25);
        top.add(lblTime);

        cbTimeSlots = new JComboBox<>(TIME_SLOTS);
        cbTimeSlots.setBounds(320, 15, 160, 25);
        top.add(cbTimeSlots);

        btnBook = new JButton("Book Slot");
        btnBook.setBounds(500, 15, 120, 25);
        top.add(btnBook);

        btnRefresh = new JButton("Refresh");
        btnRefresh.setBounds(500, 50, 120, 25);
        top.add(btnRefresh);

        JLabel lblInfo = new JLabel("<html><i>Select a date & time then click Book Slot. Select a booking row and click Cancel Booking to remove it.</i></html>");
        lblInfo.setBounds(20, 60, 460, 40);
        top.add(lblInfo);

        add(top, BorderLayout.NORTH);

        // Table for bookings
        tblModel = new DefaultTableModel(new Object[]{"Booking ID", "Date", "Time Slot", "Booked At"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // read-only
            }
        };
        tblBookings = new JTable(tblModel);
        JScrollPane sp = new JScrollPane(tblBookings);
        add(sp, BorderLayout.CENTER);

        // Bottom panel with cancel button
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnCancel = new JButton("Cancel Booking");
        bottom.add(btnCancel);
        add(bottom, BorderLayout.SOUTH);

        // Actions
        btnBook.addActionListener(e -> bookSlot());
        btnRefresh.addActionListener(e -> loadUserBookings());
        btnCancel.addActionListener(e -> cancelSelectedBooking());

        // Double-click booking to fill selection (optional)
        tblBookings.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int r = tblBookings.getSelectedRow();
                    if (r >= 0) {
                        String dateStr = (String) tblModel.getValueAt(r, 1);
                        String time = (String) tblModel.getValueAt(r, 2);
                        try {
                            Date d = new SimpleDateFormat("yyyy-MM-dd").parse(dateStr);
                            dateSpinner.setValue(d);
                            cbTimeSlots.setSelectedItem(time);
                        } catch (Exception ex) {
                            // ignore parse errors
                        }
                    }
                }
            }
        });
    }

    private void bookSlot() {
        Date selectedDate = (Date) dateSpinner.getValue();
        java.sql.Date sqlDate = new java.sql.Date(truncateTime(selectedDate).getTime());
        String timeSlot = (String) cbTimeSlots.getSelectedItem();

        // Check if slot already taken (strict policy: disallow duplicate)
        String checkSql = "SELECT COUNT(*) FROM bookings WHERE slot_date = ? AND slot_time = ?";
        String insertSql = "INSERT INTO bookings (user_id, slot_date, slot_time, created_at) VALUES (?, ?, ?, SYSDATE)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement checkPs = con.prepareStatement(checkSql)) {

            checkPs.setDate(1, sqlDate);
            checkPs.setString(2, timeSlot);
            try (ResultSet rs = checkPs.executeQuery()) {
                rs.next();
                int count = rs.getInt(1);
                if (count > 0) {
                    JOptionPane.showMessageDialog(this, "This slot is already booked. Choose another slot.");
                    return;
                }
            }

            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                ps.setLong(1, userId);
                ps.setDate(2, sqlDate);
                ps.setString(3, timeSlot);
                int rows = ps.executeUpdate();
                if (rows > 0) {
                    JOptionPane.showMessageDialog(this, "Slot booked successfully.");
                    loadUserBookings();
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to book slot.");
                }
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error booking slot: " + ex.getMessage());
        }
    }

    private void cancelSelectedBooking() {
        int r = tblBookings.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Please select a booking to cancel.");
            return;
        }
        Object idObj = tblModel.getValueAt(r, 0);
        long bookingId;
        if (idObj instanceof Number) bookingId = ((Number) idObj).longValue();
        else bookingId = Long.parseLong(idObj.toString());

        String deleteSql = "DELETE FROM bookings WHERE id = ? AND user_id = ?";

        int confirm = JOptionPane.showConfirmDialog(this, "Are you sure to cancel booking ID " + bookingId + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(deleteSql)) {
            ps.setLong(1, bookingId);
            ps.setLong(2, userId);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                JOptionPane.showMessageDialog(this, "Booking cancelled.");
                loadUserBookings();
            } else {
                JOptionPane.showMessageDialog(this, "Cannot cancel booking (maybe it belongs to another user).");
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error cancelling booking: " + ex.getMessage());
        }
    }

    private void loadUserBookings() {
        String sql = "SELECT id, slot_date, slot_time, created_at FROM bookings WHERE user_id = ? ORDER BY slot_date, slot_time";
        tblModel.setRowCount(0);
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
        SimpleDateFormat dtf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long id = rs.getLong("id");
                    Date d = rs.getDate("slot_date");
                    String dateStr = d != null ? df.format(d) : "";
                    String time = rs.getString("slot_time");
                    Timestamp created = rs.getTimestamp("created_at");
                    String createdStr = created != null ? dtf.format(created) : "";
                    tblModel.addRow(new Object[]{id, dateStr, time, createdStr});
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading bookings: " + ex.getMessage());
        }
    }

    // truncate time part of java.util.Date
    private Date truncateTime(Date d) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(d);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        return cal.getTime();
    }
}
