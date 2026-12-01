package ascent.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests for Workout, WorkoutLog and the date check they rely on.
 * Each test starts from the same three exercises: a strength lift
 * (202.5 cal), a run (200 cal) and a yoga session (90 cal).
 */
public class WorkoutTest
{
   private static final String DATE = "2026-10-30";

   private StrengthExercise bench;
   private CardioExercise run;
   private FlexibilityExercise yoga;

   @BeforeEach
   public void setUp()
   {
      bench = new StrengthExercise("Bench Press", DATE, "", 3, 10, 135);
      run = new CardioExercise("Treadmill Run", DATE, "", 2, 20);
      yoga = new FlexibilityExercise("Yoga Flow", DATE, "", 30, 3);
   }

   // Workout

   @Test
   @DisplayName("Workout: a new workout is empty and has 0 calories")
   public void newWorkoutIsEmpty()
   {
      Workout workout = new Workout("Push Day", DATE);
      assertEquals(0, workout.getExerciseCount());
      assertEquals(0.0, workout.getTotalCalories(), 0.001);
   }

   @Test
   @DisplayName("Workout: total adds up all three kinds of exercise (492.5 cal)")
   public void totalCaloriesAddsEveryExercise()
   {
      Workout workout = new Workout("Push Day", DATE);
      workout.addExercise(bench);
      workout.addExercise(run);
      workout.addExercise(yoga);
      assertEquals(3, workout.getExerciseCount());
      assertEquals(492.5, workout.getTotalCalories(), 0.001);
   }

   @Test
   @DisplayName("Workout: exercises stay in the order they were added")
   public void exercisesKeepOrder()
   {
      Workout workout = new Workout("Push Day", DATE);
      workout.addExercise(yoga);
      workout.addExercise(bench);
      assertSame(yoga, workout.getExercises().get(0));
      assertSame(bench, workout.getExercises().get(1));
   }

   @Test
   @DisplayName("Workout: adding null is rejected and nothing is added")
   public void addNullExerciseRejected()
   {
      Workout workout = new Workout("Push Day", DATE);
      IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
            () -> workout.addExercise(null));
      assertEquals("Exercise cannot be null", e.getMessage());
      assertEquals(0, workout.getExerciseCount());
   }

   @Test
   @DisplayName("Workout: a blank name or a bad date is rejected")
   public void badWorkoutRejected()
   {
      assertThrows(IllegalArgumentException.class, () -> new Workout("", DATE));
      assertThrows(IllegalArgumentException.class, () -> new Workout("   ", DATE));
      assertThrows(IllegalArgumentException.class, () -> new Workout(null, DATE));
      assertThrows(IllegalArgumentException.class, () -> new Workout("Push Day", "2026-02-30"));
      assertThrows(IllegalArgumentException.class, () -> new Workout("Push Day", null));
   }

   // WorkoutLog

   @Test
   @DisplayName("Log: a new log is empty and has 0 lifetime calories")
   public void newLogIsEmpty()
   {
      WorkoutLog log = new WorkoutLog();
      assertEquals(0, log.getWorkoutCount());
      assertEquals(0.0, log.getTotalCaloriesAllTime(), 0.001);
   }

   @Test
   @DisplayName("Log: lifetime total adds up every workout (695 cal)")
   public void lifetimeTotal()
   {
      Workout first = new Workout("Push Day", DATE);
      first.addExercise(bench);
      first.addExercise(run);
      first.addExercise(yoga);
      Workout second = new Workout("Chest Day", "2026-10-31");
      second.addExercise(bench);

      WorkoutLog log = new WorkoutLog();
      log.addWorkout(first);
      log.addWorkout(second);
      assertEquals(2, log.getWorkoutCount());
      assertEquals(695.0, log.getTotalCaloriesAllTime(), 0.001);
   }

   @Test
   @DisplayName("Log: adding null is rejected and the count stays the same")
   public void addNullWorkoutRejected()
   {
      WorkoutLog log = new WorkoutLog();
      IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
            () -> log.addWorkout(null));
      assertEquals("Workout cannot be null", e.getMessage());
      assertEquals(0, log.getWorkoutCount());
   }

   // DateUtil

   @Test
   @DisplayName("Dates: real dates written as YYYY-MM-DD are valid")
   public void validDates()
   {
      assertTrue(DateUtil.isValidDate("2026-10-30"));
      assertTrue(DateUtil.isValidDate("2026-01-01"));
      assertTrue(DateUtil.isValidDate("2026-12-31"));
   }

   @Test
   @DisplayName("Dates: Feb 29 is valid in a leap year and invalid otherwise")
   public void leapDay()
   {
      assertTrue(DateUtil.isValidDate("2028-02-29"));
      assertFalse(DateUtil.isValidDate("2026-02-29"));
   }

   @Test
   @DisplayName("Dates: wrong shapes and impossible days are invalid")
   public void invalidDates()
   {
      String[] bad = { "2026-02-30", "2026-13-01", "2026-04-31", "2026-2-3",
            "10/30/2026", "2026/10/30", "not a date", "", " " };
      for (String date : bad)
      {
         assertFalse(DateUtil.isValidDate(date), "should be invalid: '" + date + "'");
      }
      assertFalse(DateUtil.isValidDate(null));
   }
}
