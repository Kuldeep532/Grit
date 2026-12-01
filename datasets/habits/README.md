# Sleep and Habit Pattern Data

## Intended use
These files are candidates for a future reminder engine that learns recurring routines and suggests helpful reminder windows. They are not part of the medical factual Q&A collection.

## Candidate source files
- `Lifestyle_Habit_Dataset.csv`
- `daily_logs.csv`
- `weekly_summaries.csv`
- `Daily_Habit_Tracker.csv`
- `interventions.csv`

## Excluded source file
- `users.csv` — do not publish or bundle. It is not required for general pattern extraction and may link activity records to individuals.

## Privacy and publication gate
Do not upload raw daily or weekly records to a public repository until the owner confirms that the records are synthetic or irreversibly de-identified and that redistribution is allowed by the dataset licence. If they are real user records, keep them private and do not use them as a public training corpus.

Preferred pipeline:
1. Review each file's licence, source, and data dictionary.
2. Remove user IDs and direct or indirect identifiers.
3. Aggregate recurring patterns by time window and habit category.
4. Export a small, non-identifying pattern catalogue for the app.
5. Keep each user's actual routine, reminder history, and preferences local to that user.

The pattern catalogue should describe tendencies, not prescribe health treatment. Reminders must be optional, editable, and based on the user's own observed routine.
