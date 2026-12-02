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
    private final int zoom; //base pixel scale
    /** shared combat scale */
    private double sceneScale=1.0; //same multiplier for both fighters
    /** horizontal sprite position */
    private double horizontalAnchor=0.5; //center by default
    /** visible foot alignment */
    private boolean alignVisibleBottom; //corrects transparent padding
    /** active animation */
    private Clip current; //visible frames
    /** active frame */
    private int index; //frame index
    /** action after one-time clip */
    private Runnable completion; //animation callback
    /** text-mode replacement for missing sprites */
    private String fallbackLabel="Fighter",fallbackAction="idle"; //name and current action
    private Timer fallbackTimer; //brief action cue for text mode

    /** creates animated panel and loads idle strip
     * @param path idle png
     * @param width frame width
     * @param height frame height
     * @param zoom nearest-neighbor scale
     */
    public SpritePanel(String path,int width,int height,int zoom) {
        this.zoom=zoom;
        setPreferredSize(new Dimension(220,180));
        timer=new Timer(135,e->advance());
        register("idle",path,width,height,true);
        play("idle");
    }
    /** applies shared combat scale
     * @param scale arena multiplier
     */
    public void setSceneScale(double scale) {
        if(scale<=0||Double.isNaN(scale)||Double.isInfinite(scale)) return;
        sceneScale=scale;
        repaint();
    }
    /** adjusts sprite position and foot alignment
     * @param anchor horizontal position from 0 to 1
     * @param groundVisible align visible feet to arena floor
     */
    public void setPlacement(double anchor,boolean groundVisible) {
        horizontalAnchor=Math.max(0,Math.min(1,anchor));
        alignVisibleBottom=groundVisible;
        repaint();
    }


    /** gets horizontal sprite alignment for its matching hud */
    public double getHorizontalAnchor() { return horizontalAnchor; }

    /** sets a readable combatant name for the media-free display
     * @param name fighter name
     */
    public void setFallbackLabel(String name) {
        if(name!=null&&!name.isBlank()) fallbackLabel=name;
        repaint();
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
        if(!AssetMode.hasFullAssets()) return; //use in-memory text fighter instead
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
    /** starts animation from first frame
     * @param name registered animation
     */
    public void play(String name) {
        Clip clip=clips.get(name); //requested animation
        if(clip==null) {
            if(fallbackTimer!=null) fallbackTimer.stop();
            fallbackAction=name;
            repaint();
            return;
        }
        timer.stop();
        completion=null;
        current=clip;
        index=0;
        if(isDisplayable()&&clip.frames().length>1) timer.start();
        repaint();
    }
    /** plays one action then returns to idle
     * @param name action animation
     * @param after completion callback
     */
    public void playOnce(String name,Runnable after) {
        Clip clip=clips.get(name); //requested action
        if(clip==null) {
            if(fallbackTimer!=null) fallbackTimer.stop();
            fallbackAction=name;
            repaint();
            fallbackTimer=new Timer(260,e->{
                if(!"death".equals(name)) fallbackAction="idle";
                repaint();
                if(after!=null) after.run();
            }); //brief visible action cue without external animation
            fallbackTimer.setRepeats(false);
            fallbackTimer.start();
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
    /** advances animation clock */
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
    /** resumes animation when displayed */
    @Override
    public void addNotify() {
        super.addNotify();
        if(current!=null&&current.frames().length>1&&(current.loop()||completion!=null))
            timer.start();
    }
    /** stops unused animation timer */
    @Override
    public void removeNotify() {
        timer.stop();
        if(fallbackTimer!=null) fallbackTimer.stop();
        super.removeNotify();
    }
    /** draws a readable fighter card and current action without any sprites
     * @param g drawing context
     */
    private void paintTextFighter(Graphics g) {
        if(getWidth()<20||getHeight()<20) return;
        Graphics2D art=(Graphics2D)g.create(); //local text avatar
        boolean hero=fallbackLabel.equals("Warrior")||fallbackLabel.equals("Rogue")||fallbackLabel.equals("Wizard");
        Color accent=hero?new Color(103,184,233):new Color(215,136,169); //hero/enemy tint
        int width=Math.min(getWidth()-10,Math.max(100,(int)(172*sceneScale))); //responsive placeholder width
        int height=Math.min(getHeight()-12,Math.max(68,(int)(116*sceneScale))); //responsive placeholder height
        int x=(int)(getWidth()*horizontalAnchor-width/2.0); //match character anchor
        x=Math.max(4,Math.min(getWidth()-width-4,x));
        int y=Math.max(4,getHeight()-height-6); //same floor position as normal sprites
        art.setColor(new Color(16,23,37,225));
        art.fillRoundRect(x,y,width,height,14,14);
        art.setColor(accent);
        art.setStroke(new BasicStroke(2));
        art.drawRoundRect(x,y,width-1,height-1,14,14);
        art.setFont(new Font("SansSerif",Font.BOLD,Math.max(11,Math.min(19,width/10))));
        FontMetrics fm=art.getFontMetrics();
        String label=fallbackLabel; //readable enemy or hero name
        while(fm.stringWidth(label)>width-12&&art.getFont().getSize()>10) {
            art.setFont(art.getFont().deriveFont(art.getFont().getSize2D()-1));
            fm=art.getFontMetrics();
        }
        art.drawString(label,x+(width-fm.stringWidth(label))/2,y+height/2-2);
        art.setColor(new Color(221,230,242));
        art.setFont(new Font("SansSerif",Font.PLAIN,Math.max(10,Math.min(14,width/12))));
        String state=fallbackAction.toUpperCase(); //action or idle label
        fm=art.getFontMetrics();
        art.drawString(state,x+(width-fm.stringWidth(state))/2,y+height/2+23);
        art.dispose();
    }
    /** paints sprite at its assigned battle position
     * @param g drawing context
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if(current==null) {
            paintTextFighter(g);
            return;
        }
        BufferedImage img=current.frames()[index]; //current frame
        double scale=zoom*sceneScale; //shared sprite scaling
        int w=Math.max(1,(int)Math.round(img.getWidth()*scale)); //display width
        int h=Math.max(1,(int)Math.round(img.getHeight()*scale)); //display height
        int x=(int)Math.round(getWidth()*horizontalAnchor-w/2); //horizontal placement
        int padding=0; //transparent rows below visible sprite
        if(alignVisibleBottom) {
            for(int row=img.getHeight()-1;row>=0;row--) {
                boolean visible=false;
                for(int col=0;col<img.getWidth();col++) {
                    if((img.getRGB(col,row)>>>24)!=0) {
                        visible=true;
                        break;
                    }
                }
                if(visible) break;
                padding++;
            }
        }
        int y=Math.max(0,getHeight()-h-6+(int)Math.round(padding*scale)); //visible feet near floor
        Graphics2D art=(Graphics2D)g.create(); //render settings
        art.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        art.drawImage(img,x,y,w,h,null);
        art.dispose();
    }
}
