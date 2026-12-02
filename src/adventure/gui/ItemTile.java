package adventure.gui;
import adventure.items.Equipment;
import adventure.items.Equipment.Modifier;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.LineBorder;

/** clickable shop/inventory tile with icon, rarity, and all bonuses */
public class ItemTile extends JButton {
    /** display colors for item quality */
    private static final Color[] COLORS={new Color(205,207,214),new Color(81,167,255),new Color(195,112,255),new Color(255,190,66)}; //rarity colors
    /** assigned equipment */
    private final Equipment item; //visible gear
    /** creates an item tile
     * @param item displayed equipment
     * @param actionLabel purchase/equip/unequip text
     * @param action click callback
     */
    public ItemTile(Equipment item,String actionLabel,Runnable action) {
        this.item=item;
        Color tone=COLORS[item.getRarity().ordinal()]; //quality color
        StringBuilder mods=new StringBuilder(); //effect text
        for(Modifier mod:item.getModifiers()) {
            if(mods.length()>0) mods.append(" &nbsp; | &nbsp; ");
            mods.append(mod);
        }
        String color=String.format("#%02x%02x%02x",tone.getRed(),tone.getGreen(),tone.getBlue()); //html quality color
        setText("<html><div style='width:410px'><b style='color:"+color+"'>"+item.getRarity()+" "+item.getName()+"</b>  ["+item.getSlot()+"]<br><span style='color:#e3e6ef'>"+mods+"</span><br><b>"+actionLabel+"</b></div></html>");
        setHorizontalAlignment(SwingConstants.LEFT);
        setHorizontalTextPosition(SwingConstants.RIGHT);
        setIconTextGap(14);
        setIcon(readIcon(item.getIcon()));
        setFont(new Font("SansSerif",Font.PLAIN,13));
        setForeground(Color.WHITE);
        setBackground(new Color(27,32,45));
        setFocusPainted(false);
        setOpaque(true);
        setBorder(new LineBorder(tone,2,true));
        setAlignmentX(Component.CENTER_ALIGNMENT);
        setPreferredSize(new Dimension(560,90));
        setMaximumSize(new Dimension(560,90));
        setToolTipText(item.toString());
        addActionListener(e->action.run());
    }
    /** loads the assigned 16x16 item icon with crisp pixel scaling
     * @param filename item sprite name
     * @return enlarged picture or null
     */
    private Icon readIcon(String filename) {
        if(!AssetMode.hasFullAssets()) return placeholderIcon(); //drawn symbol in text mode
        try {
            BufferedImage image=ImageIO.read(new File("assets/images/items/"+filename)); //original numbered sprite
            if(image==null) return null;
            BufferedImage scaled=new BufferedImage(48,48,BufferedImage.TYPE_INT_ARGB); //enlarged item art
            Graphics2D g=scaled.createGraphics(); //nearest-neighbor scaling
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(image,0,0,48,48,null);
            g.dispose();
            return new ImageIcon(scaled);
        } catch(Exception e) {
            System.err.println("Missing equipment icon: "+filename);
            return placeholderIcon();
        }
    }
    /** draws a category letter instead of requiring third-party item art
     * @return generated tile icon
     */
    private Icon placeholderIcon() {
        BufferedImage image=new BufferedImage(48,48,BufferedImage.TYPE_INT_ARGB); //in-memory graphic
        Graphics2D g=image.createGraphics();
        Color tone=COLORS[item.getRarity().ordinal()]; //rarity border
        g.setColor(new Color(21,29,43));
        g.fillRoundRect(1,1,46,46,9,9);
        g.setColor(tone);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(1,1,45,45,9,9);
        String letter=item.getSlot().name().substring(0,1); //H, A, L, R
        g.setFont(new Font("SansSerif",Font.BOLD,23));
        FontMetrics fm=g.getFontMetrics();
        g.drawString(letter,(48-fm.stringWidth(letter))/2,32);
        g.dispose();
        return new ImageIcon(image);
    }
    /** gets shown gear
     * @return item reference
     */
    public Equipment getItem() { return item; }
}
