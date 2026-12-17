# COMP258 Final Project - GUI FTP Server

**Student:** Jiahui Liu (Johnny)  
**Course:** COMP-258, Data Structures and Frameworks  
**Program:** Business Information Systems  
**Institution:** Saskatchewan Polytechnic

## Project overview

This project extends the chat application developed in Server Framework Problems 1–3 by adding file uploads, file listing and downloads. The existing console client, graphical client, login, chat rooms, private messages, global messages and user listing are retained.

The file transfer functionality uses the existing Java client-server framework and serializable envelopes over TCP. It is a custom classroom file-transfer protocol, rather than an implementation of the standard FTP protocol.

## Requirements and setup

- Apache NetBeans (Java with Ant project), tested with NetBeans 31.
- JDK 26 (Temurin 26.0.2), used for the Windows build and manual testing.
- An available TCP port (5555 by default).
- No additional third-party libraries are needed by the application.

Clone or download the repository and open the `COMP258_FinalProject_FTP` project in NetBeans. Check that the project Java platform points to an installed compatible JDK. For the tested execution procedure, disable **Compile on Save** under Project Properties > Build > Compiling, then select **Clean and Build**. The build should compile ten Java source files and create `dist/COMP258_FinalProject_FTP.jar`.

The inherited `ConnectionToClient` class produces an unchecked-operations compiler notice because of its raw collection usage. This did not prevent successful builds or testing.

## Running the application

The following procedure was used for manual testing on Windows. Open three Command Prompt tabs in the project root (the directory containing `build.xml`). Start the server first:

```cmd
java -cp build\classes comp258_finalproject_ftp.EchoServer 5555
```

In each of the other two tabs, start a GUI client:

```cmd
java -cp build\classes comp258_finalproject_ftp.GUIConsole 127.0.0.1 5555
```

If `java` on PATH points to an older runtime, replace `java` with the quoted full path to the `java.exe` belonging to the JDK used to build the project. Keep the working directory at the project root. The GUI also defaults to `127.0.0.1` and port `5555` when arguments are omitted.

Enter a different username in each GUI (for example, Johnny and Harsh) and click **Login**. Both users initially join `commons`. The GUI attempts to connect on startup; use **Open** if a connection needs to be established again.

An alternative console client is available:

```cmd
java -cp build\classes comp258_finalproject_ftp.ClientConsole 127.0.0.1 5555
```

Use `#login <user>` if a username has not been registered. To stop the application, use Quit or the window close button on each GUI, then press Ctrl+C in the server terminal. The console client accepts `#quit`.

## File transfer workflow

1. **Browse:** Opens a `JFileChooser` to select a local file. The selected filename appears in the read-only Selected file field. Browsing does not upload anything. A full unquoted file path can also be entered in the chooser. Cancelling the dialog or making an invalid selection preserves the previous valid selection.
2. **Save:** Reads the selected file as a byte array and sends an upload envelope containing the filename and bytes. The server writes the file into `uploads/`, acknowledges success and refreshes the uploader's list.
3. **File List:** Requests the current filenames on the server and replaces the contents of the combo box. Other clients must refresh their own lists to see new uploads.
4. **Download:** Requests the filename selected in the combo box. The server reads the file and returns its bytes in an envelope; the receiving client saves the file in `downloads/`.

The local upload selection and server download selection are independent. Only logged-in users can successfully perform server-side file transfer operations. All logged-in users share the server file list, regardless of chat room.

`uploads/` and `downloads/` are created as needed relative to the server and client process working directories, respectively. `uploads/` and `downloads/` are created as needed relative to the server and client process working directories, respectively. When the server and clients run from the project root, these folders appear in that root. Clients running from the same directory also share its download folder. The original test files used for verification were kept in a separate folder outside the repository. Clients running from the same directory also share its download folder. The original test files used for verification were kept in a separate folder outside the repository.

## Commands

