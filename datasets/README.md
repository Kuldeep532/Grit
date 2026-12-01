# Nexus Life Offline Knowledge Base

This folder contains reviewed, licensed reference material for the offline assistant. Keep factual Q&A separate from habit-pattern data.

## Recommended initial release

### Medical Q&A (include all three parts)
- `medical/medical_qa_part_01.csv`
- `medical/medical_qa_part_02.csv`
- `medical/medical_qa_part_03.csv`

Together these are the split form of the 16,406-row `MedicalQuestionAnswering.csv` master dataset. The split parts are each below the app's 10 MB per-file import limit. Preserve the source columns and attribution. Do not upload the nine smaller duplicate Q&A files as well; their Question/Answer pairs were found to be subsets of the master.

### Sleep and habit patterns (prepare separately; do not publish raw user records yet)
Candidate files from the supplied archive:
- `Lifestyle_Habit_Dataset.csv`
- `daily_logs.csv`
- `weekly_summaries.csv`
- `Daily_Habit_Tracker.csv`
- `interventions.csv`

These were candidate inputs for a later reminder-pattern feature, not for answering general factual questions. Their raw user-level versions have been removed from the current public branch because their provenance, licence, and de-identification status were not established. Do not re-add them unless those checks are complete. Prefer aggregate, non-identifying pattern rules rather than shipping raw user-level logs.

Do not publish `users.csv`. It is not needed to learn general reminder patterns and may link records to people. Keep personal logs and user mappings private/on-device or in a properly secured private service.

## What this does and does not guarantee

The medical set contains 16,406 question-answer records, not answers to every possible question. It is a useful starting reference library, not a complete medical encyclopedia and not a general-purpose reasoning model. A safe assistant must detect low-confidence matches and say when it does not have a reliable answer rather than return an unrelated answer.

A 1,000-user target does not require 1,000 copies of the dataset. Each installation can download the same versioned knowledge files; users' personal logs should remain separate. Capacity depends on download hosting, update delivery, device storage, and the app's local search/indexing—not just the number of CSV rows.

## Upload status
Only `medical/medical_qa_part_02.csv` is currently in the repository. Part 02 is bundled into the Android app and copied into its local knowledge folder on first use. Parts 01 and 03 are not present, so the full 16,406-record collection is not yet installed. The original sleep/habit archive is not currently available as a readable local upload source in this session, so those raw files have not been uploaded either.
