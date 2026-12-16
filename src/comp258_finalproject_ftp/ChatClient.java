// Name: Jiahui Liu (Johnny)
// Course: COMP-258, Data Structures and Frameworks
// Program: Business Information Systems
// Lab: Final Project - FTP

package comp258_finalproject_ftp;

import java.io.IOException;
import java.nio.file.Path; // Identifies files without changing their binary contents.
import java.util.ArrayList; // Holds the usernames returned by #who.

/** Application-specific client behavior built on the supplied networking framework. */
public class ChatClient extends AbstractClient {
    // Store the interface, not a particular console class, to support a later GUI.
    private final ChatIF clientUI;

    public ChatClient(String host, int port, ChatIF clientUI) throws IOException {
        super(host, port); // Initialize the inherited host and port first.
        this.clientUI = clientUI; // Assign before starting the reader thread.
        openConnection(); // Inherited method creates socket, streams and reader thread.
    }

    @Override
    public void handleMessageFromServer(Object msg) {
        // readObject can reconstruct either a String or a serialized Envelope.
        if (msg instanceof Envelope) {
            handleServerCommand((Envelope) msg); // Cast only after checking the type.
        } else {
            clientUI.display(String.valueOf(msg)); // Ordinary chat and notifications.
        }
    }

    public void handleServerCommand(Envelope env) {
        // File listing is a separate reply type so #who keeps its original behavior.
        if ("#ftplist".equals(env.getId()) && env.getContents() instanceof ArrayList<?>) {
            ArrayList<String> files = new ArrayList<>();
            for (Object item : (ArrayList<?>) env.getContents()) {
                if (item instanceof String) files.add((String) item);
            }
            clientUI.displayFileList(files); // GUI schedules the update on Swing's thread.
            return;
        }
        if ("#ftpget".equals(env.getId()) && env.getContents() instanceof byte[]) {
            try {
                // The filename and bytes come from the server; validate before saving.
                FileTransfer.save(Path.of("downloads"), env.getArg1(), (byte[]) env.getContents());
                clientUI.display("Downloaded: " + env.getArg1());
            } catch (IOException e) {
                clientUI.display("Download failed: " + e.getMessage());
            }
            return;
        }
        // A who reply contains a list, whereas the who request contains no payload.
        if ("who".equals(env.getId()) && env.getContents() instanceof ArrayList<?>) {
            // Object is the declared payload type. Cast to the actual list type.
            // Java erases generic element types, so inspect each element separately.
            ArrayList<?> users = (ArrayList<?>) env.getContents();
            clientUI.display("Users in your room:");
            for (Object user : users) { // Visit each username once.
                if (user instanceof String) {
                    clientUI.display((String) user); // Use the same UI interface as SF1.
                }
            }
        }
    }

    public void handleMessageFromClientUI(String message) {
        if (message == null || message.trim().isEmpty()) return;
        if (message.trim().startsWith("#")) {
            handleClientCommand(message); // Commands are processed before ordinary text.
        } else {
            send(message); // The server decides which room receives this String.
        }
    }

    private void send(Object message) {
        // Centralize the connection check and error handling for Strings and Envelopes.
        if (!isConnected()) {
            clientUI.display("Not connected. Use #login <user> to reconnect.");
            return;
        }
        try {
            sendToServer(message);
        } catch (IOException e) {
            clientUI.display("Could not send message: " + e.getMessage());
        }
    }

    // Called by Save (or the optional console upload command), not by Browse.
    public void upload(Path file) {
        if (!isConnected()) {
            clientUI.display("Open a connection first.");
            return;
        }
        try {
            byte[] data = FileTransfer.read(file); // Preserve binary data, including empty files.
            String filename = file.getFileName().toString(); // Do not transmit the local full path.
            send(new Envelope("#ftpUpload", filename, data));
        } catch (IOException e) {
            clientUI.display("Upload failed: " + e.getMessage());
        }
    }

    public void quit() {
        try {
            if (isConnected()) closeConnection(); // Release networking resources first.
        } catch (IOException e) {
            clientUI.display("Error closing connection: " + e.getMessage());
        }
        System.exit(0); // Normal termination of the entire client JVM.
    }

    @Override
    public void connectionClosed() {
        // This hook is called after an explicit close, not an unexpected failure.
        clientUI.display("Connection closed.");
    }

    @Override
    protected void connectionException(Exception exception) {
        // Problem 1: the inherited reader catches a failed read (e.g. server shutdown)
        // and calls this hook. The console remains available for #login or #quit.
        clientUI.display("Connection to server lost.");
    }

