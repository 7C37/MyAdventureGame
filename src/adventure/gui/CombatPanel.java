package adventure.gui;
import adventure.characters.*;
import adventure.combat.*;
import java.awt.*;
import javax.swing.*;

/** displays combat and sends actions to phase 1 rules */
public class CombatPanel extends JPanel {
    /** active fight */
    private Combat battle; //backend combat
    /** battle completion handler */
    private Runnable finished; //returns to map/result
    /** menu exit handler */
    private Runnable exit; //returns to main menu
    /** displayed zone */
    private String zone; //stage title
    /** latest combat message */
    private String message="Choose an ability or end your turn."; //action feedback

    /** creates reusable combat screen */
    public CombatPanel() {
        setLayout(new BorderLayout(12,12));
        setBackground(new Color(23,27,39));
        setBorder(BorderFactory.createEmptyBorder(18,22,18,22));
    }
    /** connects screen to current fight
     * @param battle current combat
     * @param zone stage name
     * @param finished runs after win or defeat
     * @param exit returns to main menu
     */
    public void start(Combat battle,String zone,Runnable finished,Runnable exit) {
        this.battle=battle;
        this.zone=zone;
        this.finished=finished;
        this.exit=exit;
        message="Enemy intent is visible before you act.";
        refresh();
    }
    /** creates colored progress bar
     * @param current current stat
     * @param maximum stat maximum
     * @param color bar color
     * @param text visible caption
     * @return progress bar
     */
    private JProgressBar bar(int current,int maximum,Color color,String text) {
        JProgressBar bar=new JProgressBar(0,Math.max(1,maximum)); //stat bar
        bar.setValue(Math.max(0,Math.min(current,maximum)));
        bar.setForeground(color);
        bar.setString(text+": "+current+"/"+maximum);
        bar.setStringPainted(true);
        return bar;
    }
    /** makes character status box
     * @param hero true for player, false for enemy
     * @return status panel
     */
    private JPanel fighter(boolean hero) {
        JPanel panel=new JPanel(); //fighter column
        panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));
        panel.setBackground(new Color(40,47,64));
        panel.setBorder(BorderFactory.createEmptyBorder(22,22,22,22));
        JLabel name=new JLabel(hero?battle.getPlayer().getName():battle.getEnemy().getName()); //combatant name
        name.setFont(new Font("SansSerif",Font.BOLD,25));
        name.setForeground(Color.WHITE);
        panel.add(name);
        panel.add(Box.createVerticalStrut(20));
        if(hero) {
            GameCharacter player=battle.getPlayer(); //active character
            panel.add(bar(player.getHealth(),player.getMaxHealth(),new Color(192,62,62),"HP"));
            panel.add(Box.createVerticalStrut(12));
            panel.add(bar(player.getAP(),player.getMaxAP(),new Color(210,160,55),"AP"));
            panel.add(Box.createVerticalStrut(12));
            panel.add(bar(player.getResource(),player.getMaxResource(),new Color(71,143,200),player.getResourceName()));
            panel.add(Box.createVerticalStrut(16));
            JLabel block=new JLabel("Block: "+battle.getBlock()); //temporary shield
            block.setForeground(Color.WHITE);
            panel.add(block);
        } else {
            Enemy enemy=battle.getEnemy(); //active enemy
            panel.add(bar(enemy.getHealth(),enemy.getMaxHealth(),new Color(192,62,62),"HP"));
            panel.add(Box.createVerticalStrut(16));
            JLabel intent=new JLabel("Next action: "+enemy.getIntent()); //visible intent
            intent.setForeground(Color.WHITE);
            panel.add(intent);
        }
        panel.add(Box.createVerticalGlue());
        JLabel art=new JLabel(hero?"Hero animation goes here":"Enemy animation goes here"); //sprite placeholder
        art.setForeground(new Color(170,179,196));
        art.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(art);
        panel.add(Box.createVerticalGlue());
        return panel;
    }
    /** creates one skill card button
     * @param ability selected skill
     * @param index zero-based slot
     * @return clickable card
     */
    private JButton skillButton(Ability ability,int index) {
        String caption="<html><center><b>"+ability.name()+"</b><br>"+ability.apCost()+" AP | "+ability.resourceCost()+" "+battle.getPlayer().getResourceName()+"</center></html>"; //card text
        JButton button=new JButton(caption); //ability card
        button.setFont(new Font("SansSerif",Font.PLAIN,14));
        button.setBackground(new Color(67,71,94));
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.addActionListener(e->act(index));
        return button;
    }
    /** sends ability to backend then refreshes
     * @param index selected slot
     */
    private void act(int index) {
        message=battle.playAbility(index);
        if(battle.isOver()) finished.run();
        else refresh();
    }
    /** ends turn only when button clicked */
    private void endTurn() {
        message=battle.endTurn();
        if(battle.isOver()) finished.run();
        else refresh();
    }
    /** updates all displayed combat values */
    private void refresh() {
        removeAll();
        JLabel heading=new JLabel(zone+"  |  COMBAT",SwingConstants.CENTER); //battle header
        heading.setFont(new Font("SansSerif",Font.BOLD,24));
        heading.setForeground(Color.WHITE);
        add(heading,BorderLayout.NORTH);
        JPanel fighters=new JPanel(new GridLayout(1,2,14,0)); //hero and enemy
        fighters.add(fighter(true));
        fighters.add(fighter(false));
        add(fighters,BorderLayout.CENTER);
        JPanel footer=new JPanel(new BorderLayout(6,10)); //cards and feedback
        footer.setBackground(getBackground());
        JPanel cards=new JPanel(new GridLayout(2,3,10,10)); //five moves and end turn
        cards.setBackground(getBackground());
        Ability[] abilities=battle.getPlayer().getAbilities(); //class moves
        for(int i=0;i<abilities.length;i++) cards.add(skillButton(abilities[i],i));
        JButton end=new JButton("END TURN"); //manual turn end
        end.addActionListener(e->endTurn());
        cards.add(end);
        footer.add(cards,BorderLayout.CENTER);
        JPanel info=new JPanel(new BorderLayout()); //message and exit
        info.setBackground(getBackground());
        JLabel output=new JLabel(message); //last action
        output.setForeground(Color.WHITE);
        info.add(output,BorderLayout.CENTER);
        JButton quit=new JButton("Main Menu"); //return navigation
        quit.addActionListener(e->exit.run());
        info.add(quit,BorderLayout.EAST);
        footer.add(info,BorderLayout.SOUTH);
        add(footer,BorderLayout.SOUTH);
        revalidate();
        repaint();
    }
}

