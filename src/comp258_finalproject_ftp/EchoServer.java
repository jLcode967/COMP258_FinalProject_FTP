// Name: Jiahui Liu (Johnny)
// Course: COMP-258, Data Structures and Frameworks
// Program: Business Information Systems
// Lab: Final Project - FTP

package comp258_finalproject_ftp;

import java.io.IOException;
import java.nio.file.Path; // Server storage is relative to its working directory.
import java.util.ArrayList; // Collects connections and usernames for room commands.

/** Routes chat and commands using the supplied networking framework. */
public class EchoServer extends AbstractServer {
    public static final int DEFAULT_PORT = 5555;
    private final Path uploads = Path.of("uploads"); // Shared by logged-in clients on this server.

    public EchoServer(int port) {
        super(port);
    }

    @Override
    public void handleMessageFromClient(Object msg, ConnectionToClient client) {
        // The framework supplies the sender's connection along with each object.
        if (msg instanceof Envelope) {
            handleEnvelopeCommand((Envelope) msg, client);
        } else if (msg instanceof String) {
            if (name(client) == null) { // A TCP connection alone is not a login.
                sendDirectlyToClient("Please login first.", client);
                return;
            }
            // Obtain the sender's name from server-side metadata, not message text.
            sendToRoom(name(client) + ": " + msg, client);
        }
    }

    @Override
    protected void serverStarted() {
        System.out.println("Server listening for connections on port " + getPort());
    }

    @Override
    protected void serverStopped() {
        System.out.println("Server stopped listening.");
    }

    @Override
    protected void clientConnected(ConnectionToClient client) {
        System.out.println("Client connected: " + client);
    }

    @Override
    protected synchronized void clientDisconnected(ConnectionToClient client) {
        String user = name(client); // A connection may end before a user logs in.
        // Clear metadata so an ending thread cannot appear in a subsequent #who.
        client.setInfo("userName", null);
        client.setInfo("room", null);
        System.out.println("Client disconnected" + (user == null ? "." : ": " + user));
    }

    @Override
    protected synchronized void clientException(ConnectionToClient client, Throwable ex) {
        clientDisconnected(client); // Same remote-close hook behaviour as SF1.
    }

    public static void main(String[] args) {
        try {
            int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
            if (port < 1 || port > 65535) {
                System.err.println("Port must be between 1 and 65535.");
                return;
            }
            EchoServer server = new EchoServer(port);
            server.listen();
        } catch (NumberFormatException ex) {
            System.err.println("Invalid port number.");
        } catch (IOException ex) {
            System.err.println("Cannot start server: " + ex.getMessage());
        }
    }

    private String name(ConnectionToClient client) {
        // getInfo returns Object; this key stores only a String or null.
        return (String) client.getInfo("userName");
    }

    private String room(ConnectionToClient client) {
        return (String) client.getInfo("room"); // Room membership belongs to this connection.
    }

    private ArrayList<ConnectionToClient> clients() {
        ArrayList<ConnectionToClient> result = new ArrayList<>();
        // The inherited method returns Thread[], since each connection is a thread.
        for (Thread thread : getClientConnections()) {
            if (thread instanceof ConnectionToClient) { // Also skips null array slots.
                result.add((ConnectionToClient) thread);
            }
        }
        return result; // Snapshot, not a permanent registry of rooms or users.
    }

    public void sendDirectlyToClient(Object msg, ConnectionToClient client) {
        try {
            client.sendToClient(msg); // Write to one connection's object output stream.
        } catch (IOException ex) {
            // A recipient may disconnect after the server obtains its connection list.
            System.err.println("Delivery failed: " + ex.getMessage());
        }
    }

    private void sendToRoom(String msg, ConnectionToClient sender) {
        for (ConnectionToClient target : clients()) {
            // Exclude the sending connection, users not logged in, and other rooms.
            // Compare room text with equals, not == (which compares references).
            if (target != sender && name(target) != null && room(sender).equals(room(target))) {
                sendDirectlyToClient(msg, target);
            }
        }
    }

