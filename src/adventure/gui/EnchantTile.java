package adventure.gui;
import adventure.enchants.Enchantment;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.LineBorder;

/** illustrated rarity-colored enchant reward option */
public class EnchantTile extends JButton {
    /** rarity palette */
    private static final Color[] COLORS={new Color(205,207,214),new Color(81,167,255),new Color(195,112,255),new Color(255,190,66)}; //common to legendary
    /** shows enchant selection
     * @param enchant offered effect
     * @param action selection handler
     */
    public EnchantTile(Enchantment enchant,Runnable action) {
        Color color=COLORS[enchant.rarity().ordinal()]; //rarity theme
        String hex=String.format("#%02x%02x%02x",color.getRed(),color.getGreen(),color.getBlue()); //html color
        setText("<html><div style='width:400px'><b style='color:"+hex+"'>"+enchant.rarity()+" "+enchant.name()+"</b><br>"+enchant.description()+"<br>Choose enchant</div></html>");
        setIcon(readIcon(enchant.icon(),enchant.name(),color));
        setIconTextGap(15);
        setHorizontalAlignment(SwingConstants.LEFT);
        setHorizontalTextPosition(SwingConstants.RIGHT);
        setFont(new Font("SansSerif",Font.PLAIN,14));
        setForeground(Color.WHITE);
        setBackground(new Color(27,32,45));
        setOpaque(true);
        setFocusPainted(false);
        setBorder(new LineBorder(color,2,true));
        setAlignmentX(Component.CENTER_ALIGNMENT);
        setPreferredSize(new Dimension(560,90));
        setMaximumSize(new Dimension(560,90));
        setToolTipText(enchant.description());
        addActionListener(e->action.run());
    }
    /** loads existing ability art as an enchant icon
     * @param filename icon name
     * @param name enchant name
     * @param color rarity tint
     * @return enlarged pixel icon
     */
    private Icon readIcon(String filename,String name,Color color) {
        if(!AssetMode.hasFullAssets()) return placeholderIcon(name,color); //text-mode icon
        try {
            BufferedImage img=ImageIO.read(new File("assets/images/ui/cards/icons/"+filename)); //existing ability icon
            if(img==null) return null;
            BufferedImage enlarged=new BufferedImage(48,48,BufferedImage.TYPE_INT_ARGB); //item tile art
            Graphics2D g=enlarged.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(img,0,0,48,48,null);
            g.dispose();
            return new ImageIcon(enlarged);
        } catch(Exception e) {
            System.err.println("Enchantment icon unavailable: "+filename);
            return placeholderIcon(name,color);
        }
    }
    /** creates a readable enchant badge with no art files
     * @param name enchant title
     * @param color rarity tint
     * @return in-memory icon
     */
    private Icon placeholderIcon(String name,Color color) {
        BufferedImage img=new BufferedImage(48,48,BufferedImage.TYPE_INT_ARGB); //drawn icon
        Graphics2D g=img.createGraphics();
        g.setColor(new Color(21,29,43));
        g.fillRoundRect(1,1,46,46,9,9);
        g.setColor(color);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(1,1,45,45,9,9);
        String letter=name.substring(0,1).toUpperCase(); //enchant initial
        g.setFont(new Font("SansSerif",Font.BOLD,23));
        FontMetrics fm=g.getFontMetrics();
        g.drawString(letter,(48-fm.stringWidth(letter))/2,32);
        g.dispose();
        return new ImageIcon(img);
    }
}
