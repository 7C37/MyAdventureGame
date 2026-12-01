package adventure.gui;
import javax.swing.SwingUtilities;

/** starts the phase 2 graphical interface */
public final class SwingApp {
    /** prevents launcher instances */
    private SwingApp() {}

    /** launches gui on swing's event thread
     * @param args unused command-line args
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GameWindow().setVisible(true));
    }
}
