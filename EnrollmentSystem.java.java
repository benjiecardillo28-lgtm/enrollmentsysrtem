
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class EnrollmentSystem extends JFrame {

    private static final String DB_PATH = "C:\\Users\\sjit\\Documents\\myDB.accdb";
    private static final String DB_URL
            = "jdbc:ucanaccess://" + DB_PATH + ";memory=true";

    private static final Color BG = new Color(15, 23, 42);
    private static final Color PANEL_BG = new Color(30, 41, 59);
    private static final Color ACCENT = new Color(56, 189, 248);
    private static final Color ACCENT2 = new Color(99, 102, 241);
    private static final Color TEXT = new Color(226, 232, 240);
    private static final Color SUBTEXT = new Color(148, 163, 184);
    private static final Color CARD_BG = new Color(51, 65, 85);
    private static final Color SUCCESS = new Color(34, 197, 94);
    private static final Color DANGER = new Color(239, 68, 68);

    private JTextField txtID, txtUsername, txtFirstName, txtMiddleName, txtLastName;
    private JPasswordField txtPassword;
    private JTable table;
    private DefaultTableModel tableModel;
    private JLabel statusLabel;
    private Connection conn;

    public EnrollmentSystem() {
        super("Student Enrollment System");
        initDB();
        buildUI();
        loadRecords();
    }

    private void initDB() {
        try {
            Class.forName("net.ucanaccess.jdbc.UcanaccessDriver");
            conn = DriverManager.getConnection(DB_URL);
            setStatus("Connected to database.", SUCCESS);
        } catch (ClassNotFoundException | SQLException e) {
            setStatus("DB Error: " + e.getMessage(), DANGER);
        }
    }

    private void buildUI() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(PANEL_BG);
        p.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JLabel title = new JLabel("ENROLLMENT SYSTEM");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(ACCENT);

        JLabel sub = new JLabel("Manage student records");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(SUBTEXT);

        JPanel left = new JPanel(new GridLayout(2, 1, 0, 2));
        left.setOpaque(false);
        left.add(title);
        left.add(sub);
        p.add(left, BorderLayout.WEST);
        return p;
    }

    private JSplitPane buildCenter() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildFormPanel(), buildTablePanel());
        split.setDividerLocation(340);
        split.setDividerSize(4);
        split.setBorder(null);
        split.setBackground(BG);
        return split;
    }

    private JPanel buildFormPanel() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(BG);
        outer.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 8));

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(PANEL_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_BG, 1, true),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));

        JLabel formTitle = new JLabel("Student Information");
        formTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        formTitle.setForeground(TEXT);
        formTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(formTitle);
        card.add(Box.createVerticalStrut(16));

        // --- Fields ---
        txtID = addField(card, "ID (auto)");
        txtID.setEditable(false);
        txtID.setBackground(CARD_BG);
        txtUsername = addField(card, "Username");
        txtPassword = addPassField(card, "Password");
        txtFirstName = addField(card, "First Name");
        txtMiddleName = addField(card, "Middle Name");
        txtLastName = addField(card, "Last Name");

        card.add(Box.createVerticalStrut(20));

        // --- Buttons ---
        JPanel btnRow1 = new JPanel(new GridLayout(1, 2, 8, 0));
        btnRow1.setOpaque(false);
        btnRow1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnRow1.add(styledBtn("Enroll", ACCENT, e -> enroll()));
        btnRow1.add(styledBtn("Update", ACCENT2, e -> update()));
        card.add(btnRow1);
        card.add(Box.createVerticalStrut(8));

        JPanel btnRow2 = new JPanel(new GridLayout(1, 2, 8, 0));
        btnRow2.setOpaque(false);
        btnRow2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnRow2.add(styledBtn("Delete", DANGER, e -> delete()));
        btnRow2.add(styledBtn("Clear", CARD_BG, e -> clearForm()));
        card.add(btnRow2);

        outer.add(card, BorderLayout.NORTH);
        return outer;
    }

    private JPanel buildTablePanel() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(BG);
        outer.setBorder(BorderFactory.createEmptyBorder(16, 8, 16, 16));

        // Search bar
        JPanel searchRow = new JPanel(new BorderLayout(8, 0));
        searchRow.setOpaque(false);
        searchRow.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        JTextField search = styledField();
        search.putClientProperty("JTextField.placeholderText", "Search...");
        JLabel searchLbl = new JLabel("🔍");
        searchLbl.setForeground(SUBTEXT);
        searchRow.add(searchLbl, BorderLayout.WEST);
        searchRow.add(search, BorderLayout.CENTER);

        search.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                filterTable(search.getText());
            }
        });

        // Table
        String[] cols = {"ID", "Username", "First Name", "Middle Name", "Last Name"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        table = new JTable(tableModel);
        styleTable();

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateForm();
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBackground(PANEL_BG);
        scroll.getViewport().setBackground(PANEL_BG);
        scroll.setBorder(BorderFactory.createLineBorder(CARD_BG, 1));

        JButton refresh = styledBtn("⟳ Refresh", CARD_BG, e -> loadRecords());
        refresh.setMaximumSize(new Dimension(120, 32));

        outer.add(searchRow, BorderLayout.NORTH);
        outer.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        bottom.add(refresh);
        outer.add(bottom, BorderLayout.SOUTH);

        return outer;
    }

    private JPanel buildStatusBar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        p.setBackground(new Color(10, 15, 28));
        p.setBorder(BorderFactory.createEmptyBorder(4, 16, 4, 16));
        statusLabel = new JLabel("Ready");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusLabel.setForeground(SUBTEXT);
        p.add(statusLabel);
        return p;
    }

    private JTextField addField(JPanel parent, String label) {
        parent.add(fieldLabel(label));
        parent.add(Box.createVerticalStrut(4));
        JTextField f = styledField();
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        f.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(f);
        parent.add(Box.createVerticalStrut(10));
        return f;
    }

    private JPasswordField addPassField(JPanel parent, String label) {
        parent.add(fieldLabel(label));
        parent.add(Box.createVerticalStrut(4));
        JPasswordField f = new JPasswordField();
        f.setBackground(CARD_BG);
        f.setForeground(TEXT);
        f.setCaretColor(ACCENT);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(71, 85, 105), 1, true),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        f.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        f.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(f);
        parent.add(Box.createVerticalStrut(10));
        return f;
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        l.setForeground(SUBTEXT);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JTextField styledField() {
        JTextField f = new JTextField();
        f.setBackground(CARD_BG);
        f.setForeground(TEXT);
        f.setCaretColor(ACCENT);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(71, 85, 105), 1, true),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        f.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        return f;
    }

    private JButton styledBtn(String text, Color bg, ActionListener al) {
        JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover()
                        ? bg.brighter() : bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setText(text);
        b.setForeground(TEXT);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(al);
        return b;
    }

    private void styleTable() {
        table.setBackground(PANEL_BG);
        table.setForeground(TEXT);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(32);
        table.setGridColor(CARD_BG);
        table.setSelectionBackground(ACCENT2);
        table.setSelectionForeground(Color.WHITE);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));

        JTableHeader header = table.getTableHeader();
        header.setBackground(CARD_BG);
        header.setForeground(ACCENT);
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, ACCENT));
        header.setReorderingAllowed(false);

        // Column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(120);
        table.getColumnModel().getColumn(2).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setPreferredWidth(130);

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                setFont(new Font("Segoe UI", Font.PLAIN, 13));
                if (sel) {
                    setBackground(ACCENT2);
                    setForeground(Color.WHITE);
                } else {
                    setBackground(r % 2 == 0 ? PANEL_BG : new Color(42, 54, 71));
                    setForeground(TEXT);
                }
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        });
    }

    private void setStatus(String msg, Color color) {
        if (statusLabel != null) {
            statusLabel.setText(msg);
            statusLabel.setForeground(color);
        }
    }

    private void enroll() {
        if (!validateForm()) {
            return;
        }
        String sql = "INSERT INTO Table1 (user_name, user_pass, first_name, middle_name, last_name) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, txtUsername.getText().trim());
            ps.setString(2, new String(txtPassword.getPassword()));
            ps.setString(3, txtFirstName.getText().trim());
            ps.setString(4, txtMiddleName.getText().trim());
            ps.setString(5, txtLastName.getText().trim());
            ps.executeUpdate();
            setStatus("Student enrolled successfully!", SUCCESS);
            loadRecords();
            clearForm();
        } catch (Exception e) {
            setStatus("Error: " + e.getMessage(), DANGER);
        }
    }

    private void update() {
        if (txtID.getText().isEmpty()) {
            setStatus("Select a record to update.", DANGER);
            return;
        }
        if (!validateForm()) {
            return;
        }
        String sql = "UPDATE Table1 SET user_name=?, user_pass=?, first_name=?, middle_name=?, last_name=? WHERE ID=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, txtUsername.getText().trim());
            ps.setString(2, new String(txtPassword.getPassword()));
            ps.setString(3, txtFirstName.getText().trim());
            ps.setString(4, txtMiddleName.getText().trim());
            ps.setString(5, txtLastName.getText().trim());
            ps.setInt(6, Integer.parseInt(txtID.getText()));
            ps.executeUpdate();
            setStatus("Record updated.", SUCCESS);
            loadRecords();
            clearForm();
        } catch (Exception e) {
            setStatus("Error: " + e.getMessage(), DANGER);
        }
    }

    private void delete() {
        if (txtID.getText().isEmpty()) {
            setStatus("Select a record to delete.", DANGER);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete this student record?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM Table1 WHERE ID=?")) {
            ps.setInt(1, Integer.parseInt(txtID.getText()));
            ps.executeUpdate();
            setStatus("Record deleted.", SUCCESS);
            loadRecords();
            clearForm();
        } catch (Exception e) {
            setStatus("Error: " + e.getMessage(), DANGER);
        }
    }

    private void loadRecords() {
        tableModel.setRowCount(0);
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT ID, user_name, first_name, middle_name, last_name FROM Table1 ORDER BY ID")) {
            while (rs.next()) {
                tableModel.addRow(new Object[]{
                    rs.getInt("ID"),
                    rs.getString("user_name"),
                    rs.getString("first_name"),
                    rs.getString("middle_name"),
                    rs.getString("last_name")
                });
            }
            setStatus("Records loaded: " + tableModel.getRowCount(), ACCENT);
        } catch (Exception e) {
            setStatus("Load error: " + e.getMessage(), DANGER);
        }
    }

    private void populateForm() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        int id = (int) tableModel.getValueAt(row, 0);
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM Table1 WHERE ID=?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                txtID.setText(String.valueOf(rs.getInt("ID")));
                txtUsername.setText(rs.getString("user_name"));
                txtPassword.setText(rs.getString("user_pass"));
                txtFirstName.setText(rs.getString("first_name"));
                txtMiddleName.setText(rs.getString("middle_name"));
                txtLastName.setText(rs.getString("last_name"));
            }
        } catch (Exception e) {
            setStatus("Error: " + e.getMessage(), DANGER);
        }
    }

    private void filterTable(String query) {
        tableModel.setRowCount(0);
        String sql = "SELECT ID, user_name, first_name, middle_name, last_name FROM Table1 "
                + "WHERE user_name LIKE ? OR first_name LIKE ? OR last_name LIKE ? ORDER BY ID";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String q = "%" + query + "%";
            ps.setString(1, q);
            ps.setString(2, q);
            ps.setString(3, q);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                tableModel.addRow(new Object[]{
                    rs.getInt("ID"),
                    rs.getString("user_name"),
                    rs.getString("first_name"),
                    rs.getString("middle_name"),
                    rs.getString("last_name")
                });
            }
        } catch (Exception ignored) {
        }
    }

    private void clearForm() {
        txtID.setText("");
        txtUsername.setText("");
        txtPassword.setText("");
        txtFirstName.setText("");
        txtMiddleName.setText("");
        txtLastName.setText("");
        table.clearSelection();
    }

    private boolean validateForm() {
        if (txtUsername.getText().trim().isEmpty()
                || txtFirstName.getText().trim().isEmpty()
                || txtLastName.getText().trim().isEmpty()) {
            setStatus("Username, First Name and Last Name are required.", DANGER);
            return false;
        }
        return true;
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ClassNotFoundException | IllegalAccessException | InstantiationException | UnsupportedLookAndFeelException ignored) {
        }
        SwingUtilities.invokeLater(() -> new EnrollmentSystem().setVisible(true));
    }
}
