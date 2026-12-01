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
        setIcon(readIcon(enchant.icon()));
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
     * @return enlarged pixel icon
     */
    private Icon readIcon(String filename) {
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
            return null;
        }
    }
}
