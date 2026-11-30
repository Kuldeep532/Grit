# Nexus Life tool libraries

Nexus Life uses Kotlin Multiplatform and Compose. Dependencies are selected by the actual job each tool performs; a separate third-party library is not added when Kotlin or Android already provides a smaller, more reliable solution.

| Tool | Library or platform capability | Why it is used |
| --- | --- | --- |
| Decision Lens | Kotlin standard library | The comparison is transparent arithmetic over the user's own ratings. A scoring dependency would add weight without improving the result. |
| Daily Reset | AndroidX DataStore Preferences | Keeps the user's lists and next step on the device. The project already includes this dependency. |
| Focus Environment | kotlinx.coroutines, kotlinx-datetime and AndroidX DataStore Preferences | Saves the goal, steps and preferences locally. The focus session end time and pause state are also saved, so the countdown can catch up when the user returns after leaving the screen. These dependencies are already present. |
| Life Guide | JsonLogicKMP 1.0.0 (Apache-2.0) | Evaluates readable, local priority rules over the user's tasks, today's planned habits and Daily Reset notes. It supports the project's Android, iOS and JVM targets. |
| Charging Focus | Android screen-pinning system APIs | Uses the phone's built-in voluntary screen pinning rather than adding another library. |

## Life Guide privacy and behaviour

- Suggestions are evaluated on the device. No online AI service or account is required.
- The guide explains why an item was suggested and adapts its suggested working pace to the energy level and session duration already selected in Focus Environment.
- The selected duration is a suggested work block, not an estimate of how long a task will take.
- It does not create, complete, delete or reschedule tasks and habits.
- The user always chooses whether to follow a suggestion.
- The rule set can be expanded later, and an optional on-device model can be evaluated separately if it provides a measurable improvement.

## Focus Environment timer behaviour

- Focus session end time and pause state are saved locally.
- When the user returns after leaving the screen or reopening the app, the remaining time is recalculated from the saved end time.
- No completion notification is sent when the app is closed.

## Why there is no JavaScript library

The app's shared business logic is Kotlin Multiplatform. Adding a JavaScript runtime just for suggestions would increase app complexity and size without a clear benefit. JsonLogicKMP provides a Kotlin Multiplatform rules evaluator instead.
