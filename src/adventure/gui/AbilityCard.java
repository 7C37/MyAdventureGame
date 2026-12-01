package adventure.gui;
import adventure.characters.Ability;
import adventure.characters.GameCharacter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.*;

/** clickable illustrated combat card backed by local pixel art */
public class AbilityCard extends JButton {
    /** artwork location */
    private static final String ROOT="assets/images/ui/cards/"; //card asset folder
    /** image cache shared by every card */
    private static final Map<String,BufferedImage> images=new HashMap<>(); //loaded pngs
    /** visible card text */
    private final String title,effect,resource; //name, effect, resource
    /** selected ability icon */
    private final String iconFile; //local image name
    /** displayed ap cost */
    private final int apCost; //gem number
    /** resource availability */
    private boolean affordable=true; //dims unaffordable moves

    /** creates a card for an existing backend ability
     * @param ability skill data
     * @param hero current character
     * @param action action on click
     */
    public AbilityCard(Ability ability,GameCharacter hero,Runnable action) {
        this(ability.name(),effect(ability,hero),resource(ability,hero),iconFor(ability.name()),ability.apCost(),action);
        setToolTipText("<html>"+ability.name()+"<br>"+ability.apCost()+" AP, "+ability.resourceCost()+" "+hero.getResourceName()+"<br>"+effect+"<br>"+resource+"</html>");
    }
    /** creates a utility card without changing combat abilities
     * @param title displayed name
     * @param effect description
     * @param resource secondary label
     * @param iconFile icon filename
     * @param apCost cost gem number, or zero to hide
     * @param action action on click
     */
    public AbilityCard(String title,String effect,String resource,String iconFile,int apCost,Runnable action) {
        this.title=title;
        this.effect=effect;
        this.resource=resource;
        this.iconFile=iconFile;
        this.apCost=apCost;
        setPreferredSize(new Dimension(128,172));
        setMinimumSize(new Dimension(72,110));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(title+" - "+effect+" - "+resource);
        addActionListener(e->action.run());
    }
    /** computes displayed skill effect using existing hero stats
     * @param ability skill data
     * @param hero player stats
     * @return effect summary
     */
    private static String effect(Ability ability,GameCharacter hero) {
        if(ability.damage()>0&&ability.block()>0)
            return "DMG "+hero.outgoingDamage(ability.damage()+hero.getPower())+" / BLK "+hero.blockAmount(ability.block());
        if(ability.damage()>0) return "DMG "+hero.outgoingDamage(ability.damage()+hero.getPower());
        if(ability.block()>0) return "BLOCK "+hero.blockAmount(ability.block());
        if(ability.heal()>0) return "HEAL "+(ability.heal()+hero.getPower()/2);
        return "UTILITY";
    }
    /** formats resource spent or gained by the skill
     * @param ability skill data
     * @param hero current character
     * @return resource text
     */
    private static String resource(Ability ability,GameCharacter hero) {
        String type=hero.getResourceName(); //rage, finesse, or mana
        if(ability.resourceCost()>0) return "-"+ability.resourceCost()+" "+type;
        if(ability.gain()>0) return "+"+hero.resourceGainAmount(ability.gain())+" "+type;
        return "No resource cost";
    }
    /** matches each existing move to a colored icon in the supplied art
     * @param name ability name
     * @return icon filename
     */
    private static String iconFor(String name) {
        return switch(name) {
            case "Light Attack" -> "Red13.png";
            case "Defend" -> "Green3.png";
            case "Cleave" -> "Red4.png";
            case "Sunder" -> "Red5.png";
            case "Stab" -> "Purple12.png";
            case "Dodge" -> "Green15.png";
            case "Riposte" -> "White11.png";
            case "Assassinate" -> "Purple14.png";
            case "Bonk" -> "White4.png";
            case "Heal" -> "Green1.png";
            case "Fireball" -> "Yellow11.png";
            case "Black Hole" -> "Purple11.png";
            default -> "White7.png";
        };
    }
    /** loads an image once, with a drawn fallback if missing
     * @param path png path
     * @return loaded image, or null
     */
    private static BufferedImage load(String path) {
        if(images.containsKey(path)) return images.get(path);
        BufferedImage img=null; //cached png
        try { img=ImageIO.read(new File(ROOT+path)); }
        catch(IOException e) { System.err.println("Card artwork missing: "+ROOT+path); }
        images.put(path,img);
        return img;
    }
    /** dims cards that currently lack enough ap or resources
     * @param affordable whether this ability can be used
     */
    public void setAffordable(boolean affordable) {
        this.affordable=affordable;
        repaint();
    }
    /** centers a line and shrinks it to fit a small card
     * @param g graphics context
     * @param text displayed text
     * @param y baseline
     * @param width card width
     * @param desired preferred font size
     */
    private void drawText(Graphics2D g,String text,int y,int width,int desired) {
        int size=desired; //fitted font size
        Font font=new Font("SansSerif",Font.BOLD,size);
        while(size>8&&g.getFontMetrics(font).stringWidth(text)>width-12) {
            font=font.deriveFont((float)--size);
        }
        g.setFont(font);
        FontMetrics metrics=g.getFontMetrics(); //centered caption
        g.drawString(text,(width-metrics.stringWidth(text))/2,y);
    }
    /** draws the card frame, ability art, cost gem, and live state
     * @param g graphics context
     */
    @Override protected void paintComponent(Graphics g) {
        Graphics2D art=(Graphics2D)g.create(); //local paint settings
        int width=getWidth(),height=getHeight(); //available card size
        if(width<20||height<20) { art.dispose(); return; }
        art.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int cw=Math.min(width,(int)(height*180.0/252)); //preserve frame proportions
        int x=(width-cw)/2; //center when fewer cards shown
        BufferedImage frame=load("frames/frame_fullart_common.png"); //shared card frame
        if(frame!=null) art.drawImage(frame,x,0,cw,height,null);
        else {
            art.setColor(new Color(27,30,43));
            art.fillRoundRect(x,0,cw-1,height-1,12,12);
            art.setColor(new Color(177,185,202));
            art.drawRoundRect(x,0,cw-1,height-1,12,12);
        }
        art.translate(x,0); //draw all contents in centered frame
        art.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        art.setColor(Color.WHITE);
        drawText(art,title,(int)(height*.115),cw,Math.max(10,Math.min(14,cw/10)));
        BufferedImage symbol=load("icons/"+iconFile); //class-specific picture
        if(symbol!=null) {
            int size=Math.min((int)(cw*.53),(int)(height*.31)); //pixel-art icon size
            art.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            art.drawImage(symbol,(cw-size)/2,(int)(height*.41)-size/2,size,size,null);
        }
        if(apCost>0) {
            BufferedImage gem=load("cost_gems/cost_"+apCost+".png"); //ap gem
            if(gem!=null) {
                int size=Math.max(20,Math.min(cw/4,31));
                art.drawImage(gem,4,(int)(height*.23),size,size,null);
            }
        }
        art.setColor(new Color(243,239,227));
        drawText(art,effect,(int)(height*.84),cw,Math.max(9,Math.min(12,cw/11)));
        art.setColor(new Color(185,218,246));
        drawText(art,resource,(int)(height*.92),cw,Math.max(9,Math.min(11,cw/12)));
        if(!affordable||!isEnabled()) {
            art.setColor(new Color(0,0,0,isEnabled()?75:125));
            art.fillRoundRect(0,0,cw,height,10,10); //visual warning, not a disabled click
        }
        if(getModel().isRollover()&&isEnabled()) {
            art.setColor(new Color(247,219,119,215));
            art.setStroke(new BasicStroke(2f));
            art.drawRoundRect(1,1,cw-3,height-3,10,10);
        }
        art.dispose();
    }
}


