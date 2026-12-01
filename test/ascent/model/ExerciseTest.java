package ascent.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests for the three exercise classes: the calorie math, the
 * summary text, and the rules that reject bad values.
 */
public class ExerciseTest
{
   private static final String DATE = "2026-10-30";

   // Strength

   @Test
   @DisplayName("Strength: 3 x 10 at 135 lbs moves 4050 lbs and burns 202.5 cal")
   public void strengthCalories()
   {
      StrengthExercise bench = new StrengthExercise("Bench Press", DATE, "", 3, 10, 135);
      assertEquals(4050.0, bench.getVolume(), 0.001);
      assertEquals(202.5, bench.estimateCalories(), 0.001);
   }

   @Test
   @DisplayName("Strength: summary line shows sets, reps, weight, volume and calories")
   public void strengthSummary()
   {
      StrengthExercise bench = new StrengthExercise("Bench Press", DATE, "", 3, 10, 135);
      assertEquals("Bench Press: 3 x 10 @ 135.0 lbs (volume 4050 lbs, ~203 cal)", bench.getSummary());
   }

   @Test
   @DisplayName("Strength: 1 set and 1 rep is the smallest allowed")
   public void strengthSmallestValidValues()
   {
      StrengthExercise one = new StrengthExercise("Curl", DATE, "", 1, 1, 10);
      assertEquals(0.5, one.estimateCalories(), 0.001);
   }

   @Test
   @DisplayName("Strength: weight of 0 is allowed (bodyweight) and burns 0 cal")
   public void strengthZeroWeightAllowed()
   {
      StrengthExercise pushUps = new StrengthExercise("Push-ups", DATE, "", 3, 15, 0);
      assertEquals(0.0, pushUps.estimateCalories(), 0.001);
   }

   @Test
   @DisplayName("Strength: 0 sets, 0 reps and negative weight are rejected")
   public void strengthRejectsBadValues()
   {
      IllegalArgumentException noSets = assertThrows(IllegalArgumentException.class,
            () -> new StrengthExercise("Squat", DATE, "", 0, 5, 100));
      assertEquals("Sets must be positive", noSets.getMessage());

      IllegalArgumentException noReps = assertThrows(IllegalArgumentException.class,
            () -> new StrengthExercise("Squat", DATE, "", 3, 0, 100));
      assertEquals("Reps must be positive", noReps.getMessage());

      IllegalArgumentException negative = assertThrows(IllegalArgumentException.class,
            () -> new StrengthExercise("Squat", DATE, "", 3, 5, -1));
      assertEquals("Weight cannot be negative", negative.getMessage());
   }

   // Cardio

   @Test
   @DisplayName("Cardio: 2 miles in 20 minutes is a 10 min/mile pace and burns 200 cal")
   public void cardioCalories()
   {
      CardioExercise run = new CardioExercise("Treadmill Run", DATE, "", 2, 20);
      assertEquals(10.0, run.getPaceMinPerMile(), 0.001);
      assertEquals(200.0, run.estimateCalories(), 0.001);
   }

   @Test
   @DisplayName("Cardio: calories come out to about 100 per mile at any pace")
   public void cardioIsAboutHundredPerMile()
   {
      CardioExercise slow = new CardioExercise("Walk", DATE, "", 3, 60);
      CardioExercise fast = new CardioExercise("Sprint", DATE, "", 3, 15);
      assertEquals(300.0, slow.estimateCalories(), 0.001);
      assertEquals(300.0, fast.estimateCalories(), 0.001);
   }

   @Test
   @DisplayName("Cardio: summary line shows distance, time, pace and calories")
   public void cardioSummary()
   {
      CardioExercise run = new CardioExercise("Treadmill Run", DATE, "", 2, 20);
      assertEquals("Treadmill Run: 2.00 mi in 20 min (pace 10.0 min/mi, ~200 cal)", run.getSummary());
   }

   @Test
   @DisplayName("Cardio: a very small distance and time are still accepted")
   public void cardioSmallestValues()
   {
      assertDoesNotThrow(() ->
      {
         new CardioExercise("Stroll", DATE, "", 0.01, 0.01);
      });
   }