    private void handleFileCommand(Envelope env, ConnectionToClient client) {
        try {
            String command = env.getId();
            if ("#ftpUpload".equals(command)) {
                // Object payloads must be checked before casting to byte[].
                if (!(env.getContents() instanceof byte[])) throw new IOException("Expected file bytes.");
                FileTransfer.save(uploads, env.getArg1(), (byte[]) env.getContents());
                // Acknowledge only after the file has been written successfully.
                sendDirectlyToClient("Uploaded: " + env.getArg1(), client);
                sendFileList(client); // Refresh the uploading client's combo box.
            } else if ("#ftplist".equals(command)) {
                sendFileList(client);
            } else {
                Path file = FileTransfer.resolve(uploads, env.getArg1());
                byte[] data = FileTransfer.read(file);
                // Send the file only to the client that requested it.
                sendDirectlyToClient(new Envelope("#ftpget", env.getArg1(), data), client);
            }
        } catch (IOException e) {
            sendDirectlyToClient("File operation failed: " + e.getMessage(), client);
        }
    }

    private void sendFileList(ConnectionToClient client) throws IOException {
        // A fresh list prevents object stream reference caching of earlier results.
        sendDirectlyToClient(new Envelope("#ftplist", null, FileTransfer.list(uploads)), client);
    }

    public void handleEnvelopeCommand(Envelope env, ConnectionToClient client) {
        String command = env.getCommand(); // Same identifier as getId().
        if ("login".equals(command)) { // Login must be handled before requiring a username.
            String user = env.getArg1() == null ? "" : env.getArg1().trim();
            if (user.isEmpty() || user.matches(".*\\s+.*")) {
                sendDirectlyToClient("Use a nonempty username without spaces.", client);
                return;
            }
            if (name(client) != null) {
                sendDirectlyToClient("Already logged in.", client);
                return;
            }
            // Unique names make private-message recipient selection unambiguous.
            for (ConnectionToClient target : clients()) {
                if (user.equals(name(target))) {
                    sendDirectlyToClient("Username already taken.", client);
                    return;
                }
            }
            // Reuse the framework's metadata map instead of creating a separate room registry.
            client.setInfo("userName", user);
            client.setInfo("room", "commons"); // Every successful login starts here.
            sendToAllClients(user + " has just joined."); // Lecture-style system announcement.
            sendDirectlyToClient("You are now in commons", client);
            return;
        }

        if (name(client) == null) { // All remaining commands require a registered name.
            sendDirectlyToClient("Please login first.", client);
            return;
        }

        if ("#ftpUpload".equals(command) || "#ftplist".equals(command) || "#ftpget".equals(command)) {
            handleFileCommand(env, client); // Reuse login protection and direct replies.
        } else if ("join".equals(command)) {
            String destination = env.getArg1();
            if (destination == null || destination.trim().isEmpty()) {
                sendDirectlyToClient("Room required.", client);
                return;
            }
            client.setInfo("room", destination.trim()); // Replaces the previous membership.
            sendDirectlyToClient("You are now in " + room(client), client);
        } else if ("pm".equals(command)) {
            // Only a text payload and a recipient name are valid for a private message.
            if (!(env.getContents() instanceof String) || env.getArg1() == null) return;
            for (ConnectionToClient target : clients()) {
                if (env.getArg1().equals(name(target))) {
                    // No room filter: private messages can cross room boundaries.
                    sendDirectlyToClient("[PM from " + name(client) + "] " + env.getContents(), target);
                    return; // Stop after the unique recipient is found.
                }
            }
            sendDirectlyToClient("User not found: " + env.getArg1(), client);
        } else if ("yell".equals(command)) {
            if (env.getContents() instanceof String) {
                // Yell reaches every logged-in user, including the sender, in any room.
                for (ConnectionToClient target : clients()) {
                    if (name(target) != null) {
                        sendDirectlyToClient("[YELL] " + name(client) + ": " + env.getContents(), target);
                    }
                }
            }
        } else if ("who".equals(command)) {
            // Build a fresh, serializable ArrayList of names, not connection objects.
            ArrayList<String> users = new ArrayList<>();
            for (ConnectionToClient target : clients()) {
                if (name(target) != null && room(client).equals(room(target))) {
                    users.add(name(target)); // Include the requester as a member of the room.
                }
            }
            // Only the requesting connection receives the structured response.
            sendDirectlyToClient(new Envelope("who", null, users), client);
        } else {
            sendDirectlyToClient("Unknown server command.", client);
        }
    }
}
