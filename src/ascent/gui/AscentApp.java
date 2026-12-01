package ascent.gui;

import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import ascent.controller.AppLog;
import ascent.controller.AscentController;

/**
 * Entry point for the Ascent fitness workout planner. Opens the main
 * window on the Swing event thread.
 */
public class AscentApp
{
   /** Not used. This class only has the main method. */
   private AscentApp()
   {
   }

   /**
      Starts the program. Turns on logging first, then opens the main
      window. Uses the operating system's look and feel when it is
      available. Any error that nothing else catches is written to the
      log as SEVERE instead of disappearing.
      @param args command line arguments, not used
   */
   public static void main(String[] args)
   {
      AppLog.start(AppLog.DEFAULT_FILE);
      Logger log = AppLog.get(AscentApp.class);
      log.info("Ascent started (Java " + System.getProperty("java.version") + ")");
      Thread.setDefaultUncaughtExceptionHandler((thread, error) ->
            log.log(Level.SEVERE, "Unexpected error in thread " + thread.getName(), error));

      SwingUtilities.invokeLater(() ->
      {
         try
         {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
         }
         catch (Exception e)
         {
            // The default look and feel works fine if this one is missing.
         }
         MainWindow window = new MainWindow(new AscentController());
         window.setVisible(true);
      });
   }
}
