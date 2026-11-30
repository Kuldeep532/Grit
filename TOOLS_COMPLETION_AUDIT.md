# Nexus Life — tools completion review

Reviewed against the current `master` branch on 30 November 2026.

## Current tool set

### 1. Decision Lens
- Compare two choices.
- Rate expected impact, personal fit and ease of starting from 1 to 5.
- Show both totals out of 15 and a balanced explanation for a tie.
- Includes a clear action to start a fresh comparison.
- Comparisons are temporary and are not saved as a history.

### 2. Daily Reset
- Add thoughts to Act on this, Plan for later or Let this go.
- Mark Act on this items as completed.
- Restore completed items to the active list.
- Remove entries and save the next step.
- Lists and the next step are stored locally on the device.

### 3. Focus Environment
- Save one main goal, up to three supporting steps and a next-session note.
- Choose Low, Steady or High energy.
- Choose a 15, 25 or 45 minute focus session.
- Start, pause, resume, end and restart a session.
- Session end time and pause state are saved locally. When the user returns after leaving the screen or reopening the app, the remaining time is recalculated.
- No completion notification is sent when the app is closed.

### 4. Life Guide
- Uses open tasks, reminder timing, today's incomplete habits, Daily Reset and Focus Environment details.
- Evaluates transparent rules on the device; it is not a machine-learning model or online AI.
- Shows up to four suggestions and explains why each one was selected.
- Lets the user choose a suggestion as the Focus Environment goal.
- Does not edit, complete, remove or reschedule the source tasks and habits.

### Charging Focus
- Optional charging reminder can be enabled in Settings.
- When enabled and notification permission is available, connecting the charger can show a reminder.
- The user opens Charging Focus and chooses when to start voluntary Android screen pinning.
- The user can end pinning, use Android's unpin controls, or close the screen before pinning.
- Disconnecting the charger ends the Charging Focus screen.
- This feature is Android-specific.

## Completion boundary

The current four Tools plus Charging Focus have their main intended workflows implemented. The fifth tool has not been started. The full visual redesign remains a separate next phase, after the tool set is stable.

## Verification boundary

Source-level checks confirmed that the controls, callbacks, local storage paths and main behaviours described above are present. No Android build, automated test suite, emulator, physical-device test or TalkBack test was run for this review. Therefore this document does not claim runtime or accessibility certification.