| Command | Purpose |
|---|---|
| `#login <user>` | Register a unique username and join commons. |
| `#logoff` | Disconnect without exiting. |
| `#quit` | Close the connection and exit the client. |
| `#setHost <host>` | Set the next connection's host while disconnected. |
| `#setPort <port>` | Set the next connection's port while disconnected. |
| `#join <room>` | Change chat rooms. |
| `#pm <user> <message>` | Send a private message to the named user. |
| `#yell <message>` | Send a message to all logged-in users, including the sender. |
| `#who` | List users in the requester's current room. |
| `#ftplist` | Request the server's available filenames. |
| `#ftpget <filename>` | Request a file from the server. |
| `#ftpUpload <local file path>` | Optional typed upload command using a local path. Browse and Save provide the GUI workflow. |

Ordinary messages are delivered to other logged-in users in the same room. The GUI displays the sender's ordinary input locally; outgoing private messages are not echoed back to the sender. The GUI host and port fields can also be used when reconnecting.

## Envelope protocol

| Request ID | Argument | Payload | Server response |
|---|---|---|---|
| `#ftpUpload` | Filename | `byte[]` | Upload status and refreshed file list on success. |
| `#ftplist` | `null` | `null` | Envelope with ID `#ftplist` and `ArrayList<String>` of filenames. |
| `#ftpget` | Filename | `null` | Envelope with ID `#ftpget`, filename and `byte[]`. |

The client and server use the same `Envelope` class and package (`comp258_finalproject_ftp`). Existing object streams serialize and deserialize the messages; separate streams are not required for file transfers.

## Source organization

All ten Java files are under `src/comp258_finalproject_ftp/`.

| Class or interface | Responsibility |
|---|---|
| `AbstractClient` | Inherited socket connection and object-stream handling on the client. |
| `AbstractServer` | Inherited server listening and client connection management. |
| `ConnectionToClient` | Per-client connection thread and connection metadata. |
| `ChatClient` | Client command parsing, envelope handling and file transfer requests. |
| `ChatIF` | Common display interface for console and GUI clients. |
| `ClientConsole` | Text-based user interface. |
| `EchoServer` | Chat routing, login, room membership and server file commands. |
| `Envelope` | Serializable command identifier, argument and payload. |
| `FileTransfer` | Shared binary file I/O, size checks, filename validation and listing. |
| `GUIConsole` | Swing controls, file chooser, combo box and event handling. |

## Design choices and limitations

- Files are limited to 10 MiB because the application transfers the entire file as a byte array. This is a design choice, not an assignment requirement, and does not protect against all oversized serialized objects.
- Duplicate filenames are rejected rather than overwritten or automatically renamed. Filenames with internal spaces and zero-byte files are supported. Invalid filenames, path traversal and symbolic-link targets are rejected by the implemented checks; these checks are not a hardened filesystem sandbox.
- Quoted or malformed paths that cannot be converted to a valid local path are rejected with a GUI message. Quotation marks are not automatically stripped.
- Duplicate-file and file-write error messages were improved without reporting the destination's absolute path. Other filesystem errors may still contain system-specific details.
- File transfer and connection operations may block the Swing event thread. The application is intended for small classroom transfers, not production workloads.
- Usernames identify chat users but are not password-based authentication. There is no encryption or per-user file authorization. Java object deserialization should only be used with trusted peers; do not expose this server to untrusted networks.
- File listings are refreshed on demand and may remain visible after an unexpected disconnection until reconnecting. Disconnected file requests are blocked.
- A NetBeans-specific runtime method-signature error was encountered during simultaneous execution. Clean builds with Compile on Save disabled and direct CMD launches were used successfully; the exact IDE issue was not conclusively resolved.
- Manual verification was performed on one Windows computer. Other Windows installations, macOS, Linux and separate physical client machines were not independently tested for this final local revision.

## Testing and version control

See [TEST_RESULTS.md](TEST_RESULTS.md) for the manual test results, defect corrections and SHA-256 comparisons. The original implementation and the tested corrections were committed and pushed separately to the `master` branch. Generated build output, private IDE settings, runtime uploads/downloads and personal test files are excluded from the repository.

