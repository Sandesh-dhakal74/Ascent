package ascent.gui;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import ascent.controller.AscentController;

/**
 * The main window of Ascent. It holds three tabs (Workout, History,
 * and Goal) that all read from the same controller. Each tab registers
 * with the controller as a listener, so whenever the state changes the
 * controller tells every tab and each one redraws itself.
 */
public class MainWindow extends JFrame
{
   /**
      Constructs the main window with its three tabs and registers
      each tab as a listener of the controller.
      @param controller the controller shared by every tab
   */
   public MainWindow(AscentController controller)
   {
      super("Ascent: Fitness Workout Planner");

      WorkoutPanel workoutPanel = new WorkoutPanel(controller);
      HistoryPanel historyPanel = new HistoryPanel(controller);
      GoalPanel goalPanel = new GoalPanel(controller);

      controller.addListener(workoutPanel);
      controller.addListener(historyPanel);
      controller.addListener(goalPanel);

      JTabbedPane tabs = new JTabbedPane();
      tabs.addTab("Workout", workoutPanel);
      tabs.addTab("History", historyPanel);
      tabs.addTab("Goal", goalPanel);
      add(tabs);

      setDefaultCloseOperation(EXIT_ON_CLOSE);
      setSize(820, 560);
      setLocationRelativeTo(null);
   }
}
