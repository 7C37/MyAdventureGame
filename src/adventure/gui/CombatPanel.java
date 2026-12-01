package adventure.gui;
import adventure.characters.*;
import adventure.combat.*;
import java.awt.*;
import javax.swing.*;

/** displays combat data and plays action animations */
public class CombatPanel extends JPanel {
    /** active backend fight */
    private Combat battle; //combat rules
    /** battle completion handler */
    private Runnable finished; //returns to adventure
    /** exit handler */
    private Runnable exit; //returns to menu
    /** current zone */
    private String zone; //stage name
    /** animated combatants */
    private SpritePanel heroArt,enemyArt; //sprite displays
    /** status bars */
    private JProgressBar hp,ap,resource,enemyHp; //live stats
    /** combat messages */
    private JLabel blockText,intentText,output; //live labels
    /** ability controls */
    private JButton[] skills; //class actions
    /** turn control */
    private JButton endButton; //manual turn end
    /** animation lock */
    private boolean animating; //blocks double clicks
    /** testing option */
    private final boolean testingCards; //selected in options
    /** testing controls */
    private JButton killButton,dieButton; //optional cards

    /** configures combat window
     * @param testingCards show instant win/loss controls
     */
    public CombatPanel(boolean testingCards) {
        this.testingCards=testingCards;
        setLayout(new BorderLayout(12,12));
        setBackground(new Color(23,27,39));
        setBorder(BorderFactory.createEmptyBorder(18,22,18,22));
    }
    /** starts new fight with existing backend
     * @param battle active combat
     * @param zone stage name
     * @param finished resolves finished battle
     * @param exit main menu callback
     */
    public void start(Combat battle,String zone,Runnable finished,Runnable exit) {
        this.battle=battle;
        this.zone=zone;
        this.finished=finished;
        this.exit=exit;
        animating=false;
        buildScreen();
        updateStats("Enemy intent is visible before you act.");
    }
    /** creates colored progress bar
     * @param color fill color
     * @return status bar
     */
    private JProgressBar bar(Color color) {
        JProgressBar value=new JProgressBar(); //dynamic status
        value.setForeground(color);
        value.setStringPainted(true);
        return value;
    }
    /** updates progress bar data
     * @param value bar to update
     * @param amount current value
     * @param maximum stat cap
     * @param name display name
     */
    private void setBar(JProgressBar value,int amount,int maximum,String name) {
        value.setMaximum(Math.max(1,maximum));
        value.setValue(Math.max(0,Math.min(amount,maximum)));
        value.setString(name+": "+amount+"/"+maximum);
    }
    /** creates player or enemy column
     * @param player true for player
     * @return fighter panel
     */
    private JPanel fighter(boolean player) {
        JPanel panel=new JPanel(); //fighter column
        panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));
        panel.setOpaque(false); //shows zone background behind fighter
        panel.setBorder(BorderFactory.createEmptyBorder(18,22,18,22));
        JLabel name=new JLabel(player?battle.getPlayer().getName():battle.getEnemy().getName()); //fighter name
        name.setFont(new Font("SansSerif",Font.BOLD,24));
        name.setForeground(Color.WHITE);
        panel.add(name);
        panel.add(Box.createVerticalStrut(16));
        if(player) {
            hp=bar(new Color(192,62,62)); //hero health
            ap=bar(new Color(210,160,55)); //action points
            resource=bar(new Color(71,143,200)); //class resource
            panel.add(hp);
            panel.add(Box.createVerticalStrut(10));
            panel.add(ap);
            panel.add(Box.createVerticalStrut(10));
            panel.add(resource);
            blockText=new JLabel(); //temporary shield
            blockText.setForeground(Color.WHITE);
            panel.add(Box.createVerticalStrut(10));
            panel.add(blockText);
        } else {
            enemyHp=bar(new Color(192,62,62)); //enemy health
            panel.add(enemyHp);
            intentText=new JLabel(); //enemy next move
            intentText.setForeground(Color.WHITE);
            panel.add(Box.createVerticalStrut(12));
            panel.add(intentText);
        }
        panel.add(Box.createVerticalGlue());
        SpritePanel art=player?makeHeroSprite():makeEnemySprite(); //animated sprite
        if(player) heroArt=art;
        else enemyArt=art;
        art.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(art);
        panel.add(Box.createVerticalGlue());
        return panel;
    }
    /** loads chosen hero animations
     * @return animated hero
     */
    private SpritePanel makeHeroSprite() {
        String base="assets/images/characters/"; //character art folder
        return switch(battle.getPlayer().getName()) {
            case "Warrior" -> {
                SpritePanel sprite=new SpritePanel(base+"WarriorIdle.png",100,64,3);
                sprite.register("attack",base+"WarriorAttack.png",100,64,false);
                sprite.register("hurt",base+"WarriorHurt.png",100,64,false);
                sprite.register("death",base+"WarriorDeath.png",100,64,false);
                sprite.register("defend",base+"WarriorDefend.png",100,64,false);
                yield sprite;
            }
            case "Rogue" -> {
                SpritePanel sprite=new SpritePanel(base+"RogueIdle.png",32,32,6);
                sprite.register("attack",base+"RogueAttack.png",32,32,false);
                sprite.register("hurt",base+"RogueHurt.png",32,32,false);
                sprite.register("death",base+"RogueDeath.png",32,32,false);
                sprite.register("defend",base+"RogueDefend.png",32,32,false);
                yield sprite;
            }
            default -> {
                SpritePanel sprite=new SpritePanel(base+"WizardIdle.png",32,48,6);
                sprite.register("attack",base+"WizardCast.png",48,48,false);
                sprite.register("hurt",base+"WizardHurt.png",32,48,false);
                sprite.register("death",base+"WizardDeath.png",32,48,false,6);
                sprite.register("defend",base+"WizardCast.png",48,48,false);
                yield sprite;
            }
        };
    }
    /** loads temporary bat animations
     * @return animated enemy
     */
    private SpritePanel makeEnemySprite() {
        String base="assets/images/enemies/"; //enemy art folder
        SpritePanel sprite=new SpritePanel(base+"EnemyIdle.png",16,16,11);
        sprite.register("attack",base+"EnemyAttack.png",16,16,false);
        sprite.register("hurt",base+"EnemyHurt.png",16,16,false);
        sprite.register("death",base+"EnemyDeath.png",16,16,false);
        return sprite;
    }
    /** builds combat interface once per fight */
    private void buildScreen() {
        removeAll();
        JLabel heading=new JLabel(zone+"  |  COMBAT",SwingConstants.CENTER); //stage caption
        heading.setFont(new Font("SansSerif",Font.BOLD,24));
        heading.setForeground(Color.WHITE);
        add(heading,BorderLayout.NORTH);
        JPanel fighters=new StageBackground(zone); //zone artwork
        fighters.setLayout(new GridLayout(1,2,14,0)); //both combatants
        fighters.add(fighter(true));
        fighters.add(fighter(false));
        add(fighters,BorderLayout.CENTER);
        JPanel footer=new JPanel(new BorderLayout(6,10)); //cards and actions
        footer.setBackground(getBackground());
        Ability[] abilities=battle.getPlayer().getAbilities(); //class moves
        JPanel buttons=new JPanel(new GridLayout(0,testingCards?4:3,10,10)); //flexible card grid
        buttons.setBackground(getBackground());
        skills=new JButton[abilities.length];
        for(int i=0;i<abilities.length;i++) {
            int index=i; //selected move index
            Ability ability=abilities[i]; //move data
            String caption="<html><center><b>"+ability.name()+"</b><br>"+ability.apCost()+" AP | "+ability.resourceCost()+" "+battle.getPlayer().getResourceName()+"</center></html>"; //card caption
            JButton button=new JButton(caption); //ability card
            button.setFont(new Font("SansSerif",Font.PLAIN,14));
            button.setBackground(new Color(67,71,94));
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.addActionListener(e->useAbility(index));
            skills[i]=button;
            buttons.add(button);
        }
        if(testingCards) {
            killButton=new JButton("KILL (TEST)"); //instant enemy defeat
            dieButton=new JButton("DIE (TEST)"); //instant player defeat
            killButton.addActionListener(e->testFinish(true));
            dieButton.addActionListener(e->testFinish(false));
            buttons.add(killButton);
            buttons.add(dieButton);
        }
        endButton=new JButton("END TURN"); //manual turn control
        endButton.addActionListener(e->endTurn());
        buttons.add(endButton);
        footer.add(buttons,BorderLayout.CENTER);
        JPanel info=new JPanel(new BorderLayout()); //feedback and exit
        info.setBackground(getBackground());
        output=new JLabel(); //combat message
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
    /** refreshes stats without restarting animations
     * @param message latest combat result
     */
    private void updateStats(String message) {
        GameCharacter hero=battle.getPlayer(); //active player
        Enemy enemy=battle.getEnemy(); //active enemy
        setBar(hp,hero.getHealth(),hero.getMaxHealth(),"HP");
        setBar(ap,hero.getAP(),hero.getMaxAP(),"AP");
        setBar(resource,hero.getResource(),hero.getMaxResource(),hero.getResourceName());
        setBar(enemyHp,enemy.getHealth(),enemy.getMaxHealth(),"HP");
        blockText.setText("Block: "+battle.getBlock());
        intentText.setText("Next action: "+enemy.getIntent());
        output.setText(message);
        for(JButton skill:skills) skill.setEnabled(!animating&&!battle.isOver());
        endButton.setEnabled(!animating&&!battle.isOver());
        if(testingCards) {
            killButton.setEnabled(!animating&&!battle.isOver());
            dieButton.setEnabled(!animating&&!battle.isOver());
        }
    }
    /** uses a skill and plays its animation
     * @param index chosen ability index
     */
    private void useAbility(int index) {
        if(animating||battle.isOver()) return;
        Ability ability=battle.getPlayer().getAbilities()[index]; //chosen move
        int beforeAP=battle.getPlayer().getAP(); //detect failed move
        int beforeEnemyHP=battle.getEnemy().getHealth(); //detect damage
        String result=battle.playAbility(index); //backend action
        if(battle.getPlayer().getAP()==beforeAP) {
            updateStats(result); //invalid move
            return;
        }
        animating=true;
        updateStats(result);
        String action=ability.damage()>0?"attack":"defend"; //temporary animation mapping
        heroArt.playOnce(action,()->{
            if(battle.getEnemy().getHealth()<=0)
                enemyArt.playOnce("death",()->finishAction(result));
            else if(battle.getEnemy().getHealth()<beforeEnemyHP)
                enemyArt.playOnce("hurt",()->finishAction(result));
            else finishAction(result);
        });
    }
    /** ends turn and animates enemy response */
    private void endTurn() {
        if(animating||battle.isOver()) return;
        int beforeHP=battle.getPlayer().getHealth(); //health before turn
        int beforeBlock=battle.getBlock(); //block before turn
        String intent=battle.getEnemy().getIntent(); //current enemy intent
        String result=battle.endTurn(); //backend turn rules
        animating=true;
        updateStats(result);
        boolean attacked=intent.toLowerCase().contains("attack")||battle.getPlayer().getHealth()<beforeHP||battle.getBlock()<beforeBlock; //detect enemy attack
        if(!attacked) {
            finishAction(result);
            return;
        }
        enemyArt.playOnce("attack",()->{
            if(!battle.getPlayer().isAlive())
                heroArt.playOnce("death",()->finishAction(result));
            else if(battle.getPlayer().getHealth()<beforeHP)
                heroArt.playOnce("hurt",()->finishAction(result));
            else finishAction(result);
        });
    }
    /** forces victory or defeat for testing
     * @param killEnemy true for win, false for loss
     */
    private void testFinish(boolean killEnemy) {
        if(!testingCards||animating||battle.isOver()) return;
        String result=battle.debugFinish(killEnemy); //backend testing action
        animating=true;
        updateStats(result);
        SpritePanel target=killEnemy?enemyArt:heroArt; //defeated character
        target.playOnce("death",()->finishAction(result));
    }
    /** resumes input or resolves completed battle
     * @param result latest message
     */
    private void finishAction(String result) {
        animating=false;
        if(battle.isOver()) finished.run();
        else updateStats(result);
    }
}

