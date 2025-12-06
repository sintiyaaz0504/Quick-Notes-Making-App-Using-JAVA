import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.*;
import javax.swing.text.html.HTMLEditorKit;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import java.text.SimpleDateFormat;
import java.util.List;

class Task {
    String text;
    boolean checked;

    Task(String text, boolean checked) {
        this.text = text;
        this.checked = checked;
    }
}

class Note {
    String content;
    long timestamp;
    String category;
    List<Task> tasks;

    Note(String content, long timestamp, String category) {
        this.content = content;
        this.timestamp = timestamp;
        this.category = category;
        this.tasks = new ArrayList<>();
    }
}

public class QuickNotesApp extends JFrame {
    private JTextPane noteArea;
    private JList<String> notesList;
    private DefaultListModel<String> listModel;
    private JTextField searchField;
    private JComboBox<String> categoryCombo;
    private JButton newNoteButton, saveButton, loadButton, searchButton, deleteButton, addTaskButton, removeTaskButton, startTimerButton, stopTimerButton;
    private JPanel tasksPanel, timerPanel;
    private DefaultListModel<JCheckBox> tasksModel;
    private JList<JCheckBox> tasksList;
    private Map<String, Note> notesMap;
    private String currentNoteTitle;
    private File notesDir;
    private Color bgColor = Color.WHITE;
    private Color fgColor = Color.BLACK;
    private Color accentColor = new Color(100, 150, 255); // Bright blue
    private Color secondaryColor = new Color(240, 240, 240); // Light gray
    private Color successColor = new Color(50, 200, 100); // Green
    private Color warningColor = new Color(255, 200, 50); // Orange
    private Color errorColor = new Color(255, 100, 100); // Red
    private Color hoverColor = new Color(150, 200, 255); // Lighter blue
    private Color taskBgColor = new Color(255, 255, 200); // Light yellow for tasks
    private Color completedTaskColor = new Color(200, 255, 200); // Light green for completed
    private javax.swing.Timer timer;
    private int timeLeft = 0; // in seconds
    private JLabel timerLabel;
    // New fields for enhancements
    private Properties props = new Properties();
    private File propsFile;
    private boolean darkTheme = false;
    private javax.swing.Timer autosaveTimer;
    private boolean dirty = false;
    private JLabel statusLabel;

