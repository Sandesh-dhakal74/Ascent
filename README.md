# Ascent

Ascent is a fitness workout planner with a Swing GUI. You log workouts, add strength, cardio, and flexibility exercises to them, and Ascent estimates the calories burned for each exercise and for the whole workout. You can also set a calorie goal and watch a progress bar fill as you log workouts.

I built it for CS3354 (Object-Oriented Programming in Java) at Texas State University. Phase 1 was a console program. Phase 2 puts a GUI on the same back end.

## Preview

![Ascent GUI](docs/images/gui-preview.png)

## Requirements

- JDK 11 or newer. The code uses `String.isBlank()`, which was added in Java 11. I built and tested it with JDK 21.
- No other libraries to run the app. Swing comes with the JDK. Running the tests takes one extra jar, described under Extra credit below.

Run `javac -version` and `java -version` to check. Both should say 11 or higher.

## Entry point

`ascent.gui.AscentApp`

## How to compile and run

From the repo root (the folder that contains `src`):

Windows:

```
javac --release 11 -d out src\ascent\model\*.java src\ascent\controller\*.java src\ascent\gui\*.java
java -cp out ascent.gui.AscentApp
```

macOS or Linux:

```
javac --release 11 -d out src/ascent/model/*.java src/ascent/controller/*.java src/ascent/gui/*.java
java -cp out ascent.gui.AscentApp
```

The compiled classes go in an `out` folder. You can also open `AscentApp.java` in VS Code and click Run.

## Javadoc

The generated HTML is in `docs/javadoc`. Open `docs/javadoc/index.html` in a browser. To regenerate it from the repo root:

```
javadoc -d docs/javadoc -sourcepath src -subpackages ascent -windowtitle "Ascent" -doctitle "Ascent: Fitness Workout Planner" -encoding UTF-8
```

## Using the app

The window has three tabs.

**Workout.** Type a workout name and a date. The date box starts out as today and must be a real date written as YYYY-MM-DD. Press Start workout. Then press Add exercise..., pick Strength, Cardio, or Flexibility in the dialog, and fill in the fields:

- Strength: sets, reps, and weight in pounds
- Cardio: distance in miles and duration in minutes
- Flexibility: duration in minutes and intensity from 1 to 5

Each exercise appears in the list with its estimated calories, and the running total sits under the list. Finish workout saves the workout to the history (it needs at least one exercise). Discard workout throws it away after a Yes/No confirmation.

**History.** The left list shows every finished workout with its calories. Pick one and its exercises show on the right. The lifetime total is at the bottom.

**Goal.** Enter a description and a target in calories, then press Set goal. A progress bar shows the percent reached, and the text under it shows how many calories remain, or "Goal achieved!" once you pass the target.

Bad input never closes a dialog or loses what you typed. A red message appears next to the form and says what to fix (for example "Sets must be a whole number" or "Intensity level must be between 1 and 5"). Every tab redraws as soon as something changes, so the History and Goal tabs are already up to date when you switch to them.

## How calories are estimated

These are rough estimates for the demo, not medical numbers.

- Strength: volume (sets x reps x weight) x 0.05
- Cardio: duration x 10 x (10 / pace), where pace is minutes per mile. The duration cancels out, so this works out to about 100 calories per mile at any pace.
- Flexibility: duration x (1.5 + intensity x 0.5)

## Project layout

```
src/ascent/model        Exercise (abstract), StrengthExercise, CardioExercise,
                        FlexibilityExercise, Workout, WorkoutLog, Goal, DateUtil
src/ascent/controller   AscentController, AscentListener, AppLog
src/ascent/gui          AscentApp (main), MainWindow, WorkoutPanel, HistoryPanel,
                        GoalPanel, AddExerciseDialog, FormPanel, FormInput,
                        MessageLabel
test/ascent/model       ExerciseTest, WorkoutTest, GoalTest
test/ascent/controller  AscentControllerTest, AppLogTest
docs/javadoc            generated Javadoc
docs/images             GUI preview and test screenshots
docs                    sample-ascent-log.txt, test-results.txt
```

The model package is the Phase 1 back end, reused as it was. The controller holds the current workout, the log, and the goal, and it is the only thing the screens talk to. The gui package only draws things and passes what the user typed to the controller.

## Design change: Observer pattern

In the first version of the GUI, every screen was handed a `Runnable` and had to call it after each change so that `MainWindow.refreshAll()` could redraw the other tabs. That was five calls spread over two panels, and `refreshAll()` had the three panels written into it by name. If someone forgot one call, a tab showed old numbers and nothing complained.

Now `AscentController` is the subject and `AscentListener` is the observer interface. The controller calls `stateChanged()` on every listener after each successful change, and each tab re-reads what it needs from the controller. A failed action throws before anyone is notified. Adding a fourth tab means one `addListener` line in `MainWindow` and nothing else.

## Sample run

In the Workout tab, start a workout named Push Day with the date 2026-10-30, then add these three exercises:

