// Name: Jiahui Liu (Johnny)
// Course: COMP-258, Data Structures and Frameworks
// Program: Business Information Systems
// Lab: Final Project - FTP

package comp258_finalproject_ftp;

import java.io.*;

/** Console user interface; networking is delegated to ChatClient. */
public class ClientConsole implements ChatIF {
    // static: shared by all instances; final: the default cannot be reassigned.
    public static final int DEFAULT_PORT = 5555;
    private ChatClient client;

    public static void main(String[] args) {
        // localhost refers to this computer. Defaults are used if args are absent.
        String host = "localhost";
        int port = DEFAULT_PORT;
        try {
            // Arguments are Strings, indexed from zero. Check length before indexing.
            if (args.length > 0) host = args[0]; // First argument: server host.
            if (args.length > 1) port = Integer.parseInt(args[1]); // Second: convert port text to int.
            // Reject invalid destination ports (0 is not a usable destination port).
            if (port < 1 || port > 65535) {
                System.out.println("Port must be between 1 and 65535.");
                return; // Exit main without trying to connect.
            }
        } catch (NumberFormatException e) {
            // parseInt throws if the string is not a valid int, including overflow.
            System.out.println("Invalid port number.");
            return;
        }
        // Pass the selected port, NOT DEFAULT_PORT, to satisfy problem 1.
        ClientConsole chat = new ClientConsole(host, port);
        // Optional third argument logs in automatically. Run File can instead use manual login.
        if (args.length > 2) {
            chat.client.handleMessageFromClientUI("#login " + args[2]);
        } else {
            chat.display("Enter #login <user> to begin.");
        }
        chat.accept(); // Main thread waits for keyboard input.
    }

    public ClientConsole(String host, int port) {
        try {
            // this is the current console object, passed as a ChatIF implementation.
            // ChatClient calls display on it whenever server data arrives.
            client = new ChatClient(host, port, this);
        } catch (IOException e) {
            System.out.println("Cannot connect to server: " + e.getMessage());
            System.exit(1); // Nonzero exit status indicates startup failure.
        }
    }

    public void accept() {
        // System.in supplies bytes; InputStreamReader decodes characters;
        // BufferedReader groups them into lines without the newline delimiter.
        BufferedReader fromConsole = new BufferedReader(new InputStreamReader(System.in));
        try {
            String message;
            // readLine blocks until a line or end-of-input. null means EOF.
            while ((message = fromConsole.readLine()) != null) {
                // The client decides whether this is a command or ordinary chat.
                client.handleMessageFromClientUI(message);
            }
        } catch (IOException e) {
            display("Error reading console: " + e.getMessage());
        } finally {
            // EOF or a console error should not leave the reader thread running.
            try {
                if (client.isConnected()) client.closeConnection();
            } catch (IOException e) {
                display("Error closing connection: " + e.getMessage());
            }
        }
    }

    @Override // Compiler checks that this matches the ChatIF method signature.
    public void display(String message) {
        System.out.println("> " + message); // Prefix makes received output recognizable.
    }
}
