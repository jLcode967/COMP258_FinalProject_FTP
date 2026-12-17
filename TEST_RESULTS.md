# COMP258 Final Project - Test Results

**Student:** Jiahui Liu (Johnny)  
**Course:** COMP-258 - Data Structures and Frameworks  
**Project:** GUI FTP Server  
**Manual testing dates:** December 16–17, 2026

## Test environment and scope

- Windows, NetBeans 31, Java with Ant, JDK 26 (Temurin 26.0.2).
- Package: `comp258_finalproject_ftp`.
- One server on port 5555 and two separate GUI client processes (Johnny and Harsh), connected via loopback (`127.0.0.1`).
- Compile on Save disabled; Clean and Build in NetBeans, execution through CMD, SHA-256 comparisons through PowerShell.
- Original files were stored in the sibling `FTP_Test_Files` folder. The application created copies in the project's `uploads/` and `downloads/` folders.

The tests below record manual observations from the Windows project, not results assumed from earlier reference implementation tests. N01–N09 were exercised on the initial implementation; the two defects found during testing were corrected and checked using R01–R08. A subsequent clean build also succeeded.

## Functional and regression testing (N01–N09)

| ID | Test | Actual result | Status |
|---|---|---|---|
| N01.1 | Clean and Build | Ten Java sources compiled and JAR generated; inherited unchecked-operations notice only. | Pass |
| N01.2 | Start server on 5555 | Server listening message appeared. | Pass |
| N01.3 | Start two GUIs and log in | Two connections; Johnny and Harsh entered commons. | Pass |
| N02.1 | Request empty file list | `Files on server: 0`. | Pass |
| N02.2 | Download without selection | `Select a server file first.` | Pass |
| N02.3 | Save without browsing | `Browse for a file first.` | Pass |
| N02.4 | Open Browse and cancel | Chooser opened; no file selected or uploaded. | Pass |
| N03.1 | Browse for sample.txt | Filename displayed; no upload before Save. | Pass |
| N03.2 | Save sample.txt | `Uploaded: sample.txt`; file list count became 1. | Pass |
| N03.3 | Inspect uploaded text and dropdown | Text content matched original; filename present in uploader's list. | Pass |
| N04.1 | Upload binary sample-cosmos.png | Upload acknowledged; file list count became 2. | Pass |
| N04.2 | Upload empty.txt | Upload acknowledged; file list count became 3. | Pass |
| N04.3 | Inspect uploads and dropdown | Three files present; empty.txt displayed as 0 KB. | Pass |
| N05.1 | Harsh requests File List | All three filenames returned. | Pass |
| N05.2 | Refresh File List | No duplicate combo box entries. | Pass |
| N05.3 | Select filename with spaces and verify requester-only listing | PNG filename preserved; repeated request updated Harsh's history without updating Johnny's. | Pass |
| N06.1 | Harsh downloads PNG | `Downloaded: binary sample-cosmos.png`; file present on disk. | Pass |
| N06.2 | Harsh downloads text file | `Downloaded: sample.txt`; file present on disk. | Pass |
| N06.3 | Harsh downloads empty file | `Downloaded: empty.txt`; file present on disk. | Pass |
| N06.4 | Compare original, uploaded and downloaded hashes | All three corresponding SHA-256 values matched for each filename; server copies remained present. | Pass |
| N06.5 | Enter #ftplist directly | Three filenames returned. | Pass |
| N06.6 | Enter #ftpget sample.txt directly after download | Duplicate destination rejected; request reached the download handler. Also covers N07.2. | Pass |
| N07.1 | Duplicate upload of sample.txt | Rejected; original server file remained present. Initial error exposed destination path (D02). | Pass (rejection) |
| N07.2 | Duplicate download of sample.txt | Rejected; existing local file remained present. Initial error exposed destination path (D02). | Pass (rejection) |
| N07.3 | Request missing.txt | `File operation failed: File not found or not a regular file.` | Pass |
| N07.4 | Request ../sample.txt | `File operation failed: Invalid filename.` | Pass |
| N07.5a | Enter #ftplist extra | `Usage: #ftplist`. | Pass |
| N07.5b | Enter #ftpget without filename | `Usage: #ftpget <filename>`. | Pass |
| N08.1 | Ordinary chat in commons | Harsh received Johnny's message. | Pass |
| N08.2 | Harsh joins gaming; Johnny sends ordinary chat | Harsh joined gaming and did not receive the commons message. | Pass |
| N08.3 | Johnny sends private message to Harsh | Harsh received the PM across rooms; no sender echo. | Pass |
| N08.4 | Harsh sends global yell | Both GUIs received the message. | Pass |
| N08.5 | Johnny enters #who while Harsh is in gaming | Johnny alone listed in his room; Harsh received no list. | Pass |
| N08.6 | Harsh requests File List in gaming | All three filenames returned to Harsh only. | Pass |
| N09.1 | Harsh clicks Close | Connection closed; server logged Harsh's disconnection. | Pass |
| N09.2 | File List and Save while disconnected | Both returned `Open a connection first.` | Pass |
| N09.3 | Open, log in and request file list | Harsh returned to commons and received all three filenames. | Pass |
| N09.4 | Stop server with connected clients | Both GUIs reported `Connection to server lost.` and remained open. | Pass |
| N09.5 | Quit clients | Both processes returned to CMD normally. Window X was tested separately in R08. | Pass (window X verified in R08) |

