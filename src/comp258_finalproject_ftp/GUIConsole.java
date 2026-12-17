// Name: Jiahui Liu (Johnny)
// Course: COMP-258, Data Structures and Frameworks
// Program: Business Information Systems
// Lab: Final Project - FTP

package comp258_finalproject_ftp;

import javax.swing.*; // Swing supplies windows, buttons, text fields and panels.
import java.awt.event.*; // ActionListener and ActionEvent handle button clicks.
import java.awt.*; // BorderLayout and GridLayout arrange the controls.
import java.io.IOException;
import java.nio.file.Path; // Holds the selected local file until Save is clicked.
import java.nio.file.Files; // Checks whether the selected file exists and is valid.
import java.nio.file.InvalidPathException; // Handles invalid paths from the file chooser.
import java.util.ArrayList;

/** Graphical alternative to ClientConsole, using the same ChatClient. */
public class GUIConsole extends JFrame implements ChatIF {
    // Each button performs one action; final keeps the component reference fixed.
    private final JButton closeB = new JButton("Close");
    private final JButton openB = new JButton("Open");
    private final JButton sendB = new JButton("Send");
    private final JButton quitB = new JButton("Quit");
    private final JButton loginB = new JButton("Login");

    // Host and port identify the server; message and login accept user input.
    private final JTextField portTxF = new JTextField("5555");
    private final JTextField hostTxF = new JTextField("127.0.0.1");
    private final JTextField messageTxF = new JTextField("");
    private final JTextField loginTxF = new JTextField("");

    // Right alignment places each label next to its corresponding field.
    private final JLabel portLB = new JLabel("Port: ", JLabel.RIGHT);
    private final JLabel hostLB = new JLabel("Host: ", JLabel.RIGHT);
    private final JLabel messageLB = new JLabel("Message: ", JLabel.RIGHT);
    private final JLabel loginLB = new JLabel("Username: ", JLabel.RIGHT);
    private final JTextArea messageList = new JTextArea(); // Displays chat and status messages.
    // File transfer controls extend the existing two-column panel.
    private final JButton browseB = new JButton("Browse");
    private final JButton saveB = new JButton("Save");
    private final JButton fileListB = new JButton("File List");
    private final JButton downloadB = new JButton("Download");
    private final JComboBox<String> fileList = new JComboBox<>(); // Server filenames only.
    private final JTextField selectedFileTxF = new JTextField(); // Shows local selection.
    private Path selectedFile; // Browse selects a file; Save sends its bytes later.
    private ChatClient client; // Current connection; null until one is created.

    public GUIConsole(String host, int port) {
        super("Simple Chat GUI"); // JFrame constructor sets the window title.
        setSize(520, 560); // Extra rows for the file transfer controls.
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE); // Use quit() for cleanup.
        setLayout(new BorderLayout(5, 5)); // Center for chat; south for controls.
        hostTxF.setText(host); // Use the constructor arguments instead of fixed defaults.
        portTxF.setText(String.valueOf(port));

        messageList.setEditable(false); // Users type in the message field, not the history.
        messageList.setLineWrap(true); // Wrap long messages inside the display area.
        messageList.setWrapStyleWord(true); // Prefer wrapping at word boundaries.
        add(new JScrollPane(messageList), BorderLayout.CENTER); // Scroll when history grows.

        JPanel bottom = new JPanel(); // Groups the controls into one layout region.
        add(bottom, BorderLayout.SOUTH);
        bottom.setLayout(new GridLayout(0, 2, 5, 5)); // Two columns; rows grow as needed.
        bottom.add(hostLB); bottom.add(hostTxF); // Label and field share a row.
        bottom.add(portLB); bottom.add(portTxF);
        bottom.add(loginLB); bottom.add(loginTxF);
        bottom.add(messageLB); bottom.add(messageTxF);
        bottom.add(openB); bottom.add(sendB);
        bottom.add(closeB); bottom.add(quitB);
        bottom.add(new JLabel()); bottom.add(loginB); // Empty cell aligns Login on the right.

