package adventure.util;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.*;

/** writes meaningful gameplay events, invalid actions, and errors to a file */
public final class GameLogger {
    /** application event logger */
    private static final Logger LOG=Logger.getLogger("MyAdventureGame"); //shared event sink
    /** human-readable timestamp */
    private static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault()); //local time
    static {
        LOG.setUseParentHandlers(false);
        LOG.setLevel(Level.INFO);
        try {
            Files.createDirectories(Path.of("logs")); //create log directory on first use
            FileHandler file=new FileHandler("logs/game.log",true); //append across restarts
            file.setFormatter(new Formatter() {
                /** formats one event in a compact line */
                @Override public String format(LogRecord entry) {
                    String line="["+CLOCK.format(Instant.ofEpochMilli(entry.getMillis()))+"] ["+entry.getLevel()+"] "+formatMessage(entry)+System.lineSeparator();
                    if(entry.getThrown()==null) return line;
                    StringWriter details=new StringWriter(); //exception stack trace
                    entry.getThrown().printStackTrace(new PrintWriter(details));
                    return line+details;
                }
            });
            LOG.addHandler(file);
        } catch(Exception error) {
            ConsoleHandler console=new ConsoleHandler(); //fallback if log file is unwritable
            LOG.addHandler(console);
            LOG.log(Level.WARNING,"Cannot create logs/game.log",error);
        }
    }
    /** prevents construction */
    private GameLogger() {}
    /** records a successful action or a decision */
    public static void info(String message) { LOG.info(message); }
    /** records a rejected operation or recoverable issue */
    public static void warn(String message) { LOG.warning(message); }
    /** records a failure with its cause */
    public static void error(String message,Throwable cause) { LOG.log(Level.SEVERE,message,cause); }
}