Additional observations: The previously uploaded sample.txt remained available after restarting the server. A file list request made before login returned `Please login first.` Both runtime folders retained three files after N07, with unchanged displayed sizes and modification times. The SHA-256 comparisons were performed before N07, not repeated immediately afterward.

## Defects and corrections

| ID | Observation and cause | Correction | Retest |
|---|---|---|---|
| D01 | Pasting a quoted Windows path into Browse caused `InvalidPathException` in `GUIConsole.browse()` when converting the selected File to a Path. The GUI stayed open, but the exception was printed in CMD. | Validate a temporary Path using `Files.isRegularFile()` and catch `InvalidPathException` before changing the previous valid selection. Display an actionable error. | R01–R04 passed. |
| D02 | Duplicate upload and download attempts were correctly rejected, but exception messages included absolute destination paths. | Catch `FileAlreadyExistsException` in the shared `FileTransfer.save()` method and report the filename instead. Use a generic message for other write failures; retain `CREATE_NEW` to prevent overwrites. | R05–R07 passed. |

Changes were limited to `GUIConsole.java` and `FileTransfer.java`. Both versions compiled successfully, and the corrected application was tested again using the same Windows launch procedure.

## Targeted regression tests (corrected implementation)

| ID | Test | Actual result | Status |
|---|---|---|---|
| R01 | Normal Browse | Original sample.txt selected correctly; no upload on Browse. | Pass |
| R02 | Paste unquoted absolute path | Downloaded PNG selected correctly by its path. | Pass |
| R03 | Paste quoted absolute path | `Invalid file path. Remove quotation marks and try again.` On repeated testing in the intended order, the previous valid PNG selection remained and no new CMD stack trace appeared. | Pass |
| R04 | Cancel Browse | Previous valid PNG selection remained. | Pass |
| R05 | Duplicate upload | `File operation failed: A file named sample.txt already exists.` No absolute destination path displayed. | Pass |
| R06 | Duplicate download | `Download failed: A file named sample.txt already exists.` No absolute destination path displayed. | Pass |
| R07 | Upload/download a new retest.txt | Johnny uploaded it; server list count became 4. Harsh refreshed the list and downloaded it. All three corresponding hashes matched. | Pass |
| R08 | Close Harsh's GUI with window X while connected | Harsh's process terminated; server logged his disconnection. Johnny remained responsive, then quit normally. | Pass |

