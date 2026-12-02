package adventure.gui;
import adventure.characters.Ability;
import adventure.characters.GameCharacter;
import adventure.enchants.CardEnchantments;
import adventure.enchants.Enchantment;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.*;

/** illustrated ability card showing gear bonuses and permanent enchants */
public class AbilityCard extends JButton {
    /** artwork location and image cache */
    private static final String ROOT="assets/images/ui/cards/"; //card asset folder
    private static final Map<String,BufferedImage> images=new HashMap<>(); //shared png cache
    /** enchant rarity colors */
    private static final Color[] RARITY={new Color(205,207,214),new Color(81,167,255),new Color(195,112,255),new Color(255,190,66)}; //four enchant tiers
    /** visible card information */
    private final String title,effect,resource; //name, main effect, costs
    private final String iconFile; //ability icon
    private final int apCost; //modified ap gem
    private List<Enchantment> affixes=List.of(); //up to two enchant icons
    private boolean affordable=true; //dims restricted cards
    /** creates an unenchanted card for compatibility
     * @param ability base skill
     * @param hero current character
     * @param action click handler
     */
    public AbilityCard(Ability ability,GameCharacter hero,Runnable action) {
        this(ability,hero,new CardEnchantments(),0,0,action);
    }
    /** creates an enchanted combat or reward-selection card
     * @param ability base skill
     * @param hero equipped character
     * @param enchants permanent card enchants
     * @param index selected skill slot
     * @param gold gold saved for golden strike
     * @param action click handler
     */
    public AbilityCard(Ability ability,GameCharacter hero,CardEnchantments enchants,int index,int gold,Runnable action) {
        this(ability.name(),effect(ability,hero,enchants,index,gold),resource(ability,hero,enchants,index,gold),
            iconFor(ability.name()),enchants.values(index,ability,hero,gold).ap(),action);
        affixes=enchants.get(index);
        CardEnchantments.Values v=enchants.values(index,ability,hero,gold); //full numeric breakdown
        StringBuilder detail=new StringBuilder("<html><b>"+ability.name()+"</b><br>"+v.ap()+" AP, "+v.resource()+" "+hero.getResourceName());
        detail.append("<br>").append(effect.replace(" | ","<br>")).append("<br>").append(resource);
        for(Enchantment enchant:affixes) detail.append("<br>").append(enchant.rarity()).append(" ").append(enchant.name()).append(": ").append(enchant.description());
        detail.append("<br>").append(affixes.size()).append("/2 enchant slots</html>");
        setToolTipText(detail.toString());
    }
    /** creates utility or testing card
     * @param title displayed caption
     * @param effect card description
     * @param resource secondary label
     * @param iconFile icon filename
     * @param apCost visible ap cost
     * @param action click handler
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
    /** formats an effective value and its total improvement
     * @param base original value before equipment and enchant
     * @param actual modified value
     * @return compact stat string
     */
    private static String amount(int base,int actual) {
        int diff=actual-base; //combined equipment and enchant difference
        return base+(diff==0?"":diff>0?" (+"+diff+")":" ("+diff+")");
    }
    /** creates damage, block, and heal breakdowns
     * @param ability base skill
     * @param hero equipped character
     * @param enchants permanent enchants
     * @param index skill slot
     * @param gold gold currently saved
     * @return one or two effect lines
     */
    private static String effect(Ability ability,GameCharacter hero,CardEnchantments enchants,int index,int gold) {
        CardEnchantments.Values v=enchants.values(index,ability,hero,gold); //calculated values
        StringBuilder text=new StringBuilder(); //displayed effects
        int baseDmg=ability.damage()>0?ability.damage()+hero.getPower():0; //unequipped damage
        if(v.damage()>0) text.append("DMG ").append(amount(baseDmg,v.damage()));
        if(v.block()>0) {
            if(text.length()>0) text.append(" | ");
            text.append("BLK ").append(amount(ability.block(),v.block()));
        }
        if(v.healing()>0) {
            if(text.length()>0) text.append(" | ");
            text.append("HEAL ").append(v.healing());
        }
        if(text.length()==0) text.append("UTILITY");
        if(v.casts()>1) text.append(" x").append(v.casts());
        return text.toString();
    }
    /** shows final resource cost and/or gain
     * @param ability original skill
     * @param hero current hero
     * @param enchants applied modifiers
     * @param index card slot
     * @param gold current gold
     * @return resource summary
     */
    private static String resource(Ability ability,GameCharacter hero,CardEnchantments enchants,int index,int gold) {
        CardEnchantments.Values v=enchants.values(index,ability,hero,gold); //modified costs/gain
        String type=hero.getResourceName(); //class resource name
        String result=v.resource()>0?"-"+v.resource()+" "+type:""; //once per activation
        if(v.gain()>0) result+=(result.isEmpty()?"":" / ")+"+"+v.gain()+" "+type;
        if(v.once()) result+=(result.isEmpty()?"":" / ")+"1x/TURN";
        return result.isEmpty()?"No resource cost":result;
    }
    /** matches skill names to installed art
     * @param name skill name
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
    /** loads local artwork once
     * @param path path relative to card folder
     * @return image or null
     */
    private static BufferedImage load(String path) {
        if(!AssetMode.hasFullAssets()) return null; //uniform text mode
        if(images.containsKey(path)) return images.get(path);
        BufferedImage img=null; //loaded image
        try { img=ImageIO.read(new File(ROOT+path)); }
        catch(IOException e) { System.err.println("Card artwork missing: "+ROOT+path); }
        images.put(path,img);
        return img;
    }
    /** dims cards that lack ap, resources, or turn availability
     * @param affordable whether card is playable
     */
    public void setAffordable(boolean affordable) {
        this.affordable=affordable;
        repaint();
    }
    /** draws centered text within a card
     * @param g graphics
     * @param text caption
     * @param y baseline
     * @param width card width
     * @param desired target font size
     */
    private void drawText(Graphics2D g,String text,int y,int width,int desired) {
        int size=desired; //fitted font size
        Font font=new Font("SansSerif",Font.BOLD,size);
        while(size>7&&g.getFontMetrics(font).stringWidth(text)>width-10) font=font.deriveFont((float)--size);
        g.setFont(font);
        FontMetrics fm=g.getFontMetrics(); //centered label
        g.drawString(text,(width-fm.stringWidth(text))/2,y);
    }
    /** fits a text-mode line inside its card without crossing other rows
     * @param g card drawing context
     * @param value displayed text
     * @param baseline text baseline
     * @param width card width
     * @param desired preferred font size
     * @param color line color
     */
    private void plainLine(Graphics2D g,String value,int baseline,int width,int desired,Color color) {
        int size=Math.max(8,desired); //legible minimum
        Font font=new Font("SansSerif",Font.BOLD,size); //responsive type
        while(size>8&&g.getFontMetrics(font).stringWidth(value)>width-12)
            font=font.deriveFont((float)--size);
        FontMetrics metrics=g.getFontMetrics(font); //text width
        String shown=value; //displayed text
        while(shown.length()>1&&metrics.stringWidth(shown)>width-12)
            shown=shown.substring(0,shown.length()-1); //clip rare oversized labels
        if(!shown.equals(value)) shown=shown.length()>2?shown.substring(0,shown.length()-1)+"…":"…";
        g.setFont(font);
        g.setColor(color);
        g.drawString(shown,Math.max(5,(width-metrics.stringWidth(shown))/2),baseline);
    }
    /** draws a separate, clean layout when external card artwork is missing
     * @param g drawing context
     * @param width button width
     * @param height button height
     */
    private void paintPlainCard(Graphics2D g,int width,int height) {
        int cw=Math.min(width,(int)(height*180.0/252)); //same card aspect ratio
        int x=(width-cw)/2; //center the frame
        g.translate(x,0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(27,30,43));
        g.fillRoundRect(0,0,cw-1,height-1,11,11); //solid background prevents bleed-through
        g.setColor(new Color(177,185,202));
        g.drawRoundRect(0,0,cw-1,height-1,11,11); //frame outline
        plainLine(g,title,Math.max(17,(int)(height*.12)),cw,Math.max(11,Math.min(14,cw/9)),Color.WHITE);
        if(apCost>0||!affixes.isEmpty()) {
            int badgeWidth=Math.min(cw-12,Math.max(38,cw/3)); //compact cost label
            int badgeY=(int)(height*.20); //below title, above enchants
            g.setColor(apCost==0?new Color(48,115,84):new Color(67,120,203));
            g.fillRoundRect(6,badgeY,badgeWidth,19,5,5);
            plainLine(g,apCost+" AP",badgeY+13,badgeWidth+12,11,Color.WHITE);
        }
        if(!affixes.isEmpty()) {
            int badgeHeight=Math.max(15,Math.min(24,(int)(height*.112))); //one row per enchant
            int gap=Math.max(3,Math.min(6,height/45)); //separate enchants
            int top=(int)(height*.38); //free space between AP and effects
            for(int i=0;i<affixes.size();i++) {
                Enchantment enchant=affixes.get(i); //permanent card modifier
                int y=top+i*(badgeHeight+gap); //stack two enchants
                g.setColor(new Color(39,45,62));
                g.fillRoundRect(7,y,cw-14,badgeHeight,6,6);
                g.setColor(RARITY[enchant.rarity().ordinal()]);
                g.drawRoundRect(7,y,cw-15,badgeHeight-1,6,6); //rarity outline
                plainLine(g,enchant.shortName(),y+badgeHeight/2+4,cw,10,RARITY[enchant.rarity().ordinal()]);
            }
        }
        String[] effects=effect.split(" \\| "); //separate damage, block, or healing
        String[] resources=resource.split(" / "); //resource costs and turn limits
        int count=effects.length+resources.length; //dedicated bottom rows
        int rowGap=Math.max(11,Math.min(15,height/13)); //prevents overlapping baselines
        int start=height-9-(count-1)*rowGap; //anchor all rows at bottom
        for(int i=0;i<effects.length;i++)
            plainLine(g,effects[i],start+i*rowGap,cw,Math.max(9,Math.min(12,cw/10)),new Color(243,239,227));
        for(int i=0;i<resources.length;i++)
            plainLine(g,resources[i],start+(effects.length+i)*rowGap,cw,Math.max(9,Math.min(11,cw/11)),new Color(185,218,246));
        if(!affordable||!isEnabled()) {
            g.setColor(new Color(0,0,0,isEnabled()?75:125));
            g.fillRoundRect(0,0,cw,height,11,11);
        }
        if(getModel().isRollover()&&isEnabled()) {
            g.setColor(new Color(247,219,119,215));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(1,1,cw-3,height-3,10,10);
        }
    }
    /** paints frame, ability art, enchant icons, and calculated stat values
     * @param g graphics context
     */
    @Override protected void paintComponent(Graphics g) {
        Graphics2D art=(Graphics2D)g.create(); //local graphics
        int width=getWidth(),height=getHeight(); //available card size
        if(width<20||height<20) { art.dispose(); return; }
        if(!AssetMode.hasFullAssets()) {
            paintPlainCard(art,width,height); //dedicated text-mode layout
            art.dispose();
            return;
        }
        art.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int cw=Math.min(width,(int)(height*180.0/252)); //frame ratio
        int x=(width-cw)/2; //center within button
        BufferedImage frame=load("frames/frame_fullart_common.png"); //card border
        if(frame!=null) art.drawImage(frame,x,0,cw,height,null);
        else {
            art.setColor(new Color(27,30,43));
            art.fillRoundRect(x,0,cw-1,height-1,12,12);
            art.setColor(new Color(177,185,202));
            art.drawRoundRect(x,0,cw-1,height-1,12,12);
        }
        art.translate(x,0);
        art.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        art.setColor(Color.WHITE);
        drawText(art,title,(int)(height*.115),cw,Math.max(10,Math.min(14,cw/10)));
        BufferedImage symbol=load("icons/"+iconFile); //skill illustration
        if(symbol!=null) {
            int size=Math.min((int)(cw*.53),(int)(height*.31));
            art.drawImage(symbol,(cw-size)/2,(int)(height*.41)-size/2,size,size,null);
        }
        if(apCost>0) {
            BufferedImage gem=load("cost_gems/cost_"+apCost+".png"); //ap gem
            if(gem!=null) art.drawImage(gem,4,(int)(height*.23),Math.max(20,Math.min(cw/4,31)),Math.max(20,Math.min(cw/4,31)),null);
            else {
                art.setColor(new Color(67,120,203));
                art.fillRoundRect(4,(int)(height*.23),Math.max(28,cw/3),20,5,5); //drawn ap gem
                art.setColor(Color.WHITE);
                art.setFont(new Font("SansSerif",Font.BOLD,11));
                art.drawString(apCost+" AP",7,(int)(height*.23)+14);
            }
        } else if(!affixes.isEmpty()) {
            art.setColor(new Color(93,211,148));
            drawText(art,"0 AP",(int)(height*.26),cw,11);
        }
        if(!affixes.isEmpty()) {
            int size=Math.max(15,Math.min(23,cw/5)); //two small enchant icons
            int start=(cw-(affixes.size()*size+(affixes.size()-1)*5))/2;
            for(int i=0;i<affixes.size();i++) {
                BufferedImage enchantIcon=load("icons/"+affixes.get(i).icon()); //affix picture
                int px=start+i*(size+5),py=(int)(height*.61); //enchant badge position
                if(enchantIcon!=null) art.drawImage(enchantIcon,px,py,size,size,null);
                else {
                    art.setColor(new Color(47,52,70));
                    art.fillRoundRect(px,py,size,size,3,3);
                    art.setColor(Color.WHITE);
                    art.setFont(new Font("SansSerif",Font.BOLD,Math.max(10,size-7)));
                    art.drawString(affixes.get(i).name().substring(0,1),px+size/3,py+size-5);
                }
                art.setColor(RARITY[affixes.get(i).rarity().ordinal()]);
                art.drawRoundRect(px-1,py-1,size+1,size+1,3,3); //rarity-colored border
            }
        }
        String[] lines=effect.split(" \\| ",2); //separate damage and block when needed
        art.setColor(new Color(243,239,227));
        if(lines.length==2) {
            drawText(art,lines[0],(int)(height*.78),cw,Math.max(9,Math.min(12,cw/11)));
            drawText(art,lines[1],(int)(height*.85),cw,Math.max(9,Math.min(12,cw/11)));
        } else drawText(art,effect,(int)(height*.84),cw,Math.max(9,Math.min(12,cw/11)));
        art.setColor(new Color(185,218,246));
        drawText(art,resource,(int)(height*.93),cw,Math.max(9,Math.min(11,cw/12)));
        if(!affordable||!isEnabled()) {
            art.setColor(new Color(0,0,0,isEnabled()?75:125));
            art.fillRoundRect(0,0,cw,height,10,10);
        }
        if(getModel().isRollover()&&isEnabled()) {
            art.setColor(new Color(247,219,119,215));
            art.setStroke(new BasicStroke(2f));
            art.drawRoundRect(1,1,cw-3,height-3,10,10);
        }
        art.dispose();
    }
}