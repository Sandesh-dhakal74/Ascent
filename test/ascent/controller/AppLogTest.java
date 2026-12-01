package ascent.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ascent.gui.MessageLabel;

/**
 * Tests for logging: that the log file is written in the expected
 * format, that a missing or unwritable file does not stop the program,
 * and that the controller and the message label write the lines they
 * should. Each test gets its own temporary folder, so the real
 * logs/ascent.log is never touched.
 */
public class AppLogTest
{
   private List<LogRecord> records;
   private Handler capture;
   private Path tempFolder;

   /**
      Starts catching every log record in a list and makes a temporary
      folder for log files.
   */
   @BeforeEach
   public void setUp() throws IOException
   {
      records = new ArrayList<LogRecord>();
      capture = new Handler()
      {
         @Override
         public void publish(LogRecord record)
         {
            records.add(record);
         }

         @Override
         public void flush()
         {
         }

         @Override
         public void close()
         {
         }
      };
      Logger.getLogger(AppLog.LOGGER_NAME).addHandler(capture);
      tempFolder = Files.createTempDirectory("ascent-log-test");
   }

   /**
      Stops logging, stops catching records, and deletes the temporary
      folder.
   */
   @AfterEach
   public void tearDown() throws IOException
   {
      AppLog.stop();
      Logger.getLogger(AppLog.LOGGER_NAME).removeHandler(capture);
      try (Stream<Path> paths = Files.walk(tempFolder))
      {
         paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
      }
   }

   /**
      Gets the text of every caught record at one level.
   */
   private List<String> messagesAt(Level level)
   {
      List<String> messages = new ArrayList<String>();
      for (LogRecord record : records)
      {
         if (record.getLevel().equals(level))
         {
            messages.add(record.getMessage());
         }
      }
      return messages;
   }

   // The log file

   @Test
   @DisplayName("Level setting: a real name is used, anything else becomes INFO")
   public void levelSetting()
   {
      assertEquals(Level.FINE, AppLog.parseLevel("FINE"));
      assertEquals(Level.WARNING, AppLog.parseLevel("warning"));
      assertEquals(Level.INFO, AppLog.parseLevel(null));
      assertEquals(Level.INFO, AppLog.parseLevel("loud"));
   }

   @Test
   @DisplayName("File: each line has the time, the level, the class and the message")
   public void linesAreFormatted() throws IOException
   {
      Path file = tempFolder.resolve("test.log");
      assertTrue(AppLog.start(file.toString()));
      AppLog.get(AppLogTest.class).info("hello log");

      List<String> lines = Files.readAllLines(file);
      assertEquals(2, lines.size());
      assertTrue(lines.get(0).endsWith("AppLog: Logging started, writing to " + file));
      assertTrue(lines.get(1).matches(
            "\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2} INFO    AppLogTest: hello log"), lines.get(1));
   }

   @Test
   @DisplayName("File: a folder that does not exist yet is created")
   public void missingFolderIsCreated()
   {
      Path file = tempFolder.resolve("deeper").resolve("more").resolve("test.log");
      assertTrue(AppLog.start(file.toString()));
      assertTrue(Files.exists(file));
   }

   @Test
   @DisplayName("File: new lines are added after what is already there")
   public void linesAreAppended() throws IOException
   {
      Path file = tempFolder.resolve("test.log");
      Files.write(file, "line from an earlier run\n".getBytes());
      AppLog.start(file.toString());
      AppLog.get(AppLogTest.class).info("new line");

      List<String> lines = Files.readAllLines(file);
      assertEquals("line from an earlier run", lines.get(0));
      assertTrue(lines.get(lines.size() - 1).endsWith("new line"));
   }

   @Test
   @DisplayName("File: starting twice does not write every line twice")
   public void startingTwiceDoesNotDuplicate() throws IOException
   {
      Path file = tempFolder.resolve("test.log");
      AppLog.start(file.toString());
      AppLog.start(file.toString());
      AppLog.get(AppLogTest.class).info("only once");

      int count = 0;
      for (String line : Files.readAllLines(file))
      {
         if (line.endsWith("only once"))
         {
            count++;
         }
      }
      assertEquals(1, count);
   }

   @Test
   @DisplayName("File: a file that cannot be opened falls back to the console, no crash")
   public void unwritableFileFallsBack() throws IOException
   {
      Path blocker = tempFolder.resolve("blocker.txt");
      Files.write(blocker, "this is a file, not a folder".getBytes());

      boolean usingFile = AppLog.start(blocker.resolve("test.log").toString());
      assertFalse(usingFile);

      AppLog.get(AppLogTest.class).info("still works");
      List<String> warnings = messagesAt(Level.WARNING);
      assertEquals(1, warnings.size());
      assertTrue(warnings.get(0).startsWith("Could not open log file"));
   }

   @Test
   @DisplayName("File: an error is written with its stack trace")
   public void errorsIncludeStackTrace() throws IOException
   {
      Path file = tempFolder.resolve("test.log");
      AppLog.start(file.toString());
      AppLog.get(AppLogTest.class).log(Level.SEVERE, "Something broke",
            new IllegalStateException("bad state"));

      String text = new String(Files.readAllBytes(file));
      assertTrue(text.contains("SEVERE  AppLogTest: Something broke"));
      assertTrue(text.contains("java.lang.IllegalStateException: bad state"));
      assertTrue(text.contains("\tat "));
   }

   // What the program writes

   @Test
   @DisplayName("Events: starting, adding and finishing a workout are logged at INFO")
   public void successfulActionsAreLogged()
   {
      AscentController controller = new AscentController();
      controller.startWorkout("Push Day", "2026-10-30");
      controller.addStrength("Bench Press", "", 3, 10, 135);
      controller.finishWorkout();

      List<String> info = messagesAt(Level.INFO);
      assertEquals(3, info.size());
      assertEquals("Started workout 'Push Day' (2026-10-30)", info.get(0));
      assertEquals("Added exercise to 'Push Day': Bench Press: 3 x 10 @ 135.0 lbs "
            + "(volume 4050 lbs, ~203 cal)", info.get(1));
      assertEquals("Finished workout 'Push Day': 1 exercise(s), ~203 cal", info.get(2));
   }

   @Test
   @DisplayName("Events: discarding a workout and setting a goal are logged at INFO")
   public void discardAndGoalAreLogged()
   {
      AscentController controller = new AscentController();
      controller.startWorkout("Pull Day", "2026-10-31");
      controller.discardWorkout();
      controller.setGoal("Weekly calories", 1000);

      List<String> info = messagesAt(Level.INFO);
      assertEquals("Discarded workout 'Pull Day' with 0 exercise(s)", info.get(1));
      assertEquals("Goal set: 'Weekly calories', target ~1000 cal", info.get(2));
   }

   @Test
   @DisplayName("Events: an action that is rejected is not logged as if it happened")
   public void rejectedActionIsNotLoggedAsDone()
   {
      AscentController controller = new AscentController();
      try
      {
         controller.finishWorkout();
      }
      catch (IllegalStateException e)
      {
         // expected, this test only cares what was logged
      }
      assertEquals(0, records.size());
   }

   @Test
   @DisplayName("Errors: rejected input shown to the user is logged at WARNING")
   public void rejectedInputIsLoggedAsWarning()
   {
      MessageLabel label = new MessageLabel();
      label.showError("Sets must be a whole number");

      List<String> warnings = messagesAt(Level.WARNING);
      assertEquals(1, warnings.size());
      assertEquals("Rejected: Sets must be a whole number", warnings.get(0));
      assertEquals("Sets must be a whole number", label.getText());
   }
}
