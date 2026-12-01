package ascent.controller;

/**
 * Something that wants to hear when the state of the application
 * changes. A screen implements this interface and registers with the
 * controller. The controller calls stateChanged() on every registered
 * listener after the workout log, the open workout, or the goal
 * changes. This is the Observer pattern: the controller is the
 * subject, and it only knows this interface, not which screens exist.
 */
public interface AscentListener
{
   /**
      Called by the controller after the state has changed. The
      listener reads the new state from the controller and redraws.
   */
   void stateChanged();
}
