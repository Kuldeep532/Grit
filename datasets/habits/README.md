# Personal Habit and Reminder Data

## Intended use
Habit information is used by Nexus Life to analyse the current user's own routine and progress on that device. The app should learn from the user's own tracker history and suggest optional, editable reminder windows. This is separate from factual Q&A and is not a medical feature.

## Public repository policy
Raw user-level sample files are not included in this public repository. Earlier copies of `users.csv`, `Daily_Habit_Tracker.csv`, `interventions.csv`, and `weekly_summaries.csv` have been removed from the current branch because their provenance, licence, and de-identification status were not established. Their earlier versions may remain in Git history; removing a file from the latest version does not erase previous commits.

Do not re-add these files unless their source, licence, and synthetic or irreversible de-identification status are verified. Never publish direct identifiers or sensitive records such as mental-health history, body measurements, sleep logs, or personal activity histories.

## App-side pattern analysis
The Assistant uses the user's own Habit Tracker records stored in the app database. It can report recorded consistency and streak summaries. Personal records remain on the device and are not uploaded to train a public model.

For future reminder suggestions:
1. Use only the current user's own locally recorded routine.
2. Prefer aggregated time windows and repeated patterns rather than raw logs.
3. Do not infer medical conditions or prescribe treatment.
4. Make suggestions optional, editable, and easy to dismiss.
5. Never treat sample correlations as guaranteed outcomes.

## Future dataset requirements
Any future public pattern catalogue must contain only non-identifying aggregate rules, with a documented source, author or organization, retrieval date, licence, and transformation steps. It must not contain user IDs or individual-level records.