    public void handleClientCommand(String message) {
        // Split into at most two pieces: command and remaining argument text.
        // \\s+ matches one or more whitespace characters; 2 preserves the remainder.
        String[] parts = message.trim().split("\\s+", 2);
        String command = parts[0]; // Exact command name, including #.
        String argument = parts.length > 1 ? parts[1].trim() : "";

        // Only one branch runs. Exact comparison avoids accepting #loginXYZ.
        if (command.equals("#quit")) {
            quit();
        } else if (command.equals("#logoff")) {
            if (!isConnected()) {
                clientUI.display("Already disconnected.");
                return;
            }
            try {
                closeConnection(); // Disconnect without exiting the console.
            } catch (IOException e) {
                clientUI.display("Error disconnecting: " + e.getMessage());
            }
        } else if (command.equals("#setHost")) {
            if (isConnected()) { // Existing sockets cannot be redirected to a new host.
                clientUI.display("Cannot change host while connected.");
                return;
            }
            if (argument.isEmpty()) { // Do not save a missing host argument.
                clientUI.display("Usage: #setHost <host>");
                return;
            }
            setHost(argument); // Inherited setter changes the next connection's host.
            clientUI.display("Host set to " + getHost());
        } else if (command.equals("#setPort")) {
            // A port identifies the listening service. Changing the stored port
            // does not change an already established TCP connection.
            if (isConnected()) { // Require #logoff before changing the destination.
                clientUI.display("Cannot change port while connected.");
                return; // Stop this command without changing any settings.
            }
            try {
                int newPort = Integer.parseInt(argument); // Convert text to a base-10 int.
                if (newPort < 1 || newPort > 65535) { // Check valid destination port range.
                    clientUI.display("Port must be between 1 and 65535.");
                    return; // Preserve the previous port when validation fails.
                }
                setPort(newPort); // Inherited setter stores port for next openConnection.
                clientUI.display("Port set to " + getPort()); // Confirm the saved value.
            } catch (NumberFormatException e) {
                // Empty, nonnumeric, or overflowing input cannot be parsed as an int.
                clientUI.display("Usage: #setPort <port>");
            }
        } else if (command.equals("#login")) {
            // SF2 login registers a name, even if the TCP connection already exists.
            if (argument.isEmpty() || argument.matches(".*\\s+.*")) {
                clientUI.display("Usage: #login <user>");
                return;
            }
            try {
                if (!isConnected()) {
                    openConnection(); // Reuse the host and port stored by SF1.
                    clientUI.display("Connected to server.");
                }
                send(new Envelope("login", argument)); // Server assigns commons.
            } catch (IOException e) {
                clientUI.display("Failed to connect: " + e.getMessage());
            }
        } else if (command.equals("#join")) {
            if (argument.isEmpty()) {
                clientUI.display("Usage: #join <room>");
            } else {
                send(new Envelope("join", argument)); // Room is stored on the server.
            }
        } else if (command.equals("#pm")) {
            // Split the remainder only once: recipient first, entire message second.
            String[] pm = argument.split("\\s+", 2);
            if (pm.length < 2 || pm[1].trim().isEmpty()) {
                clientUI.display("Usage: #pm <user> <message>");
            } else {
                send(new Envelope("pm", pm[0], pm[1])); // Name and text travel separately.
            }
        } else if (command.equals("#yell")) {
            if (argument.isEmpty()) {
                clientUI.display("Usage: #yell <message>");
            } else {
                send(new Envelope("yell", null, argument)); // No recipient is needed.
            }
        } else if (command.equals("#who")) {
            if (!argument.isEmpty()) {
                clientUI.display("Usage: #who");
            } else {
                send(new Envelope("who")); // Only ID; server constructs the list.
            }
        } else if (command.equals("#ftplist")) {
            if (!argument.isEmpty()) clientUI.display("Usage: #ftplist");
            else send(new Envelope("#ftplist")); // Server builds the list of filenames.
        } else if (command.equals("#ftpget")) {
            if (argument.isEmpty()) clientUI.display("Usage: #ftpget <filename>");
            else send(new Envelope("#ftpget", argument)); // Preserve spaces in filenames.
        } else if (command.equals("#ftpUpload")) {
            if (argument.isEmpty()) clientUI.display("Usage: #ftpUpload <local file path>");
            else {
                try { upload(Path.of(argument)); }
                catch (java.nio.file.InvalidPathException e) { clientUI.display("Invalid local file path."); }
            }
        } else {
            clientUI.display("Unknown command: " + command);
        }
    }
}