   @Test
   @DisplayName("Cardio: zero distance and zero time are rejected")
   public void cardioRejectsBadValues()
   {
      IllegalArgumentException noDistance = assertThrows(IllegalArgumentException.class,
            () -> new CardioExercise("Run", DATE, "", 0, 20));
      assertEquals("Distance must be positive", noDistance.getMessage());

      IllegalArgumentException noTime = assertThrows(IllegalArgumentException.class,
            () -> new CardioExercise("Run", DATE, "", 2, 0));
      assertEquals("Duration must be positive", noTime.getMessage());
   }

   // Flexibility

   @Test
   @DisplayName("Flexibility: 30 minutes at intensity 3 burns 90 cal")
   public void flexibilityCalories()
   {
      FlexibilityExercise yoga = new FlexibilityExercise("Yoga Flow", DATE, "", 30, 3);
      assertEquals(90.0, yoga.estimateCalories(), 0.001);
   }

   @Test
   @DisplayName("Flexibility: summary line shows time, intensity and calories")
   public void flexibilitySummary()
   {
      FlexibilityExercise yoga = new FlexibilityExercise("Yoga Flow", DATE, "", 30, 3);
      assertEquals("Yoga Flow: 30 min at intensity 3/5 (~90 cal)", yoga.getSummary());
   }

   @Test
   @DisplayName("Flexibility: intensity 1 and 5 are the edges and are both accepted")
   public void flexibilityIntensityEdgesAccepted()
   {
      FlexibilityExercise gentle = new FlexibilityExercise("Stretch", DATE, "", 10, 1);
      FlexibilityExercise deep = new FlexibilityExercise("Stretch", DATE, "", 10, 5);
      assertEquals(20.0, gentle.estimateCalories(), 0.001);
      assertEquals(40.0, deep.estimateCalories(), 0.001);
   }

   @Test
   @DisplayName("Flexibility: intensity 0 and 6 are just outside the range and are rejected")
   public void flexibilityIntensityOutsideRejected()
   {
      IllegalArgumentException tooLow = assertThrows(IllegalArgumentException.class,
            () -> new FlexibilityExercise("Stretch", DATE, "", 10, 0));
      assertEquals("Intensity level must be between 1 and 5", tooLow.getMessage());

      IllegalArgumentException tooHigh = assertThrows(IllegalArgumentException.class,
            () -> new FlexibilityExercise("Stretch", DATE, "", 10, 6));
      assertEquals("Intensity level must be between 1 and 5", tooHigh.getMessage());
   }

   @Test
   @DisplayName("Flexibility: zero duration is rejected")
   public void flexibilityRejectsZeroDuration()
   {
      IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
            () -> new FlexibilityExercise("Stretch", DATE, "", 0, 3));
      assertEquals("Duration must be positive", e.getMessage());
   }

   // Rules every exercise shares

   @Test
   @DisplayName("Any exercise: a blank or missing name is rejected")
   public void blankNameRejected()
   {
      assertThrows(IllegalArgumentException.class, () -> new CardioExercise("", DATE, "", 1, 10));
      assertThrows(IllegalArgumentException.class, () -> new CardioExercise("   ", DATE, "", 1, 10));
      assertThrows(IllegalArgumentException.class, () -> new CardioExercise(null, DATE, "", 1, 10));
   }

   @Test
   @DisplayName("Any exercise: an impossible or badly written date is rejected")
   public void badDateRejected()
   {
      String[] bad = { "2026-02-30", "2026-2-3", "10/30/2026", "", null };
      for (String date : bad)
      {
         assertThrows(IllegalArgumentException.class,
               () -> new FlexibilityExercise("Stretch", date, "", 10, 3));
      }
   }

   @Test
   @DisplayName("Any exercise: missing notes become an empty string")
   public void nullNotesBecomeEmpty()
   {
      FlexibilityExercise yoga = new FlexibilityExercise("Yoga", DATE, null, 10, 3);
      assertEquals("", yoga.getNotes());
      yoga.setNotes(null);
      assertEquals("", yoga.getNotes());
   }
}
