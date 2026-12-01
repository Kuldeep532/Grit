# Nexus Life Offline Solution Assistant

The Assistant is designed for practical, everyday questions in Hindi and English. On first use, Nexus Life copies a built-in starter collection of 33 curated bilingual question-and-answer entries and the available MedQuAD medical reference part into the local knowledge folder. It then searches those entries together with any files you add. Only `medical_qa_part_02.csv` is currently available; the other planned parts are not included. It does not send prompts to Gemini, Supabase AI functions, or a remote AI model. This is a local retrieval and response-formatting engine, not a large language model. The latest 80 chat messages are saved in the app's private on-device storage so the conversation can continue after reopening the app. Clearing the conversation deletes this local history. It is not uploaded.

## Where files are stored

Nexus Life creates a folder named:

`NexusLife/KnowledgeBase`

The exact location is shown inside the Assistant. The built-in starter collection and the available medical reference file are added automatically on first use. Use **Add dataset files** to select one or more additional files from the phone. The app copies them into this folder. You do not need to rename them. You can also add files to the folder with a file manager when the folder is accessible.

The Assistant scans the folder when it opens and whenever **Scan files again** is selected. Files in subfolders are scanned too. Newly added files are available after you scan again or reopen the Assistant.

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
- Optional citations: `source` and `source_url`. Only HTTP or HTTPS source links are displayed as clickable references.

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

1. The question is matched against question, Hindi question, keyword and topic fields in the local files.
2. A weighted word and concept matcher compares English and Hindi terms, including a small curated synonym map, to select the closest record. This improves paraphrase matching but is still retrieval, not human-level language understanding.
3. If a Hindi answer is supplied in the dataset, it is used for a Hindi question. The Assistant does not pretend to translate answers that exist only in English.
4. A small Hindi or English response template may add a brief introduction and next-step reminder. It does not invent new factual claims.
5. A readability check rejects empty, unusually short, excessively long, or symbol-heavy output.

If there is no close match, the Assistant says that it could not find a reliable local answer instead of guessing. For a follow-up question, it also tries the previous user question as context. Add useful Hindi and English keywords to improve matching.

## Personal habit insights

Personal questions about your habits, routine, consistency, streaks, tracked sleep habits and daily progress can use the habit records already saved in Nexus Life. The Assistant reads the app's own local habit analytics and reports overall consistency, each habit's consistency, current/best streak, most frequently recorded weekdays, the reminder time already selected in the tracker, and weekly progress for measurable targets. This is based on the user's own tracker records, not on the public sample CSV files. No raw habit tracker data is uploaded or bundled as a public training dataset. A sleep-related insight is only available when the user has actually tracked a relevant habit; the Assistant does not infer sleep quality from unrelated records. The tracker stores scheduled reminder times and completion dates, not the actual time of completion, so the Assistant does not claim to discover a better time-of-day reminder from data it does not have.

The Assistant screen includes a built-in offline reminder immediately. When internet access is available, the app may fetch the daily quote from the free ZenQuotes endpoint and cache it on the device for that day. The free API requires visible attribution and has a default limit of five requests per 30 seconds; Nexus Life makes at most one daily request and displays a source link. If the request fails, the offline reminder remains available. See [ZenQuotes API documentation](https://docs.zenquotes.io/zenquotes-documentation/).


## Optional factual reference lookup

Local knowledge is always checked first. If there is no reliable local answer, the Assistant may look up a narrowly defined factual question such as "What is photosynthesis?" or "Who is Aryabhata?" through Wikipedia. Personal and habit questions are excluded, and common medical or sensitive terms are filtered out of this lookup. The feature requires internet access and sends only the eligible factual question to Wikimedia. The answer is a short article summary, not a newly reasoned response, and it includes a link to the source article. If the lookup fails or no suitable article is found, the Assistant says it could not find a reliable answer.

The implementation uses Wikimedia's public search endpoint and page-summary REST endpoint. Wikipedia content is reused under the applicable article licence; users can open the linked source to read the article and its full attribution details. See [Wikimedia REST API documentation](https://www.mediawiki.org/wiki/Wikimedia_REST_API/en) and [API reuse policy](https://www.mediawiki.org/wiki/API:REST_API/Policies).

## What this assistant is not

This feature is not a locally trained neural language model and does not generate unlimited original knowledge. It combines local retrieval, carefully written answer records, a small bilingual concept map, personal habit analytics and optional factual source lookup. It should say when it does not know. Do not use it as a substitute for professional medical, legal or financial advice.

## Important dataset guidance

A lifestyle survey or activity log may contain columns such as sleep hours, steps, stress scores, or exercise minutes. That can be useful for statistical analysis, but it is not automatically a question-and-answer dataset. Such a file will be skipped unless it contains supported question and answer fields.

Do not turn correlations in a survey into medical advice or guaranteed outcomes. Any health, legal, or financial guidance must be reviewed and written as safe, general information before being added to the knowledge files. Keep the original dataset licence and attribution with the dataset.
