// Name: Jiahui Liu (Johnny)
// Course: COMP-258, Data Structures and Frameworks
// Program: Business Information Systems
// Lab: Final Project - FTP

package comp258_finalproject_ftp;

import java.io.Serializable; // Allows Java object streams to transfer this class.

/** Carries a command and optional arguments between client and server. */
public class Envelope implements Serializable {
    // Identifies the serialized class version, not the command being sent.
    // Both applications need compatible versions of Envelope to deserialize it.
    private static final long serialVersionUID = 1L;

    private final String id;       // Command identifier, e.g. "who" or "login".
    private final String arg1;     // Optional username, room or filename.
    private final Object contents; // Optional payload: String, ArrayList<String> or byte[].

    public Envelope(String id) {
        this(id, null, null); // #who request needs only the command identifier.
    }

    public Envelope(String id, String arg1) {
        this(id, arg1, null); // Login and join need an argument but no payload.
    }

    public Envelope(String id, String arg1, Object contents) {
        // Central constructor initializes all fields; final prevents reassignment.
        this.id = id;
        this.arg1 = arg1;
        this.contents = contents;
    }

    public String getId() {
        return id; // Assignment terminology for identifying the command.
    }

    public String getCommand() {
        return id; // Lecture terminology: same value, not a separate field.
    }

    public String getArg1() {
        return arg1; // Server reads the username or room supplied by the client.
    }

    public Object getContents() {
        return contents; // Receiver checks the actual type before casting.
    }
}