        selectedFileTxF.setEditable(false); // Display the chosen file without accepting typed paths.
        bottom.add(new JLabel("Selected file: ", JLabel.RIGHT)); bottom.add(selectedFileTxF);
        bottom.add(browseB); bottom.add(saveB);
        bottom.add(fileListB); bottom.add(fileList); // Click File List to request the latest names.
        bottom.add(new JLabel()); bottom.add(downloadB);
        browseB.addActionListener(e -> browse());
        saveB.addActionListener(e -> save());
        fileListB.addActionListener(e -> fileCommand("#ftplist"));
        downloadB.addActionListener(e -> download());

        // The listener runs when Swing reports a click, rather than during construction.
        sendB.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                send(); // Pass input to the existing client instead of duplicating commands.
            }
        });
        messageTxF.addActionListener(e -> send()); // Enter also sends the message.
        openB.addActionListener(e -> open()); // Open a TCP connection using the fields.
        closeB.addActionListener(e -> close()); // Disconnect but leave the window open.
        quitB.addActionListener(e -> quit()); // Close the connection and exit the program.
        loginB.addActionListener(e -> login()); // Build and send the SF2 login command.
        loginTxF.addActionListener(e -> login()); // Enter in username performs login.
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                quit(); // Treat the window's X like the Quit button.
            }
        });
        setVisible(true); // Show the complete interface before attempting a connection.
        open(); // Like ClientConsole, attempt to connect on startup.
    }

    private boolean open() {
        if (client != null && client.isConnected()) {
            display("Already connected."); // Avoid opening a second socket for this window.
            return true;
        }
        String host = hostTxF.getText().trim(); // Remove accidental surrounding whitespace.
        if (host.isEmpty()) {
            display("Enter a host name or IP address.");
            return false;
        }
        try {
            int port = Integer.parseInt(portTxF.getText().trim());
            if (port < 1 || port > 65535) {
                display("Port must be between 1 and 65535.");
                return false;
            }
            // A fresh client avoids reusing the previous connection's reader thread.
            fileList.removeAllItems(); // Do not retain a previous server's file names.
            client = new ChatClient(host, port, this); // this implements ChatIF.
            display("Connected. Enter a username and click Login.");
            return true;
        } catch (NumberFormatException e) {
            display("Invalid port number."); // The window stays open for corrections.
        } catch (IOException e) {
            display("Cannot connect: " + e.getMessage());
        }
        return false; // Login must not proceed when opening failed.
    }

    private void login() {
        String user = loginTxF.getText().trim(); // Read the username, not the message field.
        if (user.isEmpty() || user.matches(".*\\s+.*")) {
            display("Usage: #login <user>"); // Same username rule as SF2.
            return;
        }
        if ((client == null || !client.isConnected()) && !open()) return;
        client.handleMessageFromClientUI("#login " + user); // Shared parser creates Envelope.
    }

    private void close() {
        if (client == null || !client.isConnected()) {
            display("Already disconnected.");
            return;
        }
        fileList.removeAllItems(); // Clear the disconnected server's listing.
        client.handleMessageFromClientUI("#logoff"); // Reuse SF2 connection handling.
    }

    private void quit() {
        if (client != null) client.quit(); // Existing method releases the socket and exits.
        else System.exit(0); // Also allow exit when the initial connection failed.
    }

    private void browse() {
        JFileChooser chooser = new JFileChooser(); // Swing file selection dialog.
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);

        // Cancel leaves the previous selection unchanged; no file is sent yet.
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            // Validate the new selection before replacing the previous file.
            Path candidate = chooser.getSelectedFile().toPath();

            if (!Files.isRegularFile(candidate)) {
                display("Select an existing file.");
                return;
            }

            selectedFile = candidate;
            selectedFileTxF.setText(selectedFile.getFileName().toString());

        } catch (InvalidPathException e) {
            // Quoted or malformed paths must not interrupt the Swing event thread.
            display("Invalid file path. Remove quotation marks and try again.");
        }
    }

    private void save() {
        if (selectedFile == null) {
            display("Browse for a file first.");
            return;
        }
        if (client == null || !client.isConnected()) {
            display("Open a connection first.");
            return;
        }
        client.upload(selectedFile); // ChatClient reads bytes and builds the upload Envelope.
    }

    private void fileCommand(String command) {
        if (client == null || !client.isConnected()) {
            display("Open a connection first.");
            return;
        }
        client.handleMessageFromClientUI(command); // Same parser as typed FTP commands.
    }

    private void download() {
        String filename = (String) fileList.getSelectedItem(); // May be null for an empty list.
        if (filename == null) {
            display("Select a server file first.");
            return;
        }
        fileCommand("#ftpget " + filename); // Server returns bytes to ChatClient for saving.
    }

    @Override
    public void displayFileList(ArrayList<String> files) {
        // The reply arrives on a socket thread; replace combo box items on Swing's thread.
        SwingUtilities.invokeLater(() -> {
            fileList.removeAllItems(); // Replace rather than append, avoiding duplicate entries.
            for (String filename : files) fileList.addItem(filename);
            display("Files on server: " + files.size());
            for (String filename : files) display(filename); // Also support typed #ftplist.
        });
    }

    private void send() {
        String text = messageTxF.getText(); // Capture input before clearing the field.
        String trimmed = text.trim();
        if (trimmed.isEmpty()) return; // Ignore empty or whitespace-only submissions.
        String command = trimmed.split("\\s+", 2)[0]; // Inspect the command without losing text.
        if (command.equals("#quit")) { quit(); return; }
        if (command.equals("#logoff")) { close(); messageTxF.setText(""); return; }
        // Disconnected login uses the host/port shown in the GUI, just like the Login button.
        if (command.equals("#login") && (client == null || !client.isConnected())) {
            loginTxF.setText(trimmed.substring(command.length()).trim());
            login();
            messageTxF.setText("");
            return;
        }
        if (client == null || !client.isConnected()) {
            // Host and port fields are the GUI equivalent of #setHost and #setPort.
            // If an old client exists, let its parser validate those commands, then sync fields.
            if (client != null && (command.equals("#setHost") || command.equals("#setPort"))) {
                client.handleMessageFromClientUI(text);
                if (command.equals("#setHost")) hostTxF.setText(client.getHost());
                else portTxF.setText(String.valueOf(client.getPort()));
            } else {
                display("Open a connection first. Use Host and Port to change the destination.");
                return;
            }
        } else {
            client.handleMessageFromClientUI(text); // Strings and Envelopes use the same SF2 path.
            // The server excludes the sender from ordinary chat. Show input locally, not a receipt.
            if (!trimmed.startsWith("#")) display("You (input): " + text);
        }
        messageTxF.setText(""); // Prepare the field for the next message.
        messageTxF.requestFocusInWindow(); // Return keyboard focus to the input field.
    }

    @Override
    public void display(String message) {
        // Socket callbacks run on a reader thread. Swing updates belong on its event thread.
        SwingUtilities.invokeLater(() -> messageList.insert(message + "\n", 0));
        // Index zero puts the newest display line first, as required by SF3.
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "127.0.0.1";
        int port = ClientConsole.DEFAULT_PORT; // Keep the same default as the console client.
        try {
            if (args.length > 1) port = Integer.parseInt(args[1]);
            if (port < 1 || port > 65535) {
                System.out.println("Port must be between 1 and 65535.");
                return;
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid port number.");
            return;
        }
        final int selectedPort = port; // Lambda captures a final (or effectively final) value.
        SwingUtilities.invokeLater(() -> new GUIConsole(host, selectedPort)); // Build on Swing's event thread.
    }
}