## File integrity evidence

PowerShell `Get-FileHash` with the SHA-256 algorithm was used to compare the actual files. Each value below was identical for the original, server upload and client download of the named file (three copies per filename). The first three comparisons were performed in N06.4; retest.txt was compared in R07 after the corrections.

| Filename | SHA-256 (identical across all three copies) |
|---|---|
| binary sample-cosmos.png | `A8AFCF114A061B04363805DBAE3091AC76FC8D75B891744B7C0714610D3CC4E7` |
| empty.txt | `E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855` |
| sample.txt | `CDB750EECB4DD3845DF2DBC7C383785044C9857B8A65AD904A2325CA3E7A6D5D` |
| retest.txt | `5480A4DA67E4959674FFBD52D3AD5E82B92C8EDAC84CBE3D49D38B7EA31ACEAE` |

**Result:** All four tested file transfers preserved the original contents, including the binary and empty files. Twelve hash readings were compared in four groups of three.

Example commands, run in PowerShell from the project root (with test originals in the sibling folder):

```powershell
Get-FileHash "..\FTP_Test_Files\retest.txt" -Algorithm SHA256 | Format-List
Get-FileHash ".\uploads\retest.txt" -Algorithm SHA256 | Format-List
Get-FileHash ".\downloads\retest.txt" -Algorithm SHA256 | Format-List
```

## Build and execution observations

The initial NetBeans simultaneous-run configuration produced a `NoSuchMethodError` involving the framework's `clientConnected` method. A separate early CMD launch also failed with `ClassNotFoundException`. With Compile on Save disabled, Clean and Build followed by direct CMD execution from the project root worked. The exact root cause of the IDE-specific error was not conclusively established. Subsequent builds, including the build after the second commit, succeeded with ten sources and the inherited unchecked-operations notice.

## Version control and delivery (N10)

| ID | Check | Final status |
|---|---|---|
| N10.1 | SF1–SF3 remain separate and unchanged | Confirmed by separate NetBeans projects and folders, and by my confirmation that I did not edit them during FTP development. |
| N10.2 | README and test results | Completed and reviewed. |
| N10.3 | Repository cleanliness and configuration review | Passed. Git status, tracked files and ignore rules were verified. |
| N10.4 | Documentation commit and push | Passed. Both Markdown files were published, rendered correctly and linked successfully. |
| N10.5 | Fresh-clone build, smoke test and instructor access | Passed on December 17, 2026. The public repository was cloned into a separate directory, all ten Java sources compiled successfully, both GUI clients connected and logged in, and retest.txt was uploaded and downloaded with matching SHA-256 hashes. Both clients terminated normally, the working tree remained clean and anonymous repository access was verified. |

Verified remote source history on `master`:

| Commit | Description |
|---|---|
| `cdac7e5` | Add file transfer functionality to existing chat framework |
| `d7ac005` | Fix invalid file paths and improve file transfer error handling. |
| `523f513` | Add final project documentation and verified test results |

All three commits were visible in the GitHub repository history. All planned delivery verification checks were completed successfully.

## Scope and lessons learned

The manual tests I completed in this project covered the main upload, listing and download workflows, error handling, existing chat behavior, and connection lifecycle. They did not independently verify the final revision on other operating systems or physical machines, the optional typed upload command, the 10 MiB boundary, every malformed serialized payload, or every possible filesystem/network error. The direct `#ftpget` command was checked with a duplicate destination; successful downloads were verified through the GUI button.

Manual testing revealed an invalid-path edge case that successful builds and normal transfers alone did not expose. Comparing file hashes provided stronger evidence than relying only on success messages or displayed file sizes. Reusing the shared file-transfer helper made it possible for me to correct duplicate-file messages for both upload and download without duplicating the fix. Keeping the source changes separate from runtime data and using a separate defect-fix commit also made the project history easier to review.
