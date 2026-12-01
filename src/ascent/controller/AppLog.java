package ascent.controller;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Date;
import java.util.logging.ConsoleHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.StreamHandler;

/**
 * The one place that sets up logging for Ascent. Every class that wants
 * to write to the log asks for its own logger with get(), and the main
 * method calls start() once to say where the log file goes.
 *
 * Each line in the file has the time, the level, the class that wrote
 * it, and the message. INFO lines record things that happened, WARNING
 * lines record input that was rejected, and SEVERE lines record
 * unexpected errors. FINE lines are extra detail that stays hidden
 * unless the program is started with -Dascent.log.level=FINE.
 *
 * Until start() is called the loggers have no handler, so nothing is
 * printed. That keeps automated tests quiet and keeps them from
 * writing into the real log file.
 */
public final class AppLog
{
   /** Name of the parent logger. Every Ascent class logs under it. */
   public static final String LOGGER_NAME = "ascent";
   /** Where the log file goes when the program runs normally. */
   public static final String DEFAULT_FILE = "logs/ascent.log";

   /** The parent logger. Kept in a field so it is never garbage collected. */
   private static final Logger PARENT = Logger.getLogger(LOGGER_NAME);
   /** The handler writing to the log file, or null if not started. */
   private static Handler fileHandler = null;
   /** The handler used when the file could not be opened, or null. */
   private static Handler consoleHandler = null;

   static
   {
      PARENT.setUseParentHandlers(false);
      PARENT.setLevel(parseLevel(System.getProperty("ascent.log.level")));
   }

   /** Not used. This class only has static methods. */
   private AppLog()
   {
   }

   /**
      Gets the logger for a class. Its name is the class name, so the
      log shows which class wrote each line.
      @param owner the class that will write to the log
      @return the logger for that class
   */
   public static Logger get(Class<?> owner)
   {
      return Logger.getLogger(owner.getName());
   }

   /**
      Starts writing the log to a file. New lines are added to the end
      of the file, and the folder is created if it does not exist. If
      the file cannot be opened, logging falls back to the console so
      the program keeps running. Calling this again after it has
      started does nothing.
      @param path the log file to write to
      @return true if the log is going to the file, false if it fell
      back to the console
   */
   public static boolean start(String path)
   {
      if (fileHandler != null)
      {
         return true;
      }
      if (consoleHandler != null)
      {
         return false;
      }
      try
      {
         File file = new File(path);
         File folder = file.getAbsoluteFile().getParentFile();
         folder.mkdirs();
         fileHandler = new FlushingHandler(new FileOutputStream(file, true));
         PARENT.addHandler(fileHandler);
         get(AppLog.class).info("Logging started, writing to " + path);
         return true;
      }
      catch (IOException | SecurityException e)
      {
         consoleHandler = new ConsoleHandler();
         consoleHandler.setFormatter(new OneLineFormatter());
         PARENT.addHandler(consoleHandler);
         get(AppLog.class).warning("Could not open log file " + path
               + " (" + e.getMessage() + "). Logging to the console instead");
         return false;
      }
   }

   /**
      Stops logging and closes the file. Used by tests so one test
      does not leave a log file open for the next.
   */
   public static void stop()
   {
      if (fileHandler != null)
      {
         PARENT.removeHandler(fileHandler);
         fileHandler.close();
         fileHandler = null;
      }
      if (consoleHandler != null)
      {
         PARENT.removeHandler(consoleHandler);
         consoleHandler = null;
      }
   }

   /**
      Turns the text of a level setting into a Level. Anything that
      is missing or not a real level name gives INFO.
      @param text a level name such as FINE or WARNING, may be null
      @return the matching level, or INFO
   */
   static Level parseLevel(String text)
   {
      if (text == null)
      {
         return Level.INFO;
      }
      try
      {
         return Level.parse(text.trim().toUpperCase());
      }
      catch (IllegalArgumentException e)
      {
         return Level.INFO;
      }
   }

   /**
    * Writes each line to the file as soon as it is logged, so the
    * file is complete even if the program is stopped suddenly.
    */
   private static class FlushingHandler extends StreamHandler
   {
      /**
         Constructs a handler that writes to a stream.
         @param out the stream to write to
      */
      FlushingHandler(OutputStream out)
      {
         super(out, new OneLineFormatter());
         setLevel(Level.ALL);
      }

      /**
         Writes the record and flushes right away.
         @param record the record to write
      */
      @Override
      public synchronized void publish(LogRecord record)
      {
         super.publish(record);
         flush();
      }
   }

   /**
    * Formats each record as a single line:
    * time, level, class, message. If the record carries an error,
    * its stack trace follows the line.
    */
   private static class OneLineFormatter extends Formatter
   {
      /**
         Builds the text for one record.
         @param record the record to format
         @return the formatted line, ending with a line break
      */
      @Override
      public String format(LogRecord record)
      {
         String name = record.getLoggerName();
         if (name == null)
         {
            name = "";
         }
         String shortName = name.substring(name.lastIndexOf('.') + 1);
         String line = String.format("%1$tF %1$tT %2$-7s %3$s: %4$s%n",
               new Date(record.getMillis()), record.getLevel().getName(),
               shortName, formatMessage(record));
         if (record.getThrown() != null)
         {
            StringWriter trace = new StringWriter();
            record.getThrown().printStackTrace(new PrintWriter(trace));
            line = line + trace;
         }
         return line;
      }
   }
}
