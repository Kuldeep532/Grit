# Offline Assistant Datasets

This folder is the planned home for reviewed, licensed datasets used by the Nexus Life offline assistant.

## Current review: medical Q&A collection

The uploaded archive contains 16 files. Ten files contain Question/Answer records. A row-by-row comparison of the Q&A pairs found that every record in the nine smaller Q&A files is also present in `MedicalQuestionAnswering.csv`. The master file contains 16,406 records with no empty Question or Answer fields.

To avoid duplicate knowledge and repeated answers, use the master collection only:

```text
datasets/
└── medical/
    ├── README.md
    ├── medical_qa_part_01.csv
    ├── medical_qa_part_02.csv
    └── medical_qa_part_03.csv
```

The three CSV parts are a planned split of the 22.7 MB source file. Each part must remain below the app's 10 MB per-file import limit. Keep the original columns: `Question`, `Answer`, `topic`, and `split`. The app can match `Question` and `Answer`; `topic` can help matching.

**Upload status:** The documentation and structure are recorded here. The large CSV data files have not yet been committed.

## Other files in the archive

These six files are not Q&A knowledge files:

- `Lifestyle_Habit_Dataset.csv`
- `daily_logs.csv`
- `weekly_summaries.csv`
- `Daily_Habit_Tracker.csv`
- `users.csv`
- `interventions.csv`

They contain user-linked activity, lifestyle, sleep, stress, mood, or health measurements. They may be useful for a separately designed, carefully reviewed statistical feature, but they should not be mixed into the assistant's factual Q&A library or turned directly into health recommendations. Do not publish raw user-level records in the public repository unless their synthetic/de-identified status and redistribution rights are independently confirmed.

## Source and attribution

The Q&A collection matches the MedQuAD medical question-answer corpus. The original MedQuAD repository states that it is licensed under **Creative Commons Attribution 4.0 International (CC BY 4.0)**.

- Original project: https://github.com/abachaa/MedQuAD
- License: https://creativecommons.org/licenses/by/4.0/
- Paper: Asma Ben Abacha and Dina Demner-Fushman, “A Question-Entailment Approach to Question Answering,” BMC Bioinformatics, 2019, 20:511.
- Dataset use must retain attribution, link to the license, and indicate that the data was split or otherwise modified for this app.
- The original authors and source institutions do not endorse Nexus Life.
- License metadata can differ between mirrors or repackaged copies. Retain the licence file and attribution that came with the exact downloaded copy; do not infer a mirror's licence from the upstream project's licence alone.

## Format for future datasets

Prefer CSV or JSONL with at least:
- `question`
- `answer`

Recommended optional fields:
- `keywords`
- `topic` or `category`
- `language`
- `source`
- `source_url`

For every dataset, add its name, source URL, author/organization, license name and URL, language, date retrieved, and any transformations made. Keep each imported file below 10 MB and the complete scan below the app's 50 MB scan limit.

## Important limitation

This collection is English medical reference Q&A. It does not by itself provide Hindi answers, general everyday-life coverage, or ChatGPT-style reasoning. The offline assistant currently uses local question matching and answer formatting; it does not create new medical facts. Medical information should be presented as general education, not diagnosis or treatment advice.
