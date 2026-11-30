---
title: Nexus Life Assistant
sdk: gradio
sdk_version: 6.15.1
app_file: app.py
python_version: "3.12"
short_description: Hindi and English assistant powered by Qwen3 0.6B
license: gpl-3.0
models:
  - Qwen/Qwen3-0.6B
---

# Nexus Life Assistant

A small Hindi and English text assistant for the Nexus Life Android app.

## Hosting

Create a **public Gradio Space** and select **ZeroGPU** hardware in the Space settings. A free personal Hugging Face account in good standing can host up to two ZeroGPU Spaces. Free signed-in visitors receive a small daily GPU quota; visitors who are not signed in receive an even smaller quota (currently about two minutes per day). Each person using the public Space consumes their own quota. This is only a prototype and low-usage option, not a guaranteed production service.

Do not select paid GPU hardware unless you have intentionally accepted its charges.

## Deploy from the Grit GitHub repository

1. Create a Hugging Face access token with write permission.
2. In the Grit GitHub repository, add a repository secret named `HF_TOKEN` with that token.
3. Run the manual GitHub Actions workflow named **Deploy Nexus Assistant Space**.
4. Enter a Space repository ID such as `your-huggingface-name/nexus-life-assistant`. The workflow creates a public Gradio Space, requests ZeroGPU hardware, and uploads these files.
5. If Hugging Face rejects ZeroGPU eligibility, do not switch to paid hardware. Stop and review the account's free ZeroGPU eligibility first.

The workflow is manual-only. It does not run on pushes.

## API

The public Gradio Space exposes an API endpoint. Open the Space's **Use via API** section to verify the endpoint name and current API format before connecting the Android app. The app must call the Space directly; never place a Hugging Face write token inside the Android app.

## Model

- Qwen3-0.6B
- Apache-2.0 model license
- 0.6 billion parameters
- Supports 100+ languages according to its model card

The model can still make mistakes. Do not rely on it for diagnosis, legal decisions, investment decisions, emergencies, or other high-impact advice.

## Evaluation datasets

The evaluation script uses:
- AI2 ARC Hindi: science multiple-choice questions.
- XQuAD Hindi: passage-based Hindi question answering.
- SQuAD 2.0: English passage-based QA, including questions with no supported answer.
- IndicQuest v2: India-specific Hindi factual QA benchmark. The dataset page currently does not clearly state a license; keep it evaluation-only and do not redistribute its files or bundle them into the app until its terms are confirmed.

These are evaluation benchmarks, not a replacement for model training and not a general-purpose factual knowledge base. Run evaluation separately from normal user requests.
