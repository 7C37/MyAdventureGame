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
        if(stage.contains("ruin")) art=forest();
        else if(stage.contains("tomb")) art=load("assets/images/backgrounds/TheTomb1280x.png");
        else art=load("assets/images/backgrounds/Cave.png");
        setBackground(new Color(23,27,39));
    }
    /** loads one image from the local assets folder
     * @param path image location
     * @return decoded image or null
     */
    private BufferedImage load(String path) {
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
    /** scales art to fill the available arena
     * @param g drawing surface
     */
    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if(art==null||getWidth()==0||getHeight()==0) return;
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

