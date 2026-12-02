package adventure.gui;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.sound.sampled.*;
import adventure.util.GameLogger;

/** manages looping music and overlapping sound effects */
public final class SoundManager {
    /** local audio folders */
    private static final String MUSIC="assets/audio/music/",SFX="assets/audio/sfx/"; //wav directories
    /** maximum simultaneous copies of each effect */
    private static final int MAX_VOICES=8; //prevents unbounded audio lines
    /** reusable music tracks */
    private static final Map<String,Clip> tracks=new HashMap<>(); //music clips
    /** decoded effect audio and its overlapping voices */
    private record EffectAudio(AudioFormat format,byte[] samples) {} //cached pcm
    private static final Map<String,EffectAudio> samples=new HashMap<>(); //decoded sfx data
    private static final Map<String,List<Voice>> effects=new HashMap<>(); //sound channels
    /** effects that failed to load */
    private static final Set<String> unavailable=new HashSet<>(); //avoid repeated errors
    /** current background track */
    private static String currentTrack="exploration"; //menu and map
    private static Clip activeMusic; //currently playing music
    /** audio settings */
    private static boolean musicEnabled=true,effectsEnabled=true; //options toggles

    /** tracks an individual overlapping sound channel */
    private static class Voice {
        final Clip clip; //audio channel
        long playedAt; //prevents immediate reuse before playback starts
        Voice(Clip clip) { this.clip=clip; }
    }
    /** prevents utility instances */
    private SoundManager() {}
    /** adjusts clip volume if supported
     * @param clip opened audio clip
     * @param decibels desired gain
     */
    private static void setGain(Clip clip,float decibels) {
        if(!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain=(FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN); //volume
        gain.setValue(Math.max(gain.getMinimum(),Math.min(gain.getMaximum(),decibels)));
    }
    /** loads a full looping music track
     * @param name exploration or battle
     * @return opened clip or null
     */
    private static Clip loadMusic(String name) {
        String path=MUSIC+name+".wav"; //converted track
        if(unavailable.contains(path)) return null;
        try(AudioInputStream stream=AudioSystem.getAudioInputStream(new File(path))) {
            Clip clip=AudioSystem.getClip(); //music output
            try { clip.open(stream); }
            catch(Exception e) { clip.close(); throw e; }
            setGain(clip,-12f);
            return clip;
        } catch(Exception e) {
            unavailable.add(path);
            GameLogger.error("Music unavailable: "+path,e);
            return null;
        }
    }
    /** trims silent padding from converted 16-bit pcm effects
     * @param audio full pcm samples
     * @param format wave format
     * @return samples including a small natural tail
     */
    private static byte[] trimSilence(byte[] audio,AudioFormat format) {
        int frameBytes=format.getFrameSize(); //bytes per stereo frame
        if(frameBytes<2||format.getSampleSizeInBits()!=16||format.isBigEndian()||
           !AudioFormat.Encoding.PCM_SIGNED.equals(format.getEncoding())) return audio;
        int frameCount=audio.length/frameBytes; //total sample frames
        int last=-1; //last audible frame
        for(int frame=frameCount-1;frame>=0&&last<0;frame--) {
            int start=frame*frameBytes; //frame offset
            for(int offset=start;offset<start+frameBytes;offset+=2) {
                int sample=(short)((audio[offset+1]<<8)|(audio[offset]&255)); //signed little-endian pcm
                if(Math.abs(sample)>16) { last=frame; break; }
            }
        }
        if(last<0) return audio;
        int tail=(int)(format.getFrameRate()*0.07); //70 ms gentle ending
        int keep=Math.min(frameCount,last+1+tail); //remove long silence
        return keep<frameCount?Arrays.copyOf(audio,keep*frameBytes):audio;
    }
    /** reads and caches each effect's pcm data only once
     * @param name effect filename without extension
     * @return decoded sound or null
     */
    private static EffectAudio effectAudio(String name) {
        EffectAudio cached=samples.get(name); //already decoded
        if(cached!=null) return cached;
        String path=SFX+name+".wav"; //sfx location
        if(unavailable.contains(path)) return null;
        try(AudioInputStream stream=AudioSystem.getAudioInputStream(new File(path))) {
            AudioFormat format=stream.getFormat(); //original pcm format
            byte[] audio=trimSilence(stream.readAllBytes(),format); //remove padded silence
            EffectAudio data=new EffectAudio(format,audio);
            samples.put(name,data);
            return data;
        } catch(Exception e) {
            unavailable.add(path);
            GameLogger.error("Sound unavailable: "+path,e);
            return null;
        }
    }
    /** opens another copy of an effect to allow overlaps
     * @param name effect filename without extension
     * @return audio voice or null
     */
    private static Voice newVoice(String name) {
        EffectAudio data=effectAudio(name); //shared sample buffer
        if(data==null) return null;
        Clip clip=null; //new playback line
        try {
            clip=AudioSystem.getClip();
            clip.open(data.format(),data.samples(),0,data.samples().length);
            setGain(clip,-5f);
            return new Voice(clip);
        } catch(Exception e) {
            if(clip!=null) clip.close();
            GameLogger.error("Cannot play sound "+name,e);
            return null;
        }
    }
    /** loops selected music without restarting the same active track
     * @param name exploration or battle
     */
    public static void playMusic(String name) {
        if(!name.equals("exploration")&&!name.equals("battle")) return;
        currentTrack=name;
        if(!musicEnabled||!AssetMode.hasFullAssets()) return; //silent text mode
        Clip next=tracks.get(name); //existing music clip
        if(next==null) {
            next=loadMusic(name);
            if(next==null) { if(activeMusic!=null) activeMusic.stop(); return; }
            tracks.put(name,next);
        }
        if(activeMusic==next&&next.isRunning()) return; //keep loop uninterrupted
        if(activeMusic!=null) activeMusic.stop(); //one music track at a time
        activeMusic=next;
        activeMusic.setFramePosition(0);
        activeMusic.loop(Clip.LOOP_CONTINUOUSLY);
    }
    /** plays one overlapping effect without cutting off previous copies
     * @param name effect filename without extension
     */
    public static void effect(String name) {
        if(!effectsEnabled||!AssetMode.hasFullAssets()) return; //silent text mode
        List<Voice> pool=effects.computeIfAbsent(name,k->new ArrayList<>()); //sound channels
        long now=System.nanoTime(); //time for safe channel reuse
        Voice voice=null; //available playback channel
        for(Voice candidate:pool) {
            if(!candidate.clip.isRunning()&&(candidate.playedAt==0||now-candidate.playedAt>70_000_000L)) {
                voice=candidate;
                break;
            }
        }
        if(voice==null&&pool.size()<MAX_VOICES) {
            voice=newVoice(name); //allocate only when needed
            if(voice!=null) pool.add(voice);
        }
        if(voice==null&&!pool.isEmpty()) {
            voice=pool.get(0); //reuse oldest if pool is saturated
            for(Voice candidate:pool)
                if(candidate.playedAt<voice.playedAt) voice=candidate;
            voice.clip.stop(); //only under extreme repetition
        }
        if(voice==null) return;
        voice.clip.setFramePosition(0);
        voice.playedAt=now;
        voice.clip.start();
    }
    /** stops or resumes music when switching presentation modes */
    public static void refreshMode() {
        if(!AssetMode.hasFullAssets()) {
            if(activeMusic!=null) activeMusic.stop(); //text mode stays silent
            for(List<Voice> pool:effects.values())
                for(Voice voice:pool) { voice.clip.stop(); voice.playedAt=0; }
        } else if(musicEnabled) playMusic(currentTrack); //restore chosen track
    }
    /** enables or mutes music
     * @param enabled music setting
     */
    public static void setMusicEnabled(boolean enabled) {
        musicEnabled=enabled;
        if(!enabled&&activeMusic!=null) activeMusic.stop();
        else if(enabled) playMusic(currentTrack);
    }
    /** enables or mutes short effects
     * @param enabled effects setting
     */
    public static void setEffectsEnabled(boolean enabled) {
        effectsEnabled=enabled;
        if(!enabled) for(List<Voice> pool:effects.values())
            for(Voice voice:pool) { voice.clip.stop(); voice.playedAt=0; }
    }
    /** checks music option
     * @return true if enabled
     */
    public static boolean isMusicEnabled() { return musicEnabled; }
    /** checks effects option
     * @return true if enabled
     */
    public static boolean isEffectsEnabled() { return effectsEnabled; }
    /** releases all opened audio resources */
    public static void shutdown() {
        for(Clip clip:tracks.values()) clip.close();
        for(List<Voice> pool:effects.values()) for(Voice voice:pool) voice.clip.close();
        tracks.clear();
        effects.clear();
        samples.clear();
        unavailable.clear();
        activeMusic=null;
    }
}
