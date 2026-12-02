package adventure.gui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.*;

/** paints a stage background behind combat sprites */
public class StageBackground extends JPanel {
    /** selected background */
    private final BufferedImage art; //zone scenery

    /** selects scenery for the current stage
     * @param zone stage display name
     */
    public StageBackground(String zone) {
        String stage=zone.toLowerCase(); //stage lookup
        if(!AssetMode.hasFullAssets()) art=null; //draw text-mode backdrop instead
        else if(stage.contains("forest")||stage.contains("ruin")) art=forest();
        else if(stage.contains("tomb")) art=load("assets/images/backgrounds/TheTomb1280x.png");
        else art=load("assets/images/backgrounds/Cave.png");
        putClientProperty("zone",zone); //fallback theme reference
        setBackground(new Color(23,27,39));
    }
    /** loads one image from the local assets folder
     * @param path image location
     * @return decoded image or null
     */
    private BufferedImage load(String path) {
        if(!AssetMode.hasFullAssets()) return null;
        try { return ImageIO.read(new File(path)); }
        catch(IOException e) {
            System.err.println("Background unavailable: "+path);
            return null;
        }
    }
    /** combines the four forest layers from back to front
     * @return combined forest background or null
     */
    private BufferedImage forest() {
        String folder="assets/images/backgrounds/TheForestPieces/"; //layer folder
        BufferedImage result=null; //combined background
        Graphics2D painter=null; //layer composer
        for(int i=4;i>=1;i--) {
            BufferedImage layer=load(folder+i+".png"); //next overlay
            if(layer==null) continue;
            if(result==null) {
                result=new BufferedImage(layer.getWidth(),layer.getHeight(),BufferedImage.TYPE_INT_ARGB);
                painter=result.createGraphics();
            }
            painter.drawImage(layer,0,0,result.getWidth(),result.getHeight(),null);
        }
        if(painter!=null) painter.dispose();
        return result;
    }
    /** draws a simple themed arena when optional media isn't installed
     * @param g painting surface
     */
    private void drawTextArena(Graphics g) {
        Graphics2D art=(Graphics2D)g.create(); //built-in painted background
        //zone is kept in the client property so the plain arena matches its stage
        String zone=String.valueOf(getClientProperty("zone")).toLowerCase();
        boolean forest=zone.contains("forest");
        Color top=forest?new Color(16,38,33):zone.contains("tomb")?new Color(48,32,38):new Color(24,35,55);
        Color floor=forest?new Color(37,70,53):zone.contains("tomb")?new Color(81,65,58):new Color(54,70,95);
        int horizon=(int)(getHeight()*.76); //floor starts near character feet
        art.setPaint(new GradientPaint(0,0,top,0,getHeight(),floor));
        art.fillRect(0,0,getWidth(),getHeight());
        art.setColor(new Color(230,236,245,18));
        art.fillRect(0,horizon,getWidth(),getHeight()-horizon);
        art.setColor(new Color(230,236,245,35));
        art.drawLine(0,horizon,getWidth(),horizon);
        for(int x=0;x<getWidth();x+=120) art.drawLine(x,horizon,x+45,getHeight()); //subtle floor seams
        art.dispose();
    }
    /** scales art to fill the available arena
     * @param g drawing surface
     */
    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if(getWidth()==0||getHeight()==0) return;
        if(art==null) { drawTextArena(g); return; }
        Graphics2D painter=(Graphics2D)g.create(); //local graphics settings
        painter.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double scale=Math.max(getWidth()/(double)art.getWidth(),getHeight()/(double)art.getHeight()); //cover arena
        int w=(int)Math.ceil(art.getWidth()*scale),h=(int)Math.ceil(art.getHeight()*scale); //scaled art
        painter.drawImage(art,(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);
        painter.setColor(new Color(0,0,0,55)); //contrast for status labels
        painter.fillRect(0,0,getWidth(),getHeight());
        painter.dispose();
    }
}

