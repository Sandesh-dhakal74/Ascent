package ascent.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ascent.model.Exercise;
import ascent.model.Workout;

/**
 * Tests for AscentController: the rules about when each action is
 * allowed, and the Observer behavior (who gets told, and when).
 * Every test gets a fresh controller with one listener that counts
 * how many times it was told about a change.
 */
public class AscentControllerTest
{
   private static final String DATE = "2026-10-30";

   private AscentController controller;
   private int notifications;

   @BeforeEach
   public void setUp()
   {
      controller = new AscentController();
      notifications = 0;
      controller.addListener(() -> notifications++);
   }

   // Starting, adding, finishing, discarding

   @Test
   @DisplayName("Start: opens a workout with the given name and date")
   public void startOpensWorkout()
   {
      controller.startWorkout("Push Day", DATE);
      Workout open = controller.getCurrentWorkout();
      assertNotNull(open);
      assertEquals("Push Day", open.getWorkoutName());
      assertEquals(DATE, open.getDate());
   }

   @Test
   @DisplayName("Start: a second workout while one is open is rejected and the first is kept")
   public void startWhileOpenRejected()
   {
      controller.startWorkout("Push Day", DATE);
      Workout first = controller.getCurrentWorkout();
      IllegalStateException e = assertThrows(IllegalStateException.class,
            () -> controller.startWorkout("Pull Day", DATE));
      assertTrue(e.getMessage().contains("already in progress"));
      assertSame(first, controller.getCurrentWorkout());
   }

   @Test
   @DisplayName("Start: a blank name or an impossible date is rejected and nothing opens")
   public void startWithBadInputRejected()
   {
      assertThrows(IllegalArgumentException.class, () -> controller.startWorkout("  ", DATE));
      assertThrows(IllegalArgumentException.class, () -> controller.startWorkout("Push Day", "2026-02-30"));
      assertNull(controller.getCurrentWorkout());
   }

   @Test
   @DisplayName("Add: all three exercise types are rejected when no workout is open")
   public void addWithoutWorkoutRejected()
   {
      IllegalStateException strength = assertThrows(IllegalStateException.class,
            () -> controller.addStrength("Squat", "", 3, 5, 100));
      assertEquals("Start a workout first", strength.getMessage());
      assertThrows(IllegalStateException.class, () -> controller.addCardio("Run", "", 2, 20));
      assertThrows(IllegalStateException.class, () -> controller.addFlexibility("Yoga", "", 30, 3));
   }

   @Test
   @DisplayName("Add: every exercise gets the date of its workout")
   public void exercisesUseWorkoutDate()
   {
      controller.startWorkout("Push Day", DATE);
      Exercise strength = controller.addStrength("Bench Press", "", 3, 10, 135);
      Exercise cardio = controller.addCardio("Run", "", 2, 20);
      Exercise flexibility = controller.addFlexibility("Yoga", "", 30, 3);
      assertEquals(DATE, strength.getDate());
      assertEquals(DATE, cardio.getDate());
      assertEquals(DATE, flexibility.getDate());
      assertEquals(3, controller.getCurrentWorkout().getExerciseCount());
   }

   @Test
   @DisplayName("Add: an invalid exercise is rejected and the workout is unchanged")
   public void invalidExerciseLeavesWorkoutUnchanged()
   {
      controller.startWorkout("Push Day", DATE);
      assertThrows(IllegalArgumentException.class, () -> controller.addStrength("Squat", "", 0, 5, 100));
      assertThrows(IllegalArgumentException.class, () -> controller.addFlexibility("Yoga", "", 30, 6));
      assertEquals(0, controller.getCurrentWorkout().getExerciseCount());
   }

   @Test
   @DisplayName("Finish: with no workout open is rejected")
   public void finishWithoutWorkoutRejected()
   {
      assertThrows(IllegalStateException.class, () -> controller.finishWorkout());
   }

   @Test
   @DisplayName("Finish: a workout with no exercises is rejected and stays open")
   public void finishEmptyWorkoutRejected()
   {
      controller.startWorkout("Push Day", DATE);
      IllegalStateException e = assertThrows(IllegalStateException.class,
            () -> controller.finishWorkout());
      assertTrue(e.getMessage().contains("no exercises"));
      assertNotNull(controller.getCurrentWorkout());
      assertEquals(0, controller.getLog().getWorkoutCount());
   }

   @Test
   @DisplayName("Finish: saves the workout to the log and closes it")
   public void finishSavesAndCloses()
   {
      controller.startWorkout("Push Day", DATE);
      controller.addStrength("Bench Press", "", 3, 10, 135);
      Workout saved = controller.finishWorkout();
      assertNull(controller.getCurrentWorkout());
      assertEquals(1, controller.getLog().getWorkoutCount());
      assertSame(saved, controller.getLog().getWorkouts().get(0));
   }

   @Test
   @DisplayName("Finish: a new workout can be started afterwards")
   public void canStartAgainAfterFinish()
   {
      controller.startWorkout("Push Day", DATE);
      controller.addCardio("Run", "", 2, 20);
      controller.finishWorkout();
      controller.startWorkout("Pull Day", DATE);
      assertEquals("Pull Day", controller.getCurrentWorkout().getWorkoutName());
   }

