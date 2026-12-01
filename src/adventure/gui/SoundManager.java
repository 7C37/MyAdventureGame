package adventure.gui;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.sound.sampled.*;

/** manages looping music and overlapping sound effects */
public final class SoundManager {
    /** local audio folders */
    private static final String MUSIC="assets/audio/music/",SFX="assets/audio/sfx/"; //wav directories
    /** maximum simultaneous copies of each effect */
    private static final int MAX_VOICES=8; //limits opened audio channels
    /** reusable music tracks */
    private static final Map<String,Clip> tracks=new HashMap<>(); //music clips
    /** decoded effect audio */
    private record EffectAudio(AudioFormat format,byte[] samples) {} //cached pcm
    private static final Map<String,EffectAudio> samples=new HashMap<>(); //decoded sfx
    /** overlapping playback channels */
    private static final Map<String,List<Voice>> effects=new HashMap<>(); //sfx pools
    /** files that failed to load */
    private static final Set<String> unavailable=new HashSet<>(); //avoid repeated errors
    /** current music */
    private static String currentTrack="exploration"; //menu and map
    private static Clip activeMusic; //playing track
    /** audio settings */
    private static boolean musicEnabled=true,effectsEnabled=true; //options toggles

    /** represents one reusable sound channel */
    private static class Voice {
        final Clip clip; //audio output
        long playedAt; //last start time
        Voice(Clip clip) { this.clip=clip; }
    }
    /** prevents utility instances */
    private SoundManager() {}
    /** adjusts volume when supported
     * @param clip opened audio
     * @param decibels volume adjustment
     */
    private static void setGain(Clip clip,float decibels) {
        if(!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain=(FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN); //volume
        gain.setValue(Math.max(gain.getMinimum(),Math.min(gain.getMaximum(),decibels)));
    }
    /** loads a full music track
     * @param name exploration or battle
     * @return opened clip or null
     */
    private static Clip loadMusic(String name) {
        String path=MUSIC+name+".wav"; //music file
        if(unavailable.contains(path)) return null;
        try(AudioInputStream stream=AudioSystem.getAudioInputStream(new File(path))) {
            Clip clip=AudioSystem.getClip(); //music output
            try { clip.open(stream); }
            catch(Exception e) { clip.close(); throw e; }
            setGain(clip,-12f);
            return clip;
        } catch(Exception e) {
            unavailable.add(path);
            System.err.println("Music unavailable: "+path+" ("+e.getMessage()+")");
            return null;
        }
    }
    /** removes long silent endings from converted effects
     * @param audio original samples
     * @param format wave format
     * @return shortened samples
     */
    private static byte[] trimSilence(byte[] audio,AudioFormat format) {
        int frameBytes=format.getFrameSize(); //bytes per audio frame
        if(frameBytes<2||format.getSampleSizeInBits()!=16||format.isBigEndian()||
           !AudioFormat.Encoding.PCM_SIGNED.equals(format.getEncoding())) return audio;
        int frameCount=audio.length/frameBytes; //number of frames
        int last=-1; //last audible frame
        for(int frame=frameCount-1;frame>=0&&last<0;frame--) {
            int start=frame*frameBytes; //frame offset
            for(int offset=start;offset<start+frameBytes;offset+=2) {
                int sample=(short)((audio[offset+1]<<8)|(audio[offset]&255)); //16-bit sample
                if(Math.abs(sample)>16) { last=frame; break; }
            }
        }
        if(last<0) return audio;
        int tail=(int)(format.getFrameRate()*0.07); //70 ms ending
        int keep=Math.min(frameCount,last+1+tail); //trim unused silence
        return keep<frameCount?Arrays.copyOf(audio,keep*frameBytes):audio;
    }
    /** caches effect samples for repeated playback
     * @param name effect filename without extension
     * @return decoded audio or null
     */
    private static EffectAudio effectAudio(String name) {
        EffectAudio cached=samples.get(name); //previously decoded sound
        if(cached!=null) return cached;
        String path=SFX+name+".wav"; //effect file
        if(unavailable.contains(path)) return null;
        try(AudioInputStream stream=AudioSystem.getAudioInputStream(new File(path))) {
            AudioFormat format=stream.getFormat(); //wav settings
            byte[] audio=trimSilence(stream.readAllBytes(),format); //remove padded silence
            EffectAudio data=new EffectAudio(format,audio);
            samples.put(name,data);
            return data;
        } catch(Exception e) {
            unavailable.add(path);
            System.err.println("Sound unavailable: "+path+" ("+e.getMessage()+")");
            return null;
        }
    }
    /** opens an additional channel for overlapping effects
     * @param name effect filename
     * @return playback channel or null
     */
    private static Voice newVoice(String name) {
        EffectAudio data=effectAudio(name); //shared samples
        if(data==null) return null;
        Clip clip=null; //new sound channel
        try {
            clip=AudioSystem.getClip();
            clip.open(data.format(),data.samples(),0,data.samples().length);
            setGain(clip,-5f);
            return new Voice(clip);
        } catch(Exception e) {
            if(clip!=null) clip.close();
            System.err.println("Cannot play sound "+name+": "+e.getMessage());
            return null;
        }
    }
    /** loops selected music without unnecessary restarts
     * @param name exploration or battle
     */
    public static void playMusic(String name) {
        if(!name.equals("exploration")&&!name.equals("battle")) return;
        currentTrack=name;
        if(!musicEnabled) return;
        Clip next=tracks.get(name); //cached music
        if(next==null) {
            next=loadMusic(name);
            if(next==null) {
                if(activeMusic!=null) activeMusic.stop();
                return;
            }
            tracks.put(name,next);
        }
        if(activeMusic==next&&next.isRunning()) return;
        if(activeMusic!=null) activeMusic.stop();
        activeMusic=next;
        activeMusic.setFramePosition(0);
        activeMusic.loop(Clip.LOOP_CONTINUOUSLY);
    }
    /** plays an effect without interrupting previous copies
     * @param name effect filename without extension
     */
    public static void effect(String name) {
        if(!effectsEnabled) return;
        List<Voice> pool=effects.computeIfAbsent(name,k->new ArrayList<>()); //available channels
        long now=System.nanoTime(); //start time
        Voice voice=null; //selected output
        for(Voice candidate:pool) {
            if(!candidate.clip.isRunning()&&(candidate.playedAt==0||now-candidate.playedAt>70_000_000L)) {
                voice=candidate;
                break;
            }
        }
        if(voice==null&&pool.size()<MAX_VOICES) {
            voice=newVoice(name); //create extra channel if necessary
            if(voice!=null) pool.add(voice);
        }
        if(voice==null&&!pool.isEmpty()) {
            voice=pool.get(0); //oldest channel if all eight are busy
            for(Voice candidate:pool)
                if(candidate.playedAt<voice.playedAt) voice=candidate;
            voice.clip.stop();
        }
        if(voice==null) return;
        voice.clip.setFramePosition(0);
        voice.playedAt=now;
        voice.clip.start();
    }
    /** enables or mutes music
     * @param enabled music option
     */
    public static void setMusicEnabled(boolean enabled) {
        musicEnabled=enabled;
        if(!enabled&&activeMusic!=null) activeMusic.stop();
        else if(enabled) playMusic(currentTrack);
    }
    /** enables or mutes sound effects
     * @param enabled effect option
     */
    public static void setEffectsEnabled(boolean enabled) {
        effectsEnabled=enabled;
        if(!enabled) for(List<Voice> pool:effects.values())
            for(Voice voice:pool) {
                voice.clip.stop();
                voice.playedAt=0;
            }
    }
    /** checks music setting
     * @return true when enabled
     */
    public static boolean isMusicEnabled() { return musicEnabled; }
    /** checks effects setting
     * @return true when enabled
     */
    public static boolean isEffectsEnabled() { return effectsEnabled; }
    /** closes all audio resources */
    public static void shutdown() {
        for(Clip clip:tracks.values()) clip.close();
        for(List<Voice> pool:effects.values())
            for(Voice voice:pool) voice.clip.close();
        tracks.clear();
        effects.clear();
        samples.clear();
        unavailable.clear();
        activeMusic=null;
    }
}