- Strength: Bench Press, 3 sets, 10 reps, 135 lbs
- Cardio: Treadmill Run, 2 miles, 20 minutes
- Flexibility: Yoga Flow, 30 minutes, intensity 3

Press Finish workout, then go to the Goal tab and set "Weekly calories" with a target of 1000. You should see these results:

- Bench Press: 3 x 10 @ 135.0 lbs (volume 4050 lbs, ~203 cal)
- Treadmill Run: 2.00 mi in 20 min (pace 10.0 min/mi, ~200 cal)
- Yoga Flow: 30 min at intensity 3/5 (~90 cal)
- Workout total: ~493 calories across 3 exercise(s)
- Goal progress: ~493 / 1000 calories (49%), with ~508 remaining

## Extra credit: logging and automated unit tests

I am claiming one extra credit feature, logging together with automated unit tests, which the assignment counts as one feature.

### Logging

The app writes a log with `java.util.logging`, set up in `AppLog`. The file is `logs/ascent.log`, created in the folder you start the program from. Each run adds to the end of the file. Every line has the time, the level, the class that wrote it, and the message:

```
2026-11-30 19:30:32 WARNING MessageLabel: Rejected: Intensity level must be between 1 and 5
2026-11-30 19:30:36 INFO    AscentController: Added exercise to 'Push Day': Yoga Flow: 30 min at intensity 3/5 (~90 cal)
2026-11-30 19:30:39 INFO    AscentController: Finished workout 'Push Day': 3 exercise(s), ~493 cal
```

What gets logged:

- INFO: the program starting, a workout started, an exercise added, a workout finished or discarded, and a goal set.
- WARNING: any input a screen rejects, with the same message the user sees.
- SEVERE: an unexpected error, with its stack trace.
- FINE: extra detail, hidden unless you start the program with `-Dascent.log.level=FINE`.

If the log file cannot be opened, for example because the folder is not writable, the program prints the log lines to the console and keeps running. Each line is flushed as it is written, so the file is complete even if the program is stopped suddenly.

A full sample from a demo run is in `docs/sample-ascent-log.txt`. The real `logs/` folder is not committed, because `.gitignore` skips `*.log`.

### Unit tests

There are 66 JUnit 5 tests in `test/`. They cover the core logic, invalid operations, and boundary cases:

- `test/ascent/model` checks the three calorie formulas against numbers worked out by hand, the summary text, the workout and log totals, the goal percentage, and the date check. Boundaries include 1 set against 0 sets, intensity 1 and 5 against 0 and 6, weight 0, Feb 29 in a leap year and not, and a goal that lands exactly on its target.
- `test/ascent/controller` checks the rules of the controller (no second workout while one is open, no finishing an empty workout, a rejected action leaves everything unchanged) and the Observer behavior (each successful action tells every listener exactly once, a rejected action tells nobody, and the state is already updated when a listener runs). `AppLogTest` checks the log file format, the console fallback, and the lines the controller and `MessageLabel` write.

The JUnit jar is not in the repo, because `.gitignore` skips `*.jar`. Download it once from the repo root. The app must already be compiled into `out`, as described above.

Windows (PowerShell):

```
mkdir lib
curl.exe -L -o lib\junit-platform-console-standalone-1.10.2.jar https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar
javac --release 11 -cp "out;lib\junit-platform-console-standalone-1.10.2.jar" -d out-test test\ascent\model\*.java test\ascent\controller\*.java
java -jar lib\junit-platform-console-standalone-1.10.2.jar execute --class-path out --class-path out-test --select-package ascent.model --select-package ascent.controller
```

macOS or Linux:

```
mkdir -p lib
curl -L -o lib/junit-platform-console-standalone-1.10.2.jar https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar
javac --release 11 -cp "out:lib/junit-platform-console-standalone-1.10.2.jar" -d out-test test/ascent/model/*.java test/ascent/controller/*.java
java -jar lib/junit-platform-console-standalone-1.10.2.jar execute --class-path out --class-path out-test --select-package ascent.model --select-package ascent.controller
```

You should see `66 tests successful` and `0 tests failed`. The full output from my run is in `docs/test-results.txt`. Two log lines appear in the middle of the output. They come from the test that checks the console fallback, and they are not errors.

## Known limitations

- Data is kept in memory only. Everything is lost when you close the window.
- Only one goal can be set at a time. Setting a new one replaces the old one.
- Workouts and exercises cannot be edited or deleted after they are added. The only way to undo a workout in progress is Discard.
- Values are only checked to be positive, so unrealistic numbers such as 30 miles in 1 minute are accepted.
- Dates are stored and shown as text. History is listed in the order workouts were finished, not sorted by date.
- `Workout.printSummary`, `WorkoutLog.printHistory`, and `Goal.printProgress` still print to the console from Phase 1. The GUI does not call them.
- The tests cover the model, the controller, and logging. The Swing screens themselves were tested by hand, and the screenshots of each test are in `docs/images`.
- The log file is never trimmed, so it grows with every run.