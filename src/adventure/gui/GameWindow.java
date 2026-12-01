package adventure.gui;
import adventure.characters.*;
import adventure.game.AdventureGame;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.*;

/** manages gui screens and starts adventure runs */
public class GameWindow extends JFrame {
    /** screen navigator */
    private final CardLayout cards=new CardLayout(); //page switcher
    /** screen container */
    private final JPanel pages=new JPanel(cards); //all screens
    /** current game */
    private AdventureGame game; //selected hero and run
    /** adventure screen */
    private final JPanel runPanel=plainPanel(); //active run container
    /** testing option */
    private boolean testingCards; //false by default

    /** builds the phase 2 window */
    public GameWindow() {
        super("My Adventure Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100,700);
        setMinimumSize(new Dimension(850,550));
        setLocationRelativeTo(null);
        pages.add(menuPanel(),"menu");
        pages.add(optionsPanel(),"options");
        pages.add(characterPanel(),"characters");
        pages.add(runPanel,"run");
        setContentPane(pages);
        cards.show(pages,"menu");
    }
    /** builds shared dark screen
     * @return screen panel
     */
    private JPanel plainPanel() {
        JPanel panel=new JPanel(new GridBagLayout()); //centered screen
        panel.setBackground(new Color(23,27,39));
        return panel;
    }
    /** builds centered menu group
     * @return stacked controls
     */
    private JPanel stack() {
        JPanel group=new JPanel(); //menu column
        group.setLayout(new BoxLayout(group,BoxLayout.Y_AXIS));
        group.setBorder(BorderFactory.createEmptyBorder(24,36,24,36));
        group.setBackground(new Color(14,19,29));
        return group;
    }
    /** creates styled label
     * @param value displayed text
     * @param size font size
     * @return centered label
     */
    private JLabel label(String value,int size) {
        JLabel label=new JLabel(value); //screen text
        label.setFont(new Font("SansSerif",Font.BOLD,size));
        label.setForeground(Color.WHITE);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }
    /** creates menu button
     * @param name button label
     * @param action click behavior
     * @return styled button
     */
    private JButton button(String name,Runnable action) {
        JButton button=new JButton(name); //navigation control
        button.setFont(new Font("SansSerif",Font.BOLD,17));
        button.setFocusPainted(false);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setMaximumSize(new Dimension(300,45));
        button.addActionListener(e->action.run());
        return button;
    }
    /** adds gap to menu column
     * @param group target menu
     */
    private void space(JPanel group) {
        group.add(Box.createVerticalStrut(18));
    }
    /** builds main menu w/ background
     * @return main menu panel
     */
    private JPanel menuPanel() {
        JPanel panel=new ArtPanel("assets/images/backgrounds/MainMenu.png"); //menu backdrop
        panel.setLayout(new GridBagLayout());
        JPanel group=stack(); //menu content
        group.add(label("MY ADVENTURE GAME",32));
        space(group);
        group.add(label("Phase 2",16));
        space(group);
        group.add(button("New Game",()->cards.show(pages,"characters")));
        space(group);
        group.add(button("Options",()->cards.show(pages,"options")));
        space(group);
        group.add(button("Exit",()->dispose()));
        panel.add(group);
        return panel;
    }
    /** builds testing options
     * @return options screen
     */
    private JPanel optionsPanel() {
        JPanel panel=plainPanel(); //settings screen
        JPanel group=stack(); //settings controls
        group.add(label("OPTIONS",28));
        space(group);
        JCheckBox toggle=new JCheckBox("Show Kill / Die test cards",testingCards); //test switch
        toggle.setBackground(group.getBackground());
        toggle.setForeground(Color.WHITE);
        toggle.setAlignmentX(Component.CENTER_ALIGNMENT);
        toggle.addActionListener(e->testingCards=toggle.isSelected());
        group.add(toggle);
        space(group);
        group.add(button("Back",()->cards.show(pages,"menu")));
        panel.add(group);
        return panel;
    }
    /** builds character selection
     * @return selection screen
     */
    private JPanel characterPanel() {
        JPanel panel=plainPanel(); //selection screen
        JPanel group=stack(); //class choices
        group.add(label("Choose Your Character",30));
        space(group);
        group.add(button("Warrior",()->startRun(new Warrior())));
        space(group);
        group.add(button("Rogue",()->startRun(new Rogue())));
        space(group);
        group.add(button("Wizard",()->startRun(new Wizard())));
        space(group);
        group.add(button("Back",()->cards.show(pages,"menu")));
        panel.add(group);
        return panel;
    }
    /** starts graphical run from selected hero
     * @param hero chosen character
     */
    private void startRun(GameCharacter hero) {
        game=new AdventureGame(hero); //phase 1 backend
        runPanel.removeAll();
        runPanel.setLayout(new BorderLayout());
        runPanel.add(new AdventurePanel(game,()->cards.show(pages,"menu"),testingCards),BorderLayout.CENTER);
        runPanel.revalidate();
        runPanel.repaint();
        cards.show(pages,"run");
    }
    /** draws background art if installed */
    private static class ArtPanel extends JPanel {
        /** background image */
        private BufferedImage art; //optional local png

        /** loads art from project folder
         * @param path file location
         */
        public ArtPanel(String path) {
            try {
                art=ImageIO.read(new File(path));
            } catch(IOException e) {
                System.out.println("Optional menu art missing: "+path);
            }
            setBackground(new Color(23,27,39));
        }
        /** paints scaled background
         * @param g drawing context
         */
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if(art==null) return;
            double scale=Math.max(getWidth()/(double)art.getWidth(),getHeight()/(double)art.getHeight()); //cover screen
            int w=(int)(art.getWidth()*scale),h=(int)(art.getHeight()*scale); //scaled size
            g.drawImage(art,(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);
        }
    }
}


