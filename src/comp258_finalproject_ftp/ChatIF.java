// Name: Jiahui Liu (Johnny)
// Course: COMP-258, Data Structures and Frameworks
// Program: Business Information Systems
// Lab: Final Project - FTP

package comp258_finalproject_ftp;

/**
 * This interface implements the abstract method used to display
 * objects onto the client or server UIs.
 */
public interface ChatIF 
{
  /**
   * Method that when overridden is used to display objects onto
   * a UI.
   */
  // SF2 also uses this method once per username in the #who response.
  public abstract void display(String message);

  // A default method lets the console display filenames without requiring Swing.
  // GUIConsole overrides it to replace the contents of its combo box instead.
  default void displayFileList(java.util.ArrayList<String> files) {
    display("Files on server:");
    for (String file : files) display(file);
    if (files.isEmpty()) display("No files available.");
  }
}
