// Name: Jiahui Liu (Johnny)
// Course: COMP-258, Data Structures and Frameworks
// Program: Business Information Systems
// Lab: Final Project - FTP

package comp258_finalproject_ftp;

import java.io.IOException;
import java.nio.file.*; // Path and Files provide binary file operations.
import java.util.ArrayList;

/** Common file rules for the client and server, independent of the GUI. */
public final class FileTransfer {
    // The assignment transfers entire files in memory. Limit their size for classroom use.
    public static final int MAX_BYTES = 10 * 1024 * 1024;

    private FileTransfer() {} // Only static helpers are needed; no instance state.

    public static Path resolve(Path folder, String filename) throws IOException {
        // Accept a single filename, not a path supplied by a remote user.
        if (filename == null || filename.isBlank() || filename.equals(".")
                || filename.equals("..") || filename.matches(".*[\\\\/:*?\"<>|\\p{Cntrl}].*")
                || filename.endsWith(".") || filename.endsWith(" ")) {
            throw new IOException("Invalid filename.");
        }
        // Windows reserves these device names even when they have extensions.
        if (filename.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(?:\\..*)?")) {
            throw new IOException("Invalid filename.");
        }
        Path base = folder.toAbsolutePath().normalize();
        Files.createDirectories(base); // Create uploads/downloads only when needed.
        if (Files.isSymbolicLink(base)) throw new IOException("Storage folder cannot be a symbolic link.");
        Path target = base.resolve(filename).normalize();
        // Ensure the resolved path stays directly within the intended folder.
        if (!base.equals(target.getParent()) || Files.isSymbolicLink(target)) {
            throw new IOException("Invalid file location.");
        }
        return target;
    }

    public static byte[] read(Path file) throws IOException {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("File not found or not a regular file.");
        }
        // Read no more than one byte beyond the limit, including if the file grows.
        try (java.io.InputStream input = Files.newInputStream(file)) {
            byte[] data = input.readNBytes(MAX_BYTES + 1);
            checkSize(data);
            return data;
        }
    }

    public static void checkSize(byte[] data) throws IOException {
        if (data.length > MAX_BYTES) throw new IOException("File exceeds 10 MiB limit.");
    }

    public static void save(Path folder, String filename, byte[] data) throws IOException {
        checkSize(data); // Check received bytes before writing anything to disk.
        Path target = resolve(folder, filename);

        try {
            // CREATE_NEW avoids silently overwriting an existing file.
            Files.write(target, data, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);

        } catch (FileAlreadyExistsException e) {
            // Report the filename without exposing the internal storage path.
            throw new IOException("A file named " + filename + " already exists.");

        } catch (IOException e) {
            // Other write failures should not expose internal filesystem paths.
            throw new IOException("Unable to save the file.");
        }
    }

    public static ArrayList<String> list(Path folder) throws IOException {
        Files.createDirectories(folder);
        if (Files.isSymbolicLink(folder)) {
            throw new IOException("Invalid storage folder.");
        }

        ArrayList<String> names = new ArrayList<>(); // Serializable list for the reply.

        // Iterate through directory entries and automatically close the stream afterward.
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(folder)) {
            for (Path entry : entries) {
                // Include only existing regular files, excluding directories and symbolic links.
                if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
                    names.add(entry.getFileName().toString());
                }
            }
        }
        names.sort(String.CASE_INSENSITIVE_ORDER); // Predictable combo box order.
        return names;
    }
}
