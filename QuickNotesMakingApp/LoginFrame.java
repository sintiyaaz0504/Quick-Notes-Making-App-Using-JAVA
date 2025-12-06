import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.Properties;

public class LoginFrame extends JFrame {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    
    private JButton forgotButton;
    private JLabel statusLabel;
    private Properties props = new Properties();
    private File propsFile;
    private Color bgColor = Color.WHITE;
    private Color fgColor = Color.BLACK;
    private Color accentColor = new Color(100, 150, 255); // Bright blue
    private Color secondaryColor = new Color(240, 240, 240); // Light gray
    private String storedUsername = "admin";
    private String storedPassword = "password";

    public LoginFrame() {
        setTitle("Login - Quick Notes Maker");
        setSize(420, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(bgColor);

        // Ensure notes/ directory exists (preferences stored there)
        File notesDir = new File("notes");
        if (!notesDir.exists()) notesDir.mkdir();
        propsFile = new File(notesDir, "app.properties");
        loadProperties();

        // Title Label (top)
        JLabel titleLabel = new JLabel("Quick Notes Maker");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(fgColor);
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        titleLabel.setBorder(new EmptyBorder(12, 0, 8, 0));
        add(titleLabel, BorderLayout.NORTH);

        // Center card for login (compact modern card)
        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setBackground(bgColor);
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        card.setPreferredSize(new Dimension(360, 160));
        card.setOpaque(true);
        // subtle rounded background via custom paint
        JPanel inputPanel = new JPanel(new GridLayout(3, 2, 8, 10)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(250, 250, 250));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        inputPanel.setOpaque(false);
        inputPanel.setBackground(new Color(250, 250, 250));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JLabel usernameLabel = new JLabel("Username:");
        usernameLabel.setForeground(fgColor);
    usernameField = new JTextField(12);
    usernameField.setBackground(Color.WHITE);
    usernameField.setForeground(fgColor);
    usernameField.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder(new Color(220,220,220), 6), BorderFactory.createEmptyBorder(6, 8, 6, 8)));

        JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setForeground(fgColor);
    passwordField = new JPasswordField(12);
    passwordField.setBackground(Color.WHITE);
    passwordField.setForeground(fgColor);
    passwordField.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder(new Color(220,220,220), 6), BorderFactory.createEmptyBorder(6, 8, 6, 8)));

        loginButton = new JButton("Login");
        loginButton.setBackground(accentColor);
        loginButton.setForeground(Color.WHITE);
        loginButton.setFocusPainted(false);
        loginButton.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(accentColor.darker(), 6),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        loginButton.setFont(new Font("Segoe UI", Font.BOLD, 12));
        loginButton.setPreferredSize(new Dimension(68, 24));
        loginButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                loginButton.setBackground(accentColor.brighter());
            }
            @Override
            public void mouseExited(MouseEvent e) {
                loginButton.setBackground(accentColor);
            }
        });
        loginButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Simple validation
                String username = usernameField.getText().trim();
                String password = new String(passwordField.getPassword());
                if (username.isEmpty()) {
                    showStatus("Please enter a username.", Color.RED);
                    return;
                }
                if (password.isEmpty()) {
                    showStatus("Please enter a password.", Color.RED);
                    return;
                }

                // Authenticate against local properties (defaults to admin/password)
                if (username.equals(storedUsername) && password.equals(storedPassword)) {
                    showStatus("Login successful!", new Color(20, 150, 80));
                    // Open main app
                    dispose(); // Close login window
                    SwingUtilities.invokeLater(() -> new QuickNotesApp().setVisible(true));
                } else {
                    showStatus("Invalid credentials. Please try again.", Color.RED);
                    // Clear password field only
                    passwordField.setText("");
                }
            }
        });

        // Default button for Enter key
        getRootPane().setDefaultButton(loginButton);

        inputPanel.add(usernameLabel);
        inputPanel.add(usernameField);
        inputPanel.add(passwordLabel);
        inputPanel.add(passwordField);
        // Action row: place Login and Forgot buttons to the right
        inputPanel.add(new JLabel()); // left spacer
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actionPanel.setOpaque(false);
        // Forgot button as link-style
        forgotButton = new JButton("Forgot?");
        forgotButton.setContentAreaFilled(false);
        forgotButton.setBorderPainted(false);
        forgotButton.setFocusPainted(false);
        forgotButton.setForeground(new Color(70,130,255));
        forgotButton.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        forgotButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        forgotButton.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { forgotButton.setText("<html><u>Forgot?</u></html>"); }
            @Override public void mouseExited(MouseEvent e) { forgotButton.setText("Forgot?"); }
        });
        forgotButton.addActionListener(e -> showForgotDialog());
        actionPanel.add(forgotButton);
        actionPanel.add(loginButton);
        inputPanel.add(actionPanel);

    // Status row (bottom)
    statusLabel = new JLabel(" ");
    statusLabel.setForeground(fgColor);
    statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
    JPanel bottomRow = new JPanel(new BorderLayout());
    bottomRow.setBackground(bgColor);
    bottomRow.setBorder(new EmptyBorder(6, 10, 8, 10));
    bottomRow.add(statusLabel, BorderLayout.CENTER);
    card.add(inputPanel, BorderLayout.CENTER);
    centerWrapper.add(card);
    add(centerWrapper, BorderLayout.CENTER);
    add(bottomRow, BorderLayout.SOUTH);

        setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame());
    }

    private void loadProperties() {
        if (propsFile != null && propsFile.exists()) {
            try (FileInputStream in = new FileInputStream(propsFile)) {
                props.load(in);
                // Optionally load credentials (insecure - for demo only)
                storedUsername = props.getProperty("app.user", storedUsername);
                storedPassword = props.getProperty("app.pass", storedPassword);
            } catch (IOException ignored) {}
        }
    }

    private void saveProperties() {
        if (propsFile == null) return;
        try (FileOutputStream out = new FileOutputStream(propsFile)) {
            props.store(out, "QuickNotes app properties");
        } catch (IOException ignored) {}
    }

    private void showForgotDialog() {
        String user = JOptionPane.showInputDialog(this, "Enter your username to reset password:");
        if (user == null || user.trim().isEmpty()) return;
        if (!user.equals(storedUsername)) {
            JOptionPane.showMessageDialog(this, "No such user found (demo uses 'admin').", "Not found", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String newPass = JOptionPane.showInputDialog(this, "Enter new password for user '" + user + "':");
        if (newPass != null && !newPass.trim().isEmpty()) {
            storedPassword = newPass;
            props.setProperty("app.user", storedUsername);
            props.setProperty("app.pass", storedPassword);
            saveProperties();
            JOptionPane.showMessageDialog(this, "Password updated locally. Use the new password to login.");
        }
    }

    private void showStatus(String message, Color color) {
        statusLabel.setText(message);
        statusLabel.setForeground(color);
        // Clear after a short delay
        Timer t = new Timer(3500, e -> statusLabel.setText(" "));
        t.setRepeats(false);
        t.start();
    }

    // Rounded border used for input fields and buttons
    static class RoundedBorder implements Border {
        private Color color;
        private int radius;

        RoundedBorder(Color color, int radius) {
            this.color = color;
            this.radius = radius;
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(radius, radius, radius, radius);
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g2.dispose();
        }
    }
}
