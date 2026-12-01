package ascent.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import ascent.model.CardioExercise;
import ascent.model.Exercise;
import ascent.model.FlexibilityExercise;
import ascent.model.Goal;
import ascent.model.StrengthExercise;
import ascent.model.Workout;
import ascent.model.WorkoutLog;

/**
 * Holds the state of the running application (the workout log, the
 * workout being built, and the calorie goal) and carries out each
 * action the user can take. In Phase 1 this state lived inside
 * ConsoleUI. Moving it here means the Swing screens only collect
 * input and display results, and all the rules stay in the model
 * classes.
 *
 * Every method either does its job or throws an exception with a
 * message that is safe to show to the user.
 *
 * This class is the subject in the Observer pattern. Screens register
 * as AscentListener objects, and the controller tells every one of
 * them whenever the state changes. The controller never needs to know
 * which screens exist.
 */
public class AscentController
{
   /** Where this class writes its log lines. */
   private static final Logger LOG = AppLog.get(AscentController.class);

   /** All the workouts finished so far. */
   private WorkoutLog log;
   /** The workout being built right now, or null if none is open. */
   private Workout currentWorkout;
   /** The calorie goal the user set, or null if there isn't one yet. */
   private Goal currentGoal;
   /** The screens that want to hear when the state changes. */
   private List<AscentListener> listeners;

   /**
      Constructs a controller with an empty log, no open workout,
      no goal, and no listeners.
   */
   public AscentController()
   {
      log = new WorkoutLog();
      currentWorkout = null;
      currentGoal = null;
      listeners = new ArrayList<AscentListener>();
   }

   /**
      Registers a listener to be told whenever the state changes.
      @param listener the listener to add
   */
   public void addListener(AscentListener listener)
   {
      listeners.add(listener);
   }

   /**
      Stops telling a listener about changes.
      @param listener the listener to remove
   */
   public void removeListener(AscentListener listener)
   {
      listeners.remove(listener);
   }

   /**
      Gets the log of finished workouts.
      @return the workout log
   */
   public WorkoutLog getLog()
   {
      return log;
   }

   /**
      Gets the workout being built.
      @return the open workout, or null if none is open
   */
   public Workout getCurrentWorkout()
   {
      return currentWorkout;
   }

   /**
      Gets the calorie goal.
      @return the goal, or null if none has been set
   */
   public Goal getGoal()
   {
      return currentGoal;
   }

   /**
      Starts a new workout.
      @param name the workout name, must not be blank
      @param date the date in YYYY-MM-DD form, must be a real date
      @throws IllegalStateException if a workout is already open
      @throws IllegalArgumentException if the name or date is invalid
   */
   public void startWorkout(String name, String date)
   {
      if (currentWorkout != null)
      {
         throw new IllegalStateException("A workout is already in progress ("
               + currentWorkout.getWorkoutName() + "). Finish or discard it first");
      }
      currentWorkout = new Workout(name, date);
      LOG.info("Started workout '" + name + "' (" + date + ")");
      notifyListeners();
   }

   /**
      Adds a strength exercise to the open workout, dated the same
      as the workout.
      @param name the lift name
      @param notes optional notes
      @param sets number of sets, must be positive
      @param reps reps per set, must be positive
      @param weightLbs weight per rep in pounds, must not be negative
      @return the exercise that was added
      @throws IllegalStateException if no workout is open
      @throws IllegalArgumentException if any value is invalid
   */
   public Exercise addStrength(String name, String notes, int sets, int reps, double weightLbs)
   {
      Workout workout = requireOpenWorkout();
      Exercise exercise = new StrengthExercise(name, workout.getDate(), notes, sets, reps, weightLbs);
      workout.addExercise(exercise);
      LOG.info("Added exercise to '" + workout.getWorkoutName() + "': " + exercise.getSummary());
      notifyListeners();
      return exercise;
   }

   /**
      Adds a cardio exercise to the open workout, dated the same as
      the workout.
      @param name the activity name
      @param notes optional notes
      @param distanceMiles distance in miles, must be positive
      @param durationMinutes time in minutes, must be positive
      @return the exercise that was added
      @throws IllegalStateException if no workout is open
      @throws IllegalArgumentException if any value is invalid
   */
   public Exercise addCardio(String name, String notes, double distanceMiles, double durationMinutes)
   {
      Workout workout = requireOpenWorkout();
      Exercise exercise = new CardioExercise(name, workout.getDate(), notes, distanceMiles, durationMinutes);
      workout.addExercise(exercise);
      LOG.info("Added exercise to '" + workout.getWorkoutName() + "': " + exercise.getSummary());
      notifyListeners();
      return exercise;
   }

   /**
      Adds a flexibility exercise to the open workout, dated the same
      as the workout.
      @param name the activity name
      @param notes optional notes
      @param durationMinutes time in minutes, must be positive
      @param intensityLevel intensity from 1 to 5
      @return the exercise that was added
      @throws IllegalStateException if no workout is open
      @throws IllegalArgumentException if any value is invalid
   */
   public Exercise addFlexibility(String name, String notes, double durationMinutes, int intensityLevel)
   {
      Workout workout = requireOpenWorkout();
      Exercise exercise = new FlexibilityExercise(name, workout.getDate(), notes, durationMinutes, intensityLevel);
      workout.addExercise(exercise);
      LOG.info("Added exercise to '" + workout.getWorkoutName() + "': " + exercise.getSummary());
      notifyListeners();
      return exercise;
   }

   /**
      Saves the open workout to the log and closes it.
      @return the workout that was saved
      @throws IllegalStateException if no workout is open or it has
      no exercises
   */
   public Workout finishWorkout()
   {
      Workout workout = requireOpenWorkout();
      if (workout.getExerciseCount() == 0)
      {
         throw new IllegalStateException("This workout has no exercises yet. Add one first");
      }
      log.addWorkout(workout);
      currentWorkout = null;
      LOG.info(String.format("Finished workout '%s': %d exercise(s), ~%.0f cal",
            workout.getWorkoutName(), workout.getExerciseCount(), workout.getTotalCalories()));
      notifyListeners();
      return workout;
   }

   /**
      Throws away the open workout without saving it.
      @throws IllegalStateException if no workout is open
   */
   public void discardWorkout()
   {
      Workout workout = requireOpenWorkout();
      currentWorkout = null;
      LOG.info("Discarded workout '" + workout.getWorkoutName() + "' with "
            + workout.getExerciseCount() + " exercise(s)");
      notifyListeners();
   }

   /**
      Sets the calorie goal, replacing any earlier one.
      @param description what the goal is for, must not be blank
      @param targetCalories the calorie target, must be positive
      @throws IllegalArgumentException if either value is invalid
   */
   public void setGoal(String description, double targetCalories)
   {
      currentGoal = new Goal(description, targetCalories);
      LOG.info(String.format("Goal set: '%s', target ~%.0f cal", description, targetCalories));
      notifyListeners();
   }

   /**
      Tells every registered listener that the state has changed.
   */
   private void notifyListeners()
   {
      LOG.fine("Telling " + listeners.size() + " listener(s) the state changed");
      for (AscentListener listener : listeners)
      {
         listener.stateChanged();
      }
   }

   /**
      Gets the open workout or fails if there is none.
      @return the open workout
      @throws IllegalStateException if no workout is open
   */
   private Workout requireOpenWorkout()
   {
      if (currentWorkout == null)
      {
         throw new IllegalStateException("Start a workout first");
      }
      return currentWorkout;
   }
}
