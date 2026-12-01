package ascent.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests for Goal: its progress percent, when it counts as achieved,
 * and the values it refuses.
 */
public class GoalTest
{
   private WorkoutLog log;
   private StrengthExercise bench;

   /**
      Builds a log holding one workout with one lift worth 202.5 cal.
   */
   @BeforeEach
   public void setUp()
   {
      bench = new StrengthExercise("Bench Press", "2026-10-30", "", 3, 10, 135);
      Workout workout = new Workout("Push Day", "2026-10-30");
      workout.addExercise(bench);
      log = new WorkoutLog();
      log.addWorkout(workout);
   }

   @Test
   @DisplayName("Goal: 202.5 cal against a target of 1000 is about 20.25 percent")
   public void progressPercent()
   {
      Goal goal = new Goal("Weekly calories", 1000);
      assertEquals(20.25, goal.getProgressPercent(log), 0.001);
      assertFalse(goal.isAchieved(log));
   }

   @Test
   @DisplayName("Goal: progress can go past 100 percent")
   public void progressAboveHundred()
   {
      Goal goal = new Goal("Small goal", 100);
      assertEquals(202.5, goal.getProgressPercent(log), 0.001);
      assertTrue(goal.isAchieved(log));
   }

   @Test
   @DisplayName("Goal: an empty log is 0 percent")
   public void emptyLogIsZeroPercent()
   {
      Goal goal = new Goal("Weekly calories", 1000);
      assertEquals(0.0, goal.getProgressPercent(new WorkoutLog()), 0.001);
   }

   @Test
   @DisplayName("Goal: landing exactly on the target counts as achieved, just short does not")
   public void exactTargetIsAchieved()
   {
      double exact = bench.estimateCalories();
      assertTrue(new Goal("Exactly", exact).isAchieved(log));
      assertFalse(new Goal("Just short", exact + 0.01).isAchieved(log));
   }

   @Test
   @DisplayName("Goal: a blank description is rejected")
   public void blankDescriptionRejected()
   {
      assertThrows(IllegalArgumentException.class, () -> new Goal("", 1000));
      assertThrows(IllegalArgumentException.class, () -> new Goal("   ", 1000));
      assertThrows(IllegalArgumentException.class, () -> new Goal(null, 1000));
   }

   @Test
   @DisplayName("Goal: a target of 0 or less is rejected, a tiny positive target is fine")
   public void targetMustBePositive()
   {
      IllegalArgumentException zero = assertThrows(IllegalArgumentException.class,
            () -> new Goal("Weekly calories", 0));
      assertEquals("Target calories must be positive", zero.getMessage());
      assertThrows(IllegalArgumentException.class, () -> new Goal("Weekly calories", -50));

      Goal tiny = new Goal("Tiny", 0.01);
      assertEquals(0.01, tiny.getTargetCalories(), 0.0001);
   }

   @Test
   @DisplayName("Goal: checking progress against a null log is rejected")
   public void nullLogRejected()
   {
      Goal goal = new Goal("Weekly calories", 1000);
      assertThrows(IllegalArgumentException.class, () -> goal.getProgressPercent(null));
      assertThrows(IllegalArgumentException.class, () -> goal.isAchieved(null));
   }
}
