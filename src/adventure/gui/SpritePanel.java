package adventure.gui;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.*;

/** displays looping and one-time sprite animations */
public class SpritePanel extends JComponent {
    /** stores frames and playback behavior */
    private record Clip(BufferedImage[] frames,boolean loop) {}
    /** registered animation strips */
    private final Map<String,Clip> clips=new HashMap<>(); //animation lookup
    /** frame timer */
    private final Timer timer; //swing animation clock
    /** display scale */
    private final int zoom; //pixel size multiplier
    /** active animation */
    private Clip current; //visible frames
    /** active frame */
    private int index; //frame index
    /** action after one-time clip */
    private Runnable completion; //animation callback

    /** creates animated panel and loads idle strip
     * @param path idle png
     * @param width frame width
     * @param height frame height
     * @param zoom nearest-neighbor scale
     */
    public SpritePanel(String path,int width,int height,int zoom) {
        this.zoom=zoom;
        setPreferredSize(new Dimension(320,230));
        setMaximumSize(new Dimension(320,230));
        timer=new Timer(135,e->advance());
        register("idle",path,width,height,true);
        play("idle");
    }
    /** registers all frames in a sprite strip
     * @param name animation key
     * @param path sprite png
     * @param width frame width
     * @param height frame height
     * @param loop whether animation repeats
     */
    public void register(String name,String path,int width,int height,boolean loop) {
        register(name,path,width,height,loop,Integer.MAX_VALUE);
    }
    /** registers limited frames from a sprite strip
     * @param name animation key
     * @param path sprite png
     * @param width frame width
     * @param height frame height
     * @param loop whether animation repeats
     * @param maxFrames maximum number of frames
     */
    public void register(String name,String path,int width,int height,boolean loop,int maxFrames) {
        try {
            BufferedImage sheet=ImageIO.read(new File(path)); //full sprite strip
            if(sheet==null||width<=0||height<=0||maxFrames<1)
                throw new IOException("Invalid image or frame size");
            boolean across=sheet.getHeight()==height&&sheet.getWidth()%width==0; //horizontal strip
            boolean down=sheet.getWidth()==width&&sheet.getHeight()%height==0; //vertical strip
            if(!across&&!down)
                throw new IOException("Frame dimensions do not match "+sheet.getWidth()+"x"+sheet.getHeight());
            int count=Math.min(maxFrames,across?sheet.getWidth()/width:sheet.getHeight()/height); //frame count
            BufferedImage[] frames=new BufferedImage[count]; //individual frames
            for(int i=0;i<count;i++)
                frames[i]=sheet.getSubimage(across?i*width:0,across?0:i*height,width,height);
            clips.put(name,new Clip(frames,loop));
        } catch(IOException e) {
            System.err.println("Animation unavailable: "+path+" ("+e.getMessage()+")");
        }
    }
    /** starts animation from its first frame
     * @param name registered animation
     */
    public void play(String name) {
        Clip clip=clips.get(name); //requested animation
        if(clip==null) return;
        timer.stop();
        completion=null;
        current=clip;
        index=0;
        if(isDisplayable()&&clip.frames().length>1) timer.start();
        repaint();
    }
    /** plays one-time action then returns to idle
     * @param name action animation
     * @param after callback after last frame
     */
    public void playOnce(String name,Runnable after) {
        Clip clip=clips.get(name); //requested action
        if(clip==null) {
            if(after!=null) after.run();
            return;
        }
        play(name);
        completion=()->{
            if(!"death".equals(name)) play("idle");
            if(after!=null) after.run();
        };
        if(clip.frames().length==1) {
            Runnable next=completion;
            completion=null;
            next.run();
        }
    }
    /** moves to next animation frame */
    private void advance() {
        if(current==null) return;
        if(index+1<current.frames().length) index++;
        else if(current.loop()) index=0;
        else {
            timer.stop();
            Runnable next=completion; //save callback
            completion=null;
            if(next!=null) next.run();
        }
        repaint();
    }
    /** resumes animation when shown */
    @Override
    public void addNotify() {
        super.addNotify();
        if(current!=null&&current.frames().length>1&&(current.loop()||completion!=null))
            timer.start();
    }
    /** stops unused timer when removed */
    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }
    /** draws centered pixel art without blurring
     * @param g drawing context
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if(current==null) {
            g.setColor(Color.LIGHT_GRAY);
            g.drawString("Missing sprite",10,getHeight()/2);
            return;
        }
        BufferedImage img=current.frames()[index]; //current frame
        int w=img.getWidth()*zoom,h=img.getHeight()*zoom; //render size
        Graphics2D art=(Graphics2D)g.create(); //render settings
        art.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        art.drawImage(img,(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);
        art.dispose();
    }
}



