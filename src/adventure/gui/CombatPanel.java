package adventure.gui;
import adventure.characters.*;
import adventure.combat.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.*;

/** displays combat stats, illustrated cards, and action animations */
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
    private JLabel blockText,intentText,enemyBlockText,output; //live labels
    /** ability controls */
    private JButton[] skills; //class actions
    /** turn control */
    private JButton endButton; //manual turn end
    /** animation lock */
    private boolean animating; //blocks double clicks
    /** show optional testing cards */
    private final boolean testingCards; //selected in options
    /** optional debug buttons */
    private JButton killButton,dieButton; //testing only
    /** controls that scale with window size */
    private CardRow cardRow; //illustrated card layout
    private JLabel heading; //combat title
    private JButton quit; //exit button

    /** configures combat window
     * @param testingCards whether to show test controls
     */
    public CombatPanel(boolean testingCards) {
        this.testingCards=testingCards;
        setLayout(new BorderLayout(10,10));
        setBackground(new Color(23,27,39));
        setBorder(BorderFactory.createEmptyBorder(12,18,12,18));
        addComponentListener(new ComponentAdapter() {
            /** scales non-gameplay controls with the window */
            @Override public void componentResized(ComponentEvent e) { resizeUi(); }
        });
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
        value.setPreferredSize(new Dimension(314,16));
        value.setMaximumSize(new Dimension(314,16));
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        return value;
    }
    /** sets resource bar data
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
    /** creates fighter hud above a floor-anchored sprite
     * @param player true for hero
     * @return fighter column
     */
    private JPanel fighter(boolean player) {
        JPanel panel=new JPanel(new BorderLayout(0,5)); //fighter column
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(8,12,6,12));
        JPanel stats=new JPanel(); //compact stat panel
        stats.setLayout(new BoxLayout(stats,BoxLayout.Y_AXIS));
        stats.setBackground(AssetMode.hasFullAssets()?new Color(13,18,30,195):new Color(13,18,30)); //solid in text mode to prevent repaint ghosts
        stats.setBorder(BorderFactory.createEmptyBorder(7,10,7,10));
        JLabel name=new JLabel(player?battle.getPlayer().getName():battle.getEnemy().getName()); //fighter title
        name.setFont(new Font("SansSerif",Font.BOLD,20));
        name.setForeground(Color.WHITE);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.add(name);
        stats.add(Box.createVerticalStrut(7));
        if(player) {
            hp=bar(new Color(192,62,62)); //hero health
            ap=bar(new Color(210,160,55)); //action points
            resource=bar(new Color(71,143,200)); //class resource
            stats.add(hp);
            stats.add(Box.createVerticalStrut(6));
            stats.add(ap);
            stats.add(Box.createVerticalStrut(6));
            stats.add(resource);
            blockText=new JLabel(); //hero block
            blockText.setForeground(Color.WHITE);
            blockText.setAlignmentX(Component.LEFT_ALIGNMENT);
            stats.add(Box.createVerticalStrut(6));
            stats.add(blockText);
        } else {
            enemyHp=bar(new Color(192,62,62)); //enemy health
            stats.add(enemyHp);
            intentText=new JLabel(); //enemy next move
            intentText.setForeground(Color.WHITE);
            intentText.setAlignmentX(Component.LEFT_ALIGNMENT);
            stats.add(Box.createVerticalStrut(6));
            stats.add(intentText);
            enemyBlockText=new JLabel(); //remaining enemy shield
            enemyBlockText.setForeground(Color.WHITE);
            enemyBlockText.setAlignmentX(Component.LEFT_ALIGNMENT);
            stats.add(Box.createVerticalStrut(6));
            stats.add(enemyBlockText);
        }
        SpritePanel art=player?makeHeroSprite():makeEnemySprite(); //animated fighter
        art.setFallbackLabel(player?battle.getPlayer().getName():battle.getEnemy().getName()); //text-mode fighter name
        if(player) heroArt=art;
        else enemyArt=art;
        panel.add(new AnchorHud(stats,art),BorderLayout.NORTH); //hud above its matching sprite
        panel.add(art,BorderLayout.CENTER); //all remaining height is sprite space
        return panel;
    }
    /** aligns a fixed-width hud over its sprite, not the screen edge */
    private static class AnchorHud extends JPanel {
        /** status and associated sprite */
        private final JPanel stats; //status content
        private final SpritePanel sprite; //anchor source

        /** creates anchored status region
         * @param stats hp, ap, and resource information
         * @param sprite related fighter
         */
        AnchorHud(JPanel stats,SpritePanel sprite) {
            super(null);
            this.stats=stats;
            this.sprite=sprite;
            setOpaque(false);
            add(stats);
        }
        /** reserves only the height needed for status bars
         * @return hud dimensions
         */
        @Override public Dimension getPreferredSize() {
            return new Dimension(0,stats.getPreferredSize().height);
        }
        /** centers the hud over the fighter's horizontal anchor */
        @Override public void doLayout() {
            int width=Math.min(getWidth(),stats.getPreferredSize().width); //fixed bar width
            int height=stats.getPreferredSize().height; //natural hud height
            int x=(int)Math.round(getWidth()*sprite.getHorizontalAnchor()-width/2.0); //match sprite placement
            x=Math.max(0,Math.min(getWidth()-width,x)); //stay onscreen
            stats.setBounds(x,0,width,height);
        }
    }
    /** loads chosen hero animations
     * @return animated hero
     */
    private SpritePanel makeHeroSprite() {
        String base="assets/images/characters/"; //local art folder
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
                sprite.setPlacement(0.76,true); //align witch with flat arena floor
                sprite.register("attack",base+"WizardCast.png",48,48,false);
                sprite.register("hurt",base+"WizardHurt.png",32,48,false);
                sprite.register("death",base+"WizardDeath.png",32,48,false,6);
                sprite.register("defend",base+"WizardCast.png",48,48,false);
                yield sprite;
            }
        };
    }
    /** loads matching enemy animation
     * @return animated monster or boss
     */
    private SpritePanel makeEnemySprite() {
        return EnemySprites.create(battle.getEnemy().getName());
    }
    /** centers cards and scales them to the window size */
    private static class CardRow extends JPanel {
        /** shared menu scale */
        private double scale=1; //card dimensions relative to default
        /** creates card row */
        CardRow() {
            super(null);
            setOpaque(false);
            setPreferredSize(new Dimension(0,176));
        }
        /** adjusts card row height when screen size changes
         * @param value ui scale
         */
        void setScale(double value) {
            if(Math.abs(scale-value)<0.01) return;
            scale=value;
            setPreferredSize(new Dimension(0,(int)Math.round(176*scale)));
            revalidate();
            repaint();
        }
        /** fits all cards together rather than spreading them apart */
        @Override public void doLayout() {
            int count=getComponentCount(); //number of cards
            if(count==0) return;
            int gap=(int)Math.round(9*scale); //proportional spacing
            int available=Math.max(1,getWidth()-10-(count-1)*gap); //usable width
            int width=Math.max(1,Math.min((int)Math.round(128*scale),available/count)); //scaled card width
            int height=Math.max(1,Math.min(getHeight()-4,(int)Math.round(width*252.0/180))); //card aspect
            int total=count*width+(count-1)*gap; //centered row width
            int x=(getWidth()-total)/2,y=(getHeight()-height)/2; //row origin
            for(int i=0;i<count;i++) getComponent(i).setBounds(x+i*(width+gap),y,width,height);
        }
    }
    /** scales cards and miscellaneous controls while keeping hp bars fixed */
    private void resizeUi() {
        if(cardRow==null||heading==null||getWidth()<100||getHeight()<100) return;
        double scale=Math.max(0.9,Math.min(1.65,Math.min(getWidth()/1100.0,getHeight()/700.0))); //whole ui scale
        cardRow.setScale(scale);
        heading.setFont(new Font("SansSerif",Font.BOLD,(int)Math.round(23*scale)));
        output.setFont(new Font("SansSerif",Font.PLAIN,(int)Math.round(13*scale)));
        quit.setFont(new Font("SansSerif",Font.PLAIN,(int)Math.round(13*scale)));
        quit.setPreferredSize(new Dimension((int)Math.round(110*scale),(int)Math.round(28*scale)));
        revalidate();
    }
    /** sets the same sprite scale using the smaller available fighter area */
    private void resizeSprites() {
        if(heroArt==null||enemyArt==null) return;
        int width=Math.min(heroArt.getWidth(),enemyArt.getWidth()); //shared usable width
        int height=Math.min(heroArt.getHeight(),enemyArt.getHeight()); //shared usable height
        if(width<24||height<24) return; //wait for initial layout
        double fitW=(width-14.0)/300.0; //largest base sprite width: warrior
        double fitH=(height-12.0)/288.0; //largest base sprite height: wizard
        double scale=Math.max(0.05,Math.min(1.6,Math.min(fitW,fitH))); //one scene scale
        heroArt.setSceneScale(scale);
        enemyArt.setSceneScale(scale);
    }
    /** builds responsive battle arena and centered card row */
    private void buildScreen() {
        removeAll();
        heading=new JLabel(zone+"  |  COMBAT"+(battle.isIntelligentEnemy()?"  |  AI":""),SwingConstants.CENTER); //stage caption
        heading.setFont(new Font("SansSerif",Font.BOLD,23));
        heading.setForeground(Color.WHITE);
        add(heading,BorderLayout.NORTH);
        JPanel fighters=new StageBackground(zone); //zone artwork
        fighters.setLayout(new GridLayout(1,2,8,0)); //two responsive fighter areas
        fighters.add(fighter(true));
        fighters.add(fighter(false));
        fighters.addComponentListener(new ComponentAdapter() {
            /** adjusts both sprites together when the arena changes size */
            @Override public void componentResized(ComponentEvent e) { resizeSprites(); }
        });
        add(fighters,BorderLayout.CENTER);
        JPanel footer=new JPanel(new BorderLayout(6,8)); //cards and feedback
        footer.setBackground(getBackground());
        Ability[] abilities=battle.getPlayer().getAbilities(); //class moves
        cardRow=new CardRow(); //centered, scaled card layout
        JPanel buttons=cardRow; //card container
        skills=new JButton[abilities.length];
        for(int i=0;i<abilities.length;i++) {
            int index=i; //click target
            Ability ability=abilities[i]; //selected move
            JButton button=new AbilityCard(ability,battle.getPlayer(),battle.getEnchants(),index,battle.getGoldSaved(),()->useAbility(index)); //illustrated card
            skills[i]=button;
            buttons.add(button);
        }
        if(testingCards) {
            killButton=new AbilityCard("KILL","Defeat enemy","TEST ONLY","Red15.png",0,()->testFinish(true)); //testing card
            dieButton=new AbilityCard("DIE","Defeat hero","TEST ONLY","White3.png",0,()->testFinish(false)); //testing card
            buttons.add(killButton);
            buttons.add(dieButton);
        }
        endButton=new AbilityCard("END TURN","Enemy acts","Restore AP","White14.png",0,()->endTurn()); //turn card
        buttons.add(endButton);
        footer.add(buttons,BorderLayout.CENTER);
        JPanel info=new JPanel(new BorderLayout()); //feedback row
        info.setOpaque(false);
        output=new JLabel(); //combat log
        output.setForeground(Color.WHITE);
        info.add(output,BorderLayout.CENTER);
        quit=new JButton("Main Menu"); //exit game
        quit.addActionListener(e->{ SoundManager.effect("ClickSound"); exit.run(); });
        info.add(quit,BorderLayout.EAST);
        footer.add(info,BorderLayout.SOUTH);
        add(footer,BorderLayout.SOUTH);
        SwingUtilities.invokeLater(this::resizeUi); //size controls after first layout
        revalidate();
        repaint();
    }
    /** updates stats without resetting animations
     * @param message latest action result
     */
    private void updateStats(String message) {
        GameCharacter hero=battle.getPlayer(); //player data
        Enemy enemy=battle.getEnemy(); //enemy data
        setBar(hp,hero.getHealth(),hero.getMaxHealth(),"HP");
        setBar(ap,hero.getAP(),hero.getMaxAP(),"AP");
        setBar(resource,hero.getResource(),hero.getMaxResource(),hero.getResourceName());
        setBar(enemyHp,enemy.getHealth(),enemy.getMaxHealth(),"HP");
        blockText.setText("Block: "+battle.getBlock());
        intentText.setText("Intent: "+battle.getEnemyIntent());
        enemyBlockText.setText("Block: "+enemy.getBlock());
        output.setText(message);
        Ability[] abilities=hero.getAbilities(); //current costs
        for(int i=0;i<skills.length;i++) {
            skills[i].setEnabled(!animating&&!battle.isOver());
            ((AbilityCard)skills[i]).setAffordable(battle.cannotPlay(i)==null);
        }
        endButton.setEnabled(!animating&&!battle.isOver());
        if(testingCards) {
            killButton.setEnabled(!animating&&!battle.isOver());
            dieButton.setEnabled(!animating&&!battle.isOver());
        }
    }
    /** applies skill once, then plays its result
     * @param index skill index
     */
    private void useAbility(int index) {
        if(animating||battle.isOver()) return;
        Ability ability=battle.getPlayer().getAbilities()[index]; //chosen move
        int beforeEnemyHP=battle.getEnemy().getHealth(); //detect damage
        String result=battle.playAbility(index); //phase 1 mechanics
        if(!battle.wasLastAbilityPlayed()) {
            SoundManager.effect("CantDoSomething"); //rejected ability
            updateStats(result);
            return;
        }
        animating=true;
        SoundManager.effect(abilitySound(ability)); //selected skill effect
        updateStats(result);
        String action=battle.cardValues(index).damage()>0?"attack":"defend"; //temporary animation mapping
        heroArt.playOnce(action,()->{
            if(battle.getEnemy().getHealth()<=0) {
                SoundManager.effect("EnemyDefeat");
                enemyArt.playOnce("death",()->finishAction(result));
            } else if(battle.getEnemy().getHealth()<beforeEnemyHP) {
                SoundManager.effect("gotHit");
                enemyArt.playOnce("hurt",()->finishAction(result));
            } else finishAction(result);
        });
    }
    /** selects the effect matching a backend ability
     * @param ability chosen skill
     * @return sound filename without extension
     */
    private String abilitySound(Ability ability) {
        return switch(ability.name()) {
            case "Fireball" -> "Fireball";
            case "Black Hole" -> "Blackhole";
            case "Heal" -> "Heal";
            default -> ability.damage()>0?"Melee":"Block";
        };
    }
    /** ends one turn and animates enemy response */
    private void endTurn() {
        if(animating||battle.isOver()) return;
        int beforeHP=battle.getPlayer().getHealth(); //hp before turn
        boolean attacked=battle.enemyWillAttack(); //locked intent matches actual ai action
        String result=battle.endTurn(); //backend turn logic
        animating=true;
        updateStats(result);
        if(!attacked) {
            SoundManager.effect("Block");
            finishAction(result);
            return;
        }
        SoundManager.effect("EnemyHitYou"); //enemy strike
        enemyArt.playOnce("attack",()->{
            if(!battle.getPlayer().isAlive()) {
                SoundManager.effect("PlayerDeath");
                heroArt.playOnce("death",()->finishAction(result));
            } else if(battle.getPlayer().getHealth()<beforeHP) {
                SoundManager.effect("gotHit");
                heroArt.playOnce("hurt",()->finishAction(result));
            } else finishAction(result);
        });
    }
    /** forces a testing result
     * @param killEnemy true for win, false for loss
     */
    private void testFinish(boolean killEnemy) {
        if(!testingCards||animating||battle.isOver()) return;
        String result=battle.debugFinish(killEnemy); //backend testing result
        animating=true;
        updateStats(result);
        SoundManager.effect(killEnemy?"EnemyDefeat":"PlayerDeath"); //testing outcome sound
        SpritePanel target=killEnemy?enemyArt:heroArt; //defeated fighter
        target.playOnce("death",()->finishAction(result));
    }
    /** resumes input or resolves completed fight
     * @param result latest combat message
     */
    private void finishAction(String result) {
        animating=false;
        if(battle.isOver()) finished.run();
        else updateStats(result);
    }
}


