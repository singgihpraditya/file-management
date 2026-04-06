package com.singgih;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public class AppUI extends JFrame {

    // File type categories shown in the combo box
    private enum FileType {
        IMAGES("Images (jpg, png, gif, ...)",
                Set.of("jpg", "jpeg", "png", "gif", "bmp", "tiff", "tif",
                        "heic", "heif", "webp", "cr2", "nef", "arw", "dng", "raw")),
        VIDEOS("Videos (mp4, mpg, mov, ...)",
                Set.of("mp4", "mpg", "mpeg", "mov", "avi", "mkv", "wmv",
                        "flv", "webm", "3gp", "m4v", "ts")),
        ALL("All Types (*)", Set.of("*"));

        final String label;
        final Set<String> extensions;

        FileType(String label, Set<String> extensions) {
            this.label      = label;
            this.extensions = extensions;
        }

        @Override
        public String toString() { return label; }
    }

    // --- Form fields ---
    private final JTextField  sourceField    = new JTextField(40);
    private final JTextField  destField      = new JTextField(40);
    private final JComboBox<FileType> typeCombo = new JComboBox<>(FileType.values());
    private final JSpinner    minSizeSpinner;

    // --- Controls ---
    private final JButton     startButton  = new JButton("Start");
    private final JButton     clearButton  = new JButton("Clear Log");
    private final JProgressBar progressBar = new JProgressBar(0, 100);

    // --- Output ---
    private final JTextArea logArea     = new JTextArea();
    private final JLabel    statusLabel = new JLabel(" ");

    public AppUI() {
        super("File Organizer");

        SpinnerNumberModel sizeModel = new SpinnerNumberModel(100, 0, Integer.MAX_VALUE, 1);
        minSizeSpinner = new JSpinner(sizeModel);
        ((JSpinner.DefaultEditor) minSizeSpinner.getEditor()).getTextField().setColumns(8);

        initUI();
        pack();
        setMinimumSize(new Dimension(680, 520));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));

        root.add(buildFormPanel(),   BorderLayout.NORTH);
        root.add(buildLogPanel(),    BorderLayout.CENTER);
        root.add(buildStatusPanel(), BorderLayout.SOUTH);

        setContentPane(root);
    }

    // -------------------------------------------------------------------------
    // Form panel (top)
    // -------------------------------------------------------------------------
    private JPanel buildFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Settings"));

        GridBagConstraints lc = labelConstraints();
        GridBagConstraints fc = fieldConstraints();
        GridBagConstraints bc = buttonConstraints();

        int row = 0;

        // Source folder
        panel.add(new JLabel("Source Folder:"), at(lc, 0, row));
        panel.add(sourceField,                  at(fc, 1, row));
        panel.add(browseButton(sourceField),    at(bc, 2, row));
        row++;

        // Destination folder
        panel.add(new JLabel("Destination Folder:"), at(lc, 0, row));
        panel.add(destField,                         at(fc, 1, row));
        panel.add(browseButton(destField),           at(bc, 2, row));
        row++;

        // File type combo + min size
        panel.add(new JLabel("File Type:"), at(lc, 0, row));
        JPanel typeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        typeCombo.setPreferredSize(new Dimension(260, typeCombo.getPreferredSize().height));
        typeRow.add(typeCombo);
        typeRow.add(Box.createHorizontalStrut(16));
        typeRow.add(new JLabel("Min Size (KB):"));
        typeRow.add(Box.createHorizontalStrut(4));
        typeRow.add(minSizeSpinner);
        GridBagConstraints typeRowGbc = fieldConstraints();
        typeRowGbc.gridwidth = 2;
        panel.add(typeRow, at(typeRowGbc, 1, row));
        row++;

        // Start / Clear buttons
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        startButton.setFont(startButton.getFont().deriveFont(Font.BOLD));
        startButton.setPreferredSize(new Dimension(120, 30));
        btnRow.add(startButton);
        btnRow.add(Box.createHorizontalStrut(8));
        btnRow.add(clearButton);
        GridBagConstraints btnGbc = fieldConstraints();
        btnGbc.gridwidth = 2;
        btnGbc.insets = new Insets(8, 4, 4, 4);
        panel.add(btnRow, at(btnGbc, 1, row));
        row++;

        // Progress bar
        progressBar.setStringPainted(true);
        progressBar.setString("");
        GridBagConstraints pgGbc = fieldConstraints();
        pgGbc.gridwidth = 2;
        pgGbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(progressBar, at(pgGbc, 1, row));

        startButton.addActionListener(this::onStart);
        clearButton.addActionListener(e -> logArea.setText(""));

        return panel;
    }

    // -------------------------------------------------------------------------
    // Log panel (center)
    // -------------------------------------------------------------------------
    private JPanel buildLogPanel() {
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setMargin(new Insets(4, 4, 4, 4));

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setPreferredSize(new Dimension(600, 250));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Log"));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    // -------------------------------------------------------------------------
    // Status bar (bottom)
    // -------------------------------------------------------------------------
    private JPanel buildStatusPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        statusLabel.setBorder(new EmptyBorder(2, 4, 2, 4));
        panel.add(statusLabel, BorderLayout.WEST);
        return panel;
    }

    // -------------------------------------------------------------------------
    // Browse button helper
    // -------------------------------------------------------------------------
    private JButton browseButton(JTextField target) {
        JButton btn = new JButton("Browse...");
        btn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (!target.getText().isBlank()) {
                chooser.setCurrentDirectory(Paths.get(target.getText()).toFile());
            }
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                target.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        return btn;
    }

    // -------------------------------------------------------------------------
    // Start action
    // -------------------------------------------------------------------------
    private void onStart(ActionEvent e) {
        String sourcePath = sourceField.getText().trim();
        String destPath   = destField.getText().trim();
        int    minSizeKb  = (int) minSizeSpinner.getValue();
        FileType selected = (FileType) typeCombo.getSelectedItem();
        Collection<String> extensions = selected != null ? selected.extensions : Set.of("*");

        if (sourcePath.isEmpty() || destPath.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Source folder and destination folder are required.",
                    "Missing Input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        setRunning(true);
        logArea.setText("");
        progressBar.setValue(0);
        progressBar.setString("Scanning...");
        statusLabel.setText("Scanning " + sourcePath + " ...");

        SwingWorker<Void, String> worker = new SwingWorker<>() {
            int total = 0;
            FileCopier copier;

            @Override
            protected Void doInBackground() throws Exception {
                Path src  = Paths.get(sourcePath);
                Path dest = Paths.get(destPath);

                FileCrawler crawler = new FileCrawler();
                List<Path> files = crawler.crawl(src, extensions, minSizeKb);
                total = files.size();

                publish("Found " + total + " matching file(s).\n");

                if (total == 0) return null;

                SwingUtilities.invokeLater(() -> {
                    progressBar.setMaximum(total);
                    progressBar.setString("0 / " + total);
                    statusLabel.setText("Copying files...");
                });

                copier = new FileCopier(
                        msg -> publish(msg),
                        (current, t) -> SwingUtilities.invokeLater(() -> {
                            progressBar.setValue(current);
                            progressBar.setString(current + " / " + t);
                        })
                );
                copier.copyAll(files, dest);
                return null;
            }

            @Override
            protected void process(List<String> chunks) {
                for (String msg : chunks) {
                    logArea.append(msg + "\n");
                }
                logArea.setCaretPosition(logArea.getDocument().getLength());
            }

            @Override
            protected void done() {
                try {
                    get();
                    String summary = copier != null
                            ? String.format("Done — Copied: %d  Skipped: %d  Errors: %d",
                                    copier.getCopied(), copier.getSkipped(), copier.getErrors())
                            : "Done — no files found.";
                    logArea.append("\n" + summary + "\n");
                    logArea.setCaretPosition(logArea.getDocument().getLength());
                    progressBar.setString("Done");
                    statusLabel.setText(summary);
                } catch (Exception ex) {
                    String msg = "[ERROR] " + ex.getMessage();
                    logArea.append(msg + "\n");
                    statusLabel.setText(msg);
                    progressBar.setString("Error");
                }
                setRunning(false);
            }
        };

        worker.execute();
    }

    private void setRunning(boolean running) {
        startButton.setEnabled(!running);
        sourceField.setEnabled(!running);
        destField.setEnabled(!running);
        typeCombo.setEnabled(!running);
        minSizeSpinner.setEnabled(!running);
        if (running) progressBar.setValue(0);
    }

    // -------------------------------------------------------------------------
    // GridBagLayout helpers
    // -------------------------------------------------------------------------
    private GridBagConstraints labelConstraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.anchor  = GridBagConstraints.LINE_END;
        c.insets  = new Insets(4, 4, 4, 6);
        return c;
    }

    private GridBagConstraints fieldConstraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.fill    = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        c.insets  = new Insets(4, 0, 4, 4);
        return c;
    }

    private GridBagConstraints buttonConstraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 0, 4, 4);
        return c;
    }

    private GridBagConstraints at(GridBagConstraints c, int x, int y) {
        c.gridx = x;
        c.gridy = y;
        return c;
    }
}
