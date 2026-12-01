# Nexus Life Offline Solution Assistant

The Assistant is designed for practical, everyday questions in Hindi and English. On first use, Nexus Life copies a built-in starter collection of 22 reviewed question-and-answer entries into the local knowledge folder. It then searches those entries together with any files you add. It does not send prompts to Gemini, Supabase AI functions, or another remote AI service. This is a local text-matching and response-formatting engine, not a large language model. The chat screen keeps the current conversation in memory while the app is open; it does not upload the messages.

## Where files are stored

Nexus Life creates a folder named:

`NexusLife/KnowledgeBase`

The exact location is shown inside the Assistant. The built-in starter collection is added automatically on first use. Use **Add dataset files** to select one or more additional files from the phone. The app copies them into this folder. You do not need to rename them. You can also add files to the folder with a file manager when the folder is accessible.

The Assistant scans the folder when it opens, when **Scan files again** is selected, and before each question. Files in subfolders are scanned too.

## Supported file contents

The file name and extension do not determine whether a file is accepted. The app checks its contents.

Supported formats:

- CSV with a question column and an answer column.
- JSON arrays or JSON objects containing question-and-answer records.
- JSON Lines, with one JSON object per line.
- ZIP archives containing supported files. The app extracts their contents into the knowledge folder.
- Plain text using labels such as `Q:` / `A:`, `Question:` / `Answer:`, or `प्रश्न:` / `उत्तर:`.

Common field names include:

- Question: `question`, `prompt`, `query`, `input`, `instruction`, `problem`.
- Answer: `answer`, `response`, `output`, `solution`, `advice`, `guidance`.
- Optional matching terms: `keywords`, `tags`, `topic`, or `category`.
- Optional Hindi fields: `question_hi` / `answer_hi`, or `hindi_question` / `hindi_answer`.

Example CSV:

```csv
question,answer,keywords
How can I build a daily routine?,Choose one small action and connect it to a regular time.,routine;habit
How can I improve focus?,Choose one task and remove one major distraction.,focus;concentration
```

Example JSON:

```json
[
  {
    "question": "How can I build a daily routine?",
    "answer": "Choose one small action and connect it to a regular time.",
    "keywords": "routine, habit"
  }
]
```

Excel workbooks, PDFs, images, and raw numeric tables without question-and-answer fields are not directly used by this first version. Individual files larger than 10 MB are skipped, ZIP extraction is limited to 50 MB per import, and the scanner reads up to 500 files and 50 MB of content per scan. These safety limits help prevent slowdowns on phones.

## How an answer is prepared

1. The question is matched against the question and keyword fields in the local files.
2. A simple word-overlap score selects the closest record. This is keyword matching, not semantic understanding.
3. A sentence-level Markov process selects a readable sequence from the matched answer. It only uses sentences already present in that answer.
4. Hindi or English phrasing templates change the presentation. The answer's factual content is not rewritten into new claims.
5. A readability check rejects empty, unusually short, excessively long, or symbol-heavy output.

If there is no close match, the Assistant says that it could not find a reliable local answer instead of guessing. For a follow-up question, it also tries the previous user question as context. Add useful Hindi and English keywords to improve matching.

## Personal habit insights

Questions about habits, routines, consistency, streaks, sleep routines, and daily progress can use the habit records already saved in Nexus Life. The Assistant reads the app's own local habit analytics and reports each habit's recorded consistency and current/best streak. This is based on the user's own tracker records, not on the public sample CSV files. No raw habit tracker data is uploaded or bundled as a public training dataset. A sleep-related insight is only available when the user has actually tracked a relevant habit; the Assistant does not infer sleep quality from unrelated records.

The welcome screen also includes a short, built-in offline motivational reminder. It does not currently fetch quotes from an online quote service.

## Important dataset guidance

A lifestyle survey or activity log may contain columns such as sleep hours, steps, stress scores, or exercise minutes. That can be useful for statistical analysis, but it is not automatically a question-and-answer dataset. Such a file will be skipped unless it contains supported question and answer fields.

Do not turn correlations in a survey into medical advice or guaranteed outcomes. Any health, legal, or financial guidance must be reviewed and written as safe, general information before being added to the knowledge files. Keep the original dataset licence and attribution with the dataset.
