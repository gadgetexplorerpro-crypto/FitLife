# FitLife Workout Animation System

A 100% offline, 60fps biomechanical exercise animation module built natively in Kotlin + Jetpack Compose inside `com.example.workout.animation`.

## Architecture Overview

| File | Responsibility |
| --- | --- |
| `ExerciseAnimationModels.kt` | `@Serializable` exercise schema (`AnimatedExercise`, `ExerciseAnimationSpec`, `KeyframePose`, `JointAngles`), cubic `easeInOutCubic` pose interpolation, and JSON serializer. |
| `ExerciseAnimationLibrary.kt` + `ExercisePoseLibraryExt.kt` | Complete 60-exercise library across 11 categories (Chest, Back, Shoulders, Arms, Core/Abs, Legs, Glutes, Full Body, Cardio/HIIT, Stretching, Yoga/Mobility) with form cues, common mistakes, progressions, and `findBestMatch()` lookup. |
| `ExerciseAnimationRenderer.kt` | Unified `ExerciseAnimationView` composable implementing the 3-engine fallback chain (`VIDEO -> LOTTIE -> SKELETON`), 16-joint forward-kinematics Canvas renderer, Side/Front views, mirror toggle, working-muscle neon aura, dynamic equipment props, lifecycle auto-pause, reduced-motion static pose mode, and synchronized rep counting. |
| `WorkoutFeedbackEngines.kt` | Native Android `TextToSpeech` Voice Coach (`WorkoutVoiceCoach`), tactile `Vibrator` patterns (`WorkoutHaptics`), screen wake lock (`KeepScreenAwakeEffect`), and system reduced-motion check. |
| `WorkoutAnimationPlayerDialog.kt` | Full-screen workout player (55% animation stage, 45% live timer/rep counter, set progress, rest screen with countdown ring + next-exercise preview animation, and confetti completion screen). |
| `ExerciseAnimationScreens.kt` | 60-exercise animated grid library (battery-saving visibility pause), Exercise Detail with highlighted muscle body map, and Dev **Animation Lab** pose editor + JSON exporter. |

## How to Add a New Exercise

1. Open the in-app **Workouts → Animation Library → Animation Lab** to sculpt each keyframe pose with live joint-angle sliders and tap **Export JSON**.
2. Add a new `AnimatedExercise(...)` entry to `ExerciseAnimationLibrary.kt` (or `ExercisePoseLibraryExt.kt`) with:
   - `id`, `name`, `category`, `primaryMuscles`, `secondaryMuscles`, `equipment`, `difficulty`, `type` (`REPS` or `TIMED`)
   - `defaultSets`, `defaultRepsOrSeconds`, `restSeconds`, `caloriesPerMinute`
   - 3–5 `formCues`, 2–3 `commonMistakes`, and optional `easierVariationId` / `harderVariationId`
   - `animation = PosePresets.buildSpec(poses = listOf(...), defaultView = ..., prop = ...)`
3. The exercise automatically appears in the 60fps Exercise Library, Detail Screen, Animation Lab, and Guided Workout Player.

## How to Replace the Skeleton with a Video or Lottie File

`ExerciseAnimationView` automatically resolves engines in priority order: **Video → Lottie → Skeleton** (never showing an empty box).

- **Local Video (`.mp4` / `.webm`)**:
  1. Place your muted looping clip in `app/src/main/res/raw/push_up_demo.mp4`.
  2. Set `engine = AnimationEngineType.VIDEO` and `source = "push_up_demo.mp4"` on the exercise's `ExerciseAnimationSpec`.
  3. If the file is missing or unavailable, `ExerciseAnimationView` transparently falls back to the 60fps Skeleton renderer.
- **Lottie JSON**:
  1. Place your `.json` file in `app/src/main/assets/animations/push_up.json`.
  2. Set `engine = AnimationEngineType.LOTTIE` and `source = "animations/push_up.json"`.
  3. If the asset is absent, the Skeleton renderer takes over automatically with zero visual interruption.
