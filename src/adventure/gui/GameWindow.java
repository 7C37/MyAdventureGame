package adventure.gui;
import adventure.characters.*;
import adventure.game.AdventureGame;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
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
    /** optional utility-based enemy decision making */
    private boolean intelligentEnemies; //legacy cycle by default
    /** live appearance controls */
    private JLabel modeNotice; //menu mode indicator
    private JCheckBox musicOption,effectsOption; //audio settings widgets

    /** builds the phase 2 window */
    public GameWindow() {
        super("My Adventure Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100,700);
        setMinimumSize(new Dimension(900,650));
        setLocationRelativeTo(null);
        pages.add(menuPanel(),"menu");
        pages.add(optionsPanel(),"options");
        pages.add(characterPanel(),"characters");
        pages.add(runPanel,"run");
        setContentPane(pages);
        cards.show(pages,"menu");
        addWindowListener(new WindowAdapter() {
            /** starts audio after opening and closes clips when exiting */
            @Override public void windowOpened(WindowEvent e) { SoundManager.playMusic("exploration"); }
            @Override public void windowClosed(WindowEvent e) { SoundManager.shutdown(); }
        });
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
        label.putClientProperty("baseSize",size); //remember font size for resizing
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
        button.putClientProperty("baseSize",17); //remember button font size
        button.addActionListener(e->{ SoundManager.effect("ClickSound"); action.run(); });
        return button;
    }
    /** adds gap to menu column
     * @param group target menu
     */
    private void space(JPanel group) {
        group.add(Box.createVerticalStrut(18));
    }
    /** scales menus at different window sizes without stretching artwork
     * @param screen owning screen
     * @param group stacked controls
     */
    private void responsiveMenu(JPanel screen,JPanel group) {
        screen.addComponentListener(new ComponentAdapter() {
            /** updates visible menu when the window is resized */
            @Override public void componentResized(ComponentEvent e) { resizeMenu(screen,group); }
        });
    }
    /** sizes a menu around its controls
     * @param screen screen dimensions
     * @param group menu controls
     */
    private void resizeMenu(JPanel screen,JPanel group) {
        if(screen.getWidth()<100||screen.getHeight()<100) return;
        double scale=Math.max(1,Math.min(1.65,Math.min(screen.getWidth()/1100.0,screen.getHeight()/700.0))); //shared menu scale
        int pad=(int)Math.round(24*scale),side=(int)Math.round(36*scale); //scaled padding
        int width=(int)Math.round(310*scale),height=(int)Math.round(45*scale); //button sizes
        group.setBorder(BorderFactory.createEmptyBorder(pad,side,pad,side));
        for(Component c:group.getComponents()) {
            if(c instanceof JLabel label) {
                int base=(int)label.getClientProperty("baseSize"); //original font size
                label.setFont(label.getFont().deriveFont((float)(base*scale)));
            } else if(c instanceof JButton button) {
                button.setFont(button.getFont().deriveFont((float)(17*scale)));
                Dimension d=new Dimension(width,height); //shared control dimensions
                button.setPreferredSize(d);
                button.setMaximumSize(d);
            } else if(c instanceof JCheckBox toggle) {
                toggle.setFont(new Font("SansSerif",Font.PLAIN,(int)Math.round(17*scale)));
            }
        }
        group.revalidate();
        group.repaint();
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
        modeNotice=label("",14); //explains text mode when enabled
        modeNotice.setText(AssetMode.canUseIllustratedMode()?"Text mode - selected in Options":"Text mode - optional media not installed");
        modeNotice.setVisible(!AssetMode.hasFullAssets());
        group.add(modeNotice);
        space(group);
        group.add(button("New Game",()->cards.show(pages,"characters")));
        space(group);
        group.add(button("Options",()->cards.show(pages,"options")));
        space(group);
        group.add(button("Exit",()->dispose()));
        panel.add(group);
        responsiveMenu(panel,group); //scale centered menu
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
        JCheckBox ai=new JCheckBox("Enable intelligent enemy AI (new games)",intelligentEnemies); //extra credit
        ai.setBackground(group.getBackground());
        ai.setForeground(Color.WHITE);
        ai.setAlignmentX(Component.CENTER_ALIGNMENT);
        ai.addActionListener(e->{
            intelligentEnemies=ai.isSelected();
            adventure.util.GameLogger.info("OPTION intelligentEnemyAI="+intelligentEnemies);
        });
        group.add(ai);
        space(group);
        JCheckBox illustrated=new JCheckBox("Enable illustrated mode (requires assets)",AssetMode.hasFullAssets()); //display mode
        illustrated.setBackground(group.getBackground());
        illustrated.setForeground(Color.WHITE);
        illustrated.setAlignmentX(Component.CENTER_ALIGNMENT);
        illustrated.setEnabled(AssetMode.canUseIllustratedMode()); //cannot draw media if missing
        illustrated.addActionListener(e->{
            AssetMode.setIllustratedMode(illustrated.isSelected()); //switch without changing game rules
            adventure.util.GameLogger.info("OPTION illustratedMode="+AssetMode.hasFullAssets());
            SoundManager.refreshMode(); //mute or restore the chosen music
            updateModeOptions(); //redraw menu and update audio controls
        });
        group.add(illustrated);
        space(group);
        JCheckBox music=new JCheckBox("Enable music",AssetMode.hasFullAssets()&&SoundManager.isMusicEnabled()); //music setting
        music.setBackground(group.getBackground());
        music.setForeground(Color.WHITE);
        music.setAlignmentX(Component.CENTER_ALIGNMENT);
        music.addActionListener(e->SoundManager.setMusicEnabled(music.isSelected()));
        music.setEnabled(AssetMode.hasFullAssets()); //media unavailable in text mode
        group.add(music);
        musicOption=music; //keep control for mode switches
        space(group);
        JCheckBox sounds=new JCheckBox("Enable sound effects",AssetMode.hasFullAssets()&&SoundManager.isEffectsEnabled()); //sfx setting
        sounds.setBackground(group.getBackground());
        sounds.setForeground(Color.WHITE);
        sounds.setAlignmentX(Component.CENTER_ALIGNMENT);
        sounds.addActionListener(e->SoundManager.setEffectsEnabled(sounds.isSelected()));
        sounds.setEnabled(AssetMode.hasFullAssets()); //media unavailable in text mode
        group.add(sounds);
        effectsOption=sounds; //keep control for mode switches
        space(group);
        group.add(button("Back",()->cards.show(pages,"menu")));
        panel.add(group);
        responsiveMenu(panel,group); //scale centered menu
        return panel;
    }
    /** refreshes menu appearance and audio controls after a mode change */
    private void updateModeOptions() {
        boolean enhanced=AssetMode.hasFullAssets(); //current presentation
        if(modeNotice!=null) {
            modeNotice.setText(AssetMode.canUseIllustratedMode()?"Text mode - selected in Options":"Text mode - optional media not installed");
            modeNotice.setVisible(!enhanced);
            modeNotice.getParent().revalidate();
        }
        if(musicOption!=null) {
            musicOption.setEnabled(enhanced);
            musicOption.setSelected(enhanced&&SoundManager.isMusicEnabled()); //keep saved preference
        }
        if(effectsOption!=null) {
            effectsOption.setEnabled(enhanced);
            effectsOption.setSelected(enhanced&&SoundManager.isEffectsEnabled());
        }
        pages.repaint(); //ArtPanel responds to current mode during painting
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
        responsiveMenu(panel,group); //scale centered menu
        return panel;
    }
    /** returns to the main menu and restores exploration music */
    private void returnToMenu() {
        SoundManager.playMusic("exploration");
        cards.show(pages,"menu");
    }
    /** starts graphical run from selected hero
     * @param hero chosen character
     */
    private void startRun(GameCharacter hero) {
        game=new AdventureGame(hero,intelligentEnemies); //new runs use selected ai mode
        runPanel.removeAll();
        runPanel.setLayout(new BorderLayout());
        runPanel.add(new AdventurePanel(game,this::returnToMenu,testingCards),BorderLayout.CENTER);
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
            if(!AssetMode.canUseIllustratedMode()) {
                setBackground(new Color(23,27,39)); //no external background available
                return;
            }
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
            if(art==null||!AssetMode.hasFullAssets()) return; //toggle backdrop without reload
            double scale=Math.max(getWidth()/(double)art.getWidth(),getHeight()/(double)art.getHeight()); //cover screen
            int w=(int)(art.getWidth()*scale),h=(int)(art.getHeight()*scale); //scaled size
            g.drawImage(art,(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);
        }
    }
}