   @Test
   @DisplayName("Discard: closes the workout without saving it")
   public void discardClosesWithoutSaving()
   {
      controller.startWorkout("Push Day", DATE);
      controller.addCardio("Run", "", 2, 20);
      controller.discardWorkout();
      assertNull(controller.getCurrentWorkout());
      assertEquals(0, controller.getLog().getWorkoutCount());
   }

   @Test
   @DisplayName("Discard: with no workout open is rejected")
   public void discardWithoutWorkoutRejected()
   {
      assertThrows(IllegalStateException.class, () -> controller.discardWorkout());
   }

   // Goal

   @Test
   @DisplayName("Goal: a new goal replaces the old one")
   public void newGoalReplacesOld()
   {
      assertNull(controller.getGoal());
      controller.setGoal("Weekly calories", 1000);
      controller.setGoal("Monthly calories", 4000);
      assertEquals("Monthly calories", controller.getGoal().getDescription());
      assertEquals(4000.0, controller.getGoal().getTargetCalories(), 0.001);
   }

   @Test
   @DisplayName("Goal: a bad goal is rejected and the old goal is kept")
   public void badGoalKeepsOld()
   {
      controller.setGoal("Weekly calories", 1000);
      assertThrows(IllegalArgumentException.class, () -> controller.setGoal("Broken", 0));
      assertThrows(IllegalArgumentException.class, () -> controller.setGoal("", 500));
      assertEquals("Weekly calories", controller.getGoal().getDescription());
   }

   // Observer behavior

   @Test
   @DisplayName("Observer: each successful action tells the listener exactly once")
   public void everySuccessNotifiesOnce()
   {
      controller.startWorkout("Push Day", DATE);
      assertEquals(1, notifications);
      controller.addStrength("Bench Press", "", 3, 10, 135);
      assertEquals(2, notifications);
      controller.addCardio("Run", "", 2, 20);
      assertEquals(3, notifications);
      controller.addFlexibility("Yoga", "", 30, 3);
      assertEquals(4, notifications);
      controller.finishWorkout();
      assertEquals(5, notifications);
      controller.startWorkout("Pull Day", DATE);
      assertEquals(6, notifications);
      controller.discardWorkout();
      assertEquals(7, notifications);
      controller.setGoal("Weekly calories", 1000);
      assertEquals(8, notifications);
   }

   @Test
   @DisplayName("Observer: a rejected action does not tell the listener anything")
   public void failuresDoNotNotify()
   {
      assertThrows(IllegalStateException.class, () -> controller.finishWorkout());
      assertThrows(IllegalStateException.class, () -> controller.discardWorkout());
      assertThrows(IllegalStateException.class, () -> controller.addCardio("Run", "", 2, 20));
      assertThrows(IllegalArgumentException.class, () -> controller.startWorkout("", DATE));
      assertThrows(IllegalArgumentException.class, () -> controller.setGoal("Broken", -1));
      assertEquals(0, notifications);

      controller.startWorkout("Push Day", DATE);
      assertEquals(1, notifications);
      assertThrows(IllegalStateException.class, () -> controller.startWorkout("Again", DATE));
      assertThrows(IllegalArgumentException.class, () -> controller.addStrength("Squat", "", 0, 5, 100));
      assertThrows(IllegalStateException.class, () -> controller.finishWorkout());
      assertEquals(1, notifications);
   }

   @Test
   @DisplayName("Observer: the state is already updated when the listener is called")
   public void stateIsUpdatedBeforeListenersRun()
   {
      List<String> seen = new ArrayList<String>();
      controller.addListener(() -> seen.add(controller.getCurrentWorkout() == null
            ? "no workout, log has " + controller.getLog().getWorkoutCount()
            : "workout " + controller.getCurrentWorkout().getWorkoutName()));

      controller.startWorkout("Push Day", DATE);
      controller.addCardio("Run", "", 2, 20);
      controller.finishWorkout();

      assertEquals("workout Push Day", seen.get(0));
      assertEquals("workout Push Day", seen.get(1));
      assertEquals("no workout, log has 1", seen.get(2));
   }

   @Test
   @DisplayName("Observer: every registered listener is told")
   public void allListenersAreTold()
   {
      int[] second = new int[1];
      controller.addListener(() -> second[0]++);
      controller.startWorkout("Push Day", DATE);
      controller.discardWorkout();
      assertEquals(2, notifications);
      assertEquals(2, second[0]);
   }

   @Test
   @DisplayName("Observer: a removed listener stops hearing, the others keep hearing")
   public void removedListenerStopsHearing()
   {
      int[] removedCount = new int[1];
      AscentListener removable = () -> removedCount[0]++;
      controller.addListener(removable);
      controller.startWorkout("Push Day", DATE);
      assertEquals(1, removedCount[0]);

      controller.removeListener(removable);
      controller.discardWorkout();
      assertEquals(1, removedCount[0]);
      assertEquals(2, notifications);
   }
}