    public QuickNotesApp() {
        notesMap = new HashMap<>();
        notesDir = new File("notes");
        if (!notesDir.exists()) {
            notesDir.mkdir();
        }
        // properties file (shared with LoginFrame)
        propsFile = new File(notesDir, "app.properties");
        loadProperties();
        darkTheme = "dark".equals(props.getProperty("theme", "light"));
        loadAllNotes();

        setTitle("Quick Notes Maker");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Menu Bar
        JMenuBar menuBar = new JMenuBar();
        menuBar.setBackground(bgColor);
        menuBar.setForeground(fgColor);
        JMenu fileMenu = new JMenu("File");
        fileMenu.setForeground(fgColor);
        fileMenu.setBackground(bgColor);
        JMenuItem newMenuItem = new JMenuItem("New Note");
        newMenuItem.setBackground(bgColor);
        newMenuItem.setForeground(fgColor);
        newMenuItem.addActionListener(e -> newNote());
        newMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, ActionEvent.CTRL_MASK));
        JMenuItem saveMenuItem = new JMenuItem("Save Note");
        saveMenuItem.setBackground(bgColor);
        saveMenuItem.setForeground(fgColor);
        saveMenuItem.addActionListener(e -> saveNote());
        saveMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, ActionEvent.CTRL_MASK));
        JMenuItem openMenuItem = new JMenuItem("Open Note");
        openMenuItem.setBackground(bgColor);
        openMenuItem.setForeground(fgColor);
        openMenuItem.addActionListener(e -> loadNote());
        openMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, ActionEvent.CTRL_MASK));
        fileMenu.add(newMenuItem);
        fileMenu.add(saveMenuItem);
        fileMenu.add(openMenuItem);
        menuBar.add(fileMenu);

        JMenu editMenu = new JMenu("Edit");
        editMenu.setForeground(fgColor);
        editMenu.setBackground(bgColor);
        JMenuItem searchMenuItem = new JMenuItem("Search");
        searchMenuItem.setBackground(bgColor);
        searchMenuItem.setForeground(fgColor);
        searchMenuItem.addActionListener(e -> searchNotes());
        searchMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, ActionEvent.CTRL_MASK));
        editMenu.add(searchMenuItem);
        menuBar.add(editMenu);

        JMenu formatMenu = new JMenu("Format");
        formatMenu.setForeground(fgColor);
        formatMenu.setBackground(bgColor);
        JMenuItem boldItem = new JMenuItem("Bold");
        boldItem.setBackground(bgColor);
        boldItem.setForeground(fgColor);
        boldItem.addActionListener(e -> applyStyle("bold"));
        boldItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_B, ActionEvent.CTRL_MASK));
        JMenuItem italicItem = new JMenuItem("Italic");
        italicItem.setBackground(bgColor);
        italicItem.setForeground(fgColor);
        italicItem.addActionListener(e -> applyStyle("italic"));
        italicItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, ActionEvent.CTRL_MASK));
        JMenuItem underlineItem = new JMenuItem("Underline");
        underlineItem.setBackground(bgColor);
        underlineItem.setForeground(fgColor);
        underlineItem.addActionListener(e -> applyStyle("underline"));
        underlineItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_U, ActionEvent.CTRL_MASK));
        JMenuItem colorItem = new JMenuItem("Text Color");
        colorItem.setBackground(bgColor);
        colorItem.setForeground(fgColor);
        colorItem.addActionListener(e -> applyTextColor());
        colorItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, ActionEvent.ALT_MASK));
        JMenuItem sizeItem = new JMenuItem("Font Size");
        sizeItem.setBackground(bgColor);
        sizeItem.setForeground(fgColor);
        sizeItem.addActionListener(e -> applyFontSize());
        sizeItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, ActionEvent.ALT_MASK));
        formatMenu.add(boldItem);
        formatMenu.add(italicItem);
        formatMenu.add(underlineItem);
        formatMenu.add(colorItem);
        formatMenu.add(sizeItem);
        menuBar.add(formatMenu);
        // View menu: theme toggle
        JMenu viewMenu = new JMenu("View");
        viewMenu.setForeground(fgColor);
        viewMenu.setBackground(bgColor);
        JCheckBoxMenuItem darkItem = new JCheckBoxMenuItem("Dark Theme");
        darkItem.setState(darkTheme);
        darkItem.addActionListener(e -> {
            darkTheme = darkItem.getState();
            props.setProperty("theme", darkTheme ? "dark" : "light");
            saveProperties();
            applyTheme();
        });
        viewMenu.add(darkItem);
        menuBar.add(viewMenu);
        setJMenuBar(menuBar);

        // Main Panel
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(bgColor);

        // Left Panel: Notes List
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(accentColor, 2), "Notes", 0, 0, null, fgColor));
        leftPanel.setBackground(secondaryColor);
        listModel = new DefaultListModel<>();
        for (String title : notesMap.keySet()) {
            listModel.addElement(title);
        }
        notesList = new JList<>(listModel);
        notesList.setBackground(bgColor);
        notesList.setForeground(fgColor);
        notesList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        notesList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                String selected = notesList.getSelectedValue();
                if (selected != null) {
                    loadNoteToArea(selected);
                }
            }
        });
        JScrollPane listScroll = new JScrollPane(notesList);
        listScroll.setBackground(bgColor);
        leftPanel.add(listScroll, BorderLayout.CENTER);

        // Buttons Panel
        JPanel buttonPanel = new JPanel(new GridLayout(5, 1, 5, 5));
        buttonPanel.setBackground(secondaryColor);
        newNoteButton = new JButton("New Note");
        styleButton(newNoteButton, successColor);
        newNoteButton.addActionListener(e -> newNote());
        saveButton = new JButton("Save");
        styleButton(saveButton, warningColor);
        saveButton.addActionListener(e -> saveNote());
        loadButton = new JButton("Load");
        styleButton(loadButton, accentColor);
        loadButton.addActionListener(e -> loadNote());
        deleteButton = new JButton("Delete");
        styleButton(deleteButton, errorColor);
        deleteButton.addActionListener(e -> deleteNote());
        searchButton = new JButton("Search");
        styleButton(searchButton, accentColor);
        searchButton.addActionListener(e -> searchNotes());
        buttonPanel.add(newNoteButton);
        buttonPanel.add(saveButton);
        buttonPanel.add(loadButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(searchButton);
        leftPanel.add(buttonPanel, BorderLayout.SOUTH);

        mainPanel.add(leftPanel, BorderLayout.WEST);

        // Right Panel: Note Editor and Tasks
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(accentColor, 2), "Note Editor & Tasks", 0, 0, null, fgColor));
        rightPanel.setBackground(secondaryColor);

        // Search and Category Panel
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(secondaryColor);
        JPanel searchPanel = new JPanel(new BorderLayout());
        searchPanel.setBackground(secondaryColor);
        searchField = new JTextField();
        searchField.setBackground(bgColor);
        searchField.setForeground(fgColor);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { filterNotes(); }
            @Override
            public void removeUpdate(DocumentEvent e) { filterNotes(); }
            @Override
            public void changedUpdate(DocumentEvent e) { filterNotes(); }
        });
        JLabel searchLabel = new JLabel("Search: ");
        searchLabel.setForeground(fgColor);
        searchPanel.add(searchLabel, BorderLayout.WEST);
        searchPanel.add(searchField, BorderLayout.CENTER);
        topPanel.add(searchPanel, BorderLayout.NORTH);

        JPanel categoryPanel = new JPanel(new BorderLayout());
        categoryPanel.setBackground(secondaryColor);
        categoryCombo = new JComboBox<>(new String[]{"All", "Work", "Personal", "Ideas", "Other"});
        categoryCombo.setBackground(bgColor);
        categoryCombo.setForeground(fgColor);
        categoryCombo.addActionListener(e -> filterByCategory());
        JLabel categoryLabel = new JLabel("Category: ");
        categoryLabel.setForeground(fgColor);
        categoryPanel.add(categoryLabel, BorderLayout.WEST);
        categoryPanel.add(categoryCombo, BorderLayout.CENTER);
        topPanel.add(categoryPanel, BorderLayout.SOUTH);

        rightPanel.add(topPanel, BorderLayout.NORTH);

        // Note Area and Tasks Panel
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(secondaryColor);

        noteArea = new JTextPane();
        noteArea.setEditorKit(new HTMLEditorKit());
        noteArea.setFont(new Font("Arial", Font.PLAIN, 14));
        noteArea.setBackground(bgColor);
        noteArea.setForeground(fgColor);
        // Track modifications for autosave
        noteArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { dirty = true; showStatus("Modified", Color.ORANGE); }
            @Override public void removeUpdate(DocumentEvent e) { dirty = true; showStatus("Modified", Color.ORANGE); }
            @Override public void changedUpdate(DocumentEvent e) { dirty = true; showStatus("Modified", Color.ORANGE); }
        });
        // Ctrl+Enter -> save
        noteArea.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK), "saveNote");
        noteArea.getActionMap().put("saveNote", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { saveNote(); }
        });
        JScrollPane textScroll = new JScrollPane(noteArea);
        textScroll.setBackground(bgColor);
        centerPanel.add(textScroll, BorderLayout.CENTER);

        // Tasks Panel
        tasksPanel = new JPanel(new BorderLayout());
        tasksPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(accentColor, 3), "Tasks", 0, 0, null, fgColor));
        tasksPanel.setBackground(taskBgColor);
        tasksModel = new DefaultListModel<>();
        tasksList = new JList<>(tasksModel);
        tasksList.setBackground(taskBgColor);
        tasksList.setForeground(fgColor);
        tasksList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tasksList.setCellRenderer(new CheckBoxListCellRenderer());
        tasksList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int index = tasksList.locationToIndex(e.getPoint());
                if (index >= 0) {
                    JCheckBox checkBox = tasksModel.getElementAt(index);
                    checkBox.setSelected(!checkBox.isSelected());
                    // Update the task state
                    Note note = notesMap.get(currentNoteTitle);
                    if (note != null && index < note.tasks.size()) {
                        Task task = note.tasks.get(index);
                        task.checked = checkBox.isSelected();
                        String newText = task.checked ? "<html><strike>" + task.text + "</strike></html>" : task.text;
                        checkBox.setText(newText);
                        checkBox.setBackground(task.checked ? completedTaskColor : taskBgColor);
                    }
                    tasksList.repaint();
                }
            }
        });
        JScrollPane tasksScroll = new JScrollPane(tasksList);
        tasksScroll.setBackground(taskBgColor);
        tasksPanel.add(tasksScroll, BorderLayout.CENTER);

        // Task Buttons
        JPanel taskButtonPanel = new JPanel(new GridLayout(1, 2, 5, 5));
        taskButtonPanel.setBackground(secondaryColor);
        addTaskButton = new JButton("Add Task");
        styleButton(addTaskButton, successColor);
        addTaskButton.addActionListener(e -> addTask());
        removeTaskButton = new JButton("Remove Task");
        styleButton(removeTaskButton, errorColor);
        removeTaskButton.addActionListener(e -> removeTask());
        taskButtonPanel.add(addTaskButton);
        taskButtonPanel.add(removeTaskButton);
        tasksPanel.add(taskButtonPanel, BorderLayout.SOUTH);

        // Timer Panel
        timerPanel = new JPanel(new BorderLayout());
        timerPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(accentColor, 2), "Timer", 0, 0, null, fgColor));
        timerPanel.setBackground(secondaryColor);
        timerLabel = new JLabel("00:00:00", SwingConstants.CENTER);
        timerLabel.setFont(new Font("Arial", Font.BOLD, 24));
        timerLabel.setForeground(fgColor);
        timerPanel.add(timerLabel, BorderLayout.CENTER);

        JPanel timerButtonPanel = new JPanel(new GridLayout(1, 2, 5, 5));
        timerButtonPanel.setBackground(secondaryColor);
        startTimerButton = new JButton("Start Timer");
        styleButton(startTimerButton, successColor);
        startTimerButton.addActionListener(e -> startTimer());
        stopTimerButton = new JButton("Stop Timer");
        styleButton(stopTimerButton, errorColor);
        stopTimerButton.addActionListener(e -> stopTimer());
        timerButtonPanel.add(startTimerButton);
        timerButtonPanel.add(stopTimerButton);
        timerPanel.add(timerButtonPanel, BorderLayout.SOUTH);

        centerPanel.add(timerPanel, BorderLayout.EAST);

        centerPanel.add(tasksPanel, BorderLayout.SOUTH);

        rightPanel.add(centerPanel, BorderLayout.CENTER);

        mainPanel.add(rightPanel, BorderLayout.CENTER);

        add(mainPanel);

        // Status bar
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        statusBar.setBackground(secondaryColor);
        statusLabel = new JLabel("Ready");
        statusLabel.setForeground(fgColor);
        statusBar.add(statusLabel, BorderLayout.WEST);
        add(statusBar, BorderLayout.SOUTH);

        // Autosave every 60s
        autosaveTimer = new javax.swing.Timer(60_000, e -> {
            if (dirty) {
                saveNote();
                showStatus("Autosaved at " + timestamp(), Color.GRAY);
            }
        });
        autosaveTimer.start();

        // Apply initial theme
        applyTheme();

        // Set modern dark theme
        getContentPane().setBackground(bgColor);
    }

    private void styleButton(JButton button, Color baseColor) {
        button.setBackground(baseColor);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(baseColor.darker(), 2),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        button.setFont(new Font("Arial", Font.BOLD, 12));
        button.setPreferredSize(new Dimension(80, 25));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(baseColor.brighter());
            }
            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(baseColor);
            }
        });
    }

    private String timestamp() {
        return new SimpleDateFormat("HH:mm:ss").format(new Date());
    }

    private void newNote() {
        String title = JOptionPane.showInputDialog(this, "Enter note title:");
        if (title != null && !title.trim().isEmpty()) {
            if (notesMap.containsKey(title)) {
                JOptionPane.showMessageDialog(this, "Note with this title already exists.");
                return;
            }
            String category = (String) categoryCombo.getSelectedItem();
            currentNoteTitle = title;
            noteArea.setText("");
            listModel.addElement(title);
            notesMap.put(title, new Note("", System.currentTimeMillis(), category));
        }
    }

    private void saveNote() {
        if (currentNoteTitle == null) {
            JOptionPane.showMessageDialog(this, "No note selected to save.");
            return;
        }
        String content = noteArea.getText();
        Note note = notesMap.get(currentNoteTitle);
        note.content = content;
        note.timestamp = System.currentTimeMillis();
        try (PrintWriter writer = new PrintWriter(new FileWriter(new File(notesDir, currentNoteTitle + ".txt")))) {
            writer.println("Category: " + note.category);
            writer.println("Timestamp: " + new Date(note.timestamp));
            writer.println("---");
            writer.write(content);
            if (!note.tasks.isEmpty()) {
                writer.println("Tasks:");
                for (Task task : note.tasks) {
                    writer.println((task.checked ? "[x] " : "[ ] ") + task.text);
                }
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Error saving note: " + e.getMessage());
        }
        dirty = false;
        showStatus("Saved at " + timestamp(), new Color(20, 150, 80));
    }

    private void loadNote() {
        JFileChooser chooser = new JFileChooser(notesDir);
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            String title = file.getName().replace(".txt", "");
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String category = "Other";
                long timestamp = System.currentTimeMillis();
                String line = reader.readLine();
                if (line != null && line.startsWith("Category: ")) {
                    category = line.substring(10);
                    line = reader.readLine();
                    if (line != null && line.startsWith("Timestamp: ")) {
                        // Skip timestamp for simplicity
                        reader.readLine(); // Skip ---
                    }
                }
                StringBuilder sb = new StringBuilder();
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                notesMap.put(title, new Note(sb.toString(), timestamp, category));
                if (!listModel.contains(title)) {
                    listModel.addElement(title);
                }
                loadNoteToArea(title);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Error loading note: " + e.getMessage());
            }
        }
    }

    private void loadNoteToArea(String title) {
        currentNoteTitle = title;
        Note note = notesMap.get(title);
        noteArea.setText(note.content);
        categoryCombo.setSelectedItem(note.category);
        tasksModel.clear();
        for (Task task : note.tasks) {
            String displayText = task.checked ? "<html><strike>" + task.text + "</strike></html>" : task.text;
            JCheckBox checkBox = new JCheckBox(displayText);
            checkBox.setSelected(task.checked);
            checkBox.setBackground(task.checked ? completedTaskColor : taskBgColor);
            checkBox.setForeground(fgColor);
            checkBox.addActionListener(e -> {
                task.checked = checkBox.isSelected();
                String newText = task.checked ? "<html><strike>" + task.text + "</strike></html>" : task.text;
                checkBox.setText(newText);
                checkBox.setBackground(task.checked ? completedTaskColor : taskBgColor);
            });
            tasksModel.addElement(checkBox);
        }
    }

    private void deleteNote() {
        if (currentNoteTitle == null) {
            JOptionPane.showMessageDialog(this, "No note selected to delete.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete this note?", "Delete Note", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            notesMap.remove(currentNoteTitle);
            listModel.removeElement(currentNoteTitle);
            File file = new File(notesDir, currentNoteTitle + ".txt");
            if (file.exists()) {
                file.delete();
            }
            currentNoteTitle = null;
            noteArea.setText("");
        }
    }

    private void searchNotes() {
        String query = searchField.getText().toLowerCase();
        String category = (String) categoryCombo.getSelectedItem();
        DefaultListModel<String> filteredModel = new DefaultListModel<>();
        for (String title : notesMap.keySet()) {
            Note note = notesMap.get(title);
            boolean matchesQuery = title.toLowerCase().contains(query) || note.content.toLowerCase().contains(query);
            boolean matchesCategory = category.equals("All") || note.category.equals(category);
            if (matchesQuery && matchesCategory) {
                filteredModel.addElement(title);
            }
        }
        notesList.setModel(filteredModel);
    }

    private void filterNotes() {
        searchNotes();
    }

    private void filterByCategory() {
        searchNotes();
    }

    private void applyStyle(String style) {
        StyledDocument doc = noteArea.getStyledDocument();
        int start = noteArea.getSelectionStart();
        int end = noteArea.getSelectionEnd();
        if (start == end) {
            JOptionPane.showMessageDialog(this, "Please select text to apply " + style + ".");
            return;
        }
        SimpleAttributeSet attr = new SimpleAttributeSet();
        if (style.equals("bold")) {
            StyleConstants.setBold(attr, true);
        } else if (style.equals("italic")) {
            StyleConstants.setItalic(attr, true);
        } else if (style.equals("underline")) {
            StyleConstants.setUnderline(attr, true);
        }
        doc.setCharacterAttributes(start, end - start, attr, false);
    }

    private void applyTextColor() {
        Color color = JColorChooser.showDialog(this, "Choose Text Color", Color.BLACK);
        if (color != null) {
            StyledDocument doc = noteArea.getStyledDocument();
            int start = noteArea.getSelectionStart();
            int end = noteArea.getSelectionEnd();
            if (start == end) {
                JOptionPane.showMessageDialog(this, "Please select text to apply color.");
                return;
            }
            SimpleAttributeSet attr = new SimpleAttributeSet();
            StyleConstants.setForeground(attr, color);
            doc.setCharacterAttributes(start, end - start, attr, false);
        }
    }

    private void applyFontSize() {
        String sizeStr = JOptionPane.showInputDialog(this, "Enter font size (e.g., 12, 14, 16):");
        if (sizeStr != null && !sizeStr.trim().isEmpty()) {
            try {
                int size = Integer.parseInt(sizeStr.trim());
                StyledDocument doc = noteArea.getStyledDocument();
                int start = noteArea.getSelectionStart();
                int end = noteArea.getSelectionEnd();
                if (start == end) {
                    JOptionPane.showMessageDialog(this, "Please select text to apply font size.");
                    return;
                }
                SimpleAttributeSet attr = new SimpleAttributeSet();
                StyleConstants.setFontSize(attr, size);
                doc.setCharacterAttributes(start, end - start, attr, false);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Invalid font size. Please enter a number.");
            }
        }
    }

    private void loadAllNotes() {
        File[] files = notesDir.listFiles((dir, name) -> name.endsWith(".txt"));
        if (files != null) {
            for (File file : files) {
                String title = file.getName().replace(".txt", "");
                try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                    String category = "Other";
                    long timestamp = System.currentTimeMillis();
                    List<Task> tasks = new ArrayList<>();
                    String line = reader.readLine();
                    if (line != null && line.startsWith("Category: ")) {
                        category = line.substring(10);
                        line = reader.readLine();
                        if (line != null && line.startsWith("Timestamp: ")) {
                            // Skip timestamp
                            reader.readLine(); // Skip ---
                        }
                    }
                    StringBuilder sb = new StringBuilder();
                    boolean inTasks = false;
                    while ((line = reader.readLine()) != null) {
                        if (line.equals("Tasks:")) {
                            inTasks = true;
                            continue;
                        }
                        if (inTasks) {
                            if (line.startsWith("[ ] ")) {
                                tasks.add(new Task(line.substring(4), false));
                            } else if (line.startsWith("[x] ")) {
                                tasks.add(new Task(line.substring(4), true));
                            }
                        } else {
                            sb.append(line).append("\n");
                        }
                    }
                    Note note = new Note(sb.toString().trim(), timestamp, category);
                    note.tasks = tasks;
                    notesMap.put(title, note);
                } catch (IOException e) {
                    // Ignore errors
                }
            }
        }
    }

    private void addTask() {
        if (currentNoteTitle == null) {
            JOptionPane.showMessageDialog(this, "No note selected.");
            return;
        }
        String taskText = JOptionPane.showInputDialog(this, "Enter task:");
        if (taskText != null && !taskText.trim().isEmpty()) {
            Note note = notesMap.get(currentNoteTitle);
            Task task = new Task(taskText, false);
            note.tasks.add(task);
            JCheckBox checkBox = new JCheckBox(task.text);
            checkBox.setBackground(taskBgColor);
            checkBox.setForeground(fgColor);
            checkBox.addActionListener(e -> {
                task.checked = checkBox.isSelected();
                String newText = task.checked ? "<html><strike>" + task.text + "</strike></html>" : task.text;
                checkBox.setText(newText);
                checkBox.setBackground(task.checked ? completedTaskColor : taskBgColor);
            });
            tasksModel.addElement(checkBox);
        }
    }

    private void removeTask() {
        if (currentNoteTitle == null) {
            JOptionPane.showMessageDialog(this, "No note selected.");
            return;
        }
        int selectedIndex = tasksList.getSelectedIndex();
        if (selectedIndex != -1) {
            Note note = notesMap.get(currentNoteTitle);
            note.tasks.remove(selectedIndex);
            tasksModel.remove(selectedIndex);
        } else {
            JOptionPane.showMessageDialog(this, "No task selected.");
        }
    }

    private void startTimer() {
        if (timer != null && timer.isRunning()) {
            timer.stop();
        }
        String timeStr = JOptionPane.showInputDialog(this, "Enter time in minutes:");
        if (timeStr != null && !timeStr.trim().isEmpty()) {
            try {
                int minutes = Integer.parseInt(timeStr.trim());
                timeLeft = minutes * 60;
                updateTimerLabel();

                // Reminder about tasks
                if (currentNoteTitle != null) {
                    Note note = notesMap.get(currentNoteTitle);
                    if (note != null && !note.tasks.isEmpty()) {
                        StringBuilder reminder = new StringBuilder("Reminder: Your tasks for \"" + currentNoteTitle + "\":\n");
                        for (int i = 0; i < note.tasks.size(); i++) {
                            Task task = note.tasks.get(i);
                            reminder.append((i + 1)).append(". ").append(task.checked ? "[x] " : "[ ] ").append(task.text).append("\n");
                        }
                        JOptionPane.showMessageDialog(this, reminder.toString(), "Task Reminder", JOptionPane.INFORMATION_MESSAGE);
                    }
                }

                timer = new javax.swing.Timer(1000, e -> {
                    timeLeft--;
                    updateTimerLabel();
                    if (timeLeft <= 0) {
                        timer.stop();
                        JOptionPane.showMessageDialog(this, "Time's up!");
                        Toolkit.getDefaultToolkit().beep();
                    }
                });
                timer.start();
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Invalid time. Please enter a number.");
            }
        }
    }

    private void stopTimer() {
        if (timer != null) {
            timer.stop();
        }
        timeLeft = 0;
        updateTimerLabel();
    }

    private void updateTimerLabel() {
        int hours = timeLeft / 3600;
        int minutes = (timeLeft % 3600) / 60;
        int seconds = timeLeft % 60;
        timerLabel.setText(String.format("%02d:%02d:%02d", hours, minutes, seconds));
    }

    private void loadProperties() {
        if (propsFile != null && propsFile.exists()) {
            try (FileInputStream in = new FileInputStream(propsFile)) {
                props.load(in);
            } catch (IOException ignored) {}
        }
    }

    private void saveProperties() {
        if (propsFile == null) return;
        try (FileOutputStream out = new FileOutputStream(propsFile)) {
            props.store(out, "QuickNotes app properties");
        } catch (IOException ignored) {}
    }

    private void applyTheme() {
        if (darkTheme) {
            bgColor = new Color(34, 34, 34);
            fgColor = Color.WHITE;
            secondaryColor = new Color(54, 57, 63);
            taskBgColor = new Color(50, 50, 60);
            completedTaskColor = new Color(70, 90, 70);
        } else {
            bgColor = Color.WHITE;
            fgColor = Color.BLACK;
            secondaryColor = new Color(240, 240, 240);
            taskBgColor = new Color(255, 255, 200);
            completedTaskColor = new Color(200, 255, 200);
        }
        getContentPane().setBackground(bgColor);
        // update components if they exist
        if (statusLabel != null) statusLabel.setForeground(fgColor);
        if (noteArea != null) {
            noteArea.setBackground(bgColor);
            noteArea.setForeground(fgColor);
        }
        if (notesList != null) notesList.setBackground(bgColor);
        repaint();
    }

    private void showStatus(String message, Color color) {
        if (statusLabel != null) {
            statusLabel.setText(message);
            statusLabel.setForeground(color != null ? color : fgColor);
            // Clear after short time
            new javax.swing.Timer(3500, e -> statusLabel.setText("Ready")).start();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new LoginFrame();
        });
    }
}

class CheckBoxListCellRenderer extends JCheckBox implements ListCellRenderer<JCheckBox> {
    private Color taskBgColor = new Color(255, 255, 200);
    private Color completedTaskColor = new Color(200, 255, 200);
    private Color fgColor = Color.BLACK;

    @Override
    public Component getListCellRendererComponent(JList<? extends JCheckBox> list, JCheckBox value, int index, boolean isSelected, boolean cellHasFocus) {
        setText(value.getText());
        setSelected(value.isSelected());
        setBackground(value.isSelected() ? completedTaskColor : taskBgColor);
        setForeground(fgColor);
        setOpaque(true);
        return this;
    }
}


