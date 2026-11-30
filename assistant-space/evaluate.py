"""Small benchmark runner for Nexus Assistant.

Run this in a separate Python environment with a working CUDA device.
It is not run during normal app requests.
"""
import argparse
import re
import string

from datasets import load_dataset
from app import generate_answer


def normalize(text: str) -> str:
    text = text.lower()
    text = "".join(ch for ch in text if ch not in string.punctuation)
    text = re.sub(r"\b(a|an|the)\b", " ", text)
    return " ".join(text.split())


def exact_match(prediction: str, reference: str) -> float:
    return float(normalize(prediction) == normalize(reference))


def token_f1(prediction: str, reference: str) -> float:
    predicted = normalize(prediction).split()
    expected = normalize(reference).split()
    if not predicted or not expected:
        return float(predicted == expected)
    common = {}
    for token in predicted:
        common[token] = common.get(token, 0) + 1
    overlap = 0
    for token in expected:
        if common.get(token, 0):
            overlap += 1
            common[token] -= 1
    if overlap == 0:
        return 0.0
    precision = overlap / len(predicted)
    recall = overlap / len(expected)
    return 2 * precision * recall / (precision + recall)


def run_text_qa(name, dataset, question_field, answer_field, context_field=None, limit=20):
    em_scores, f1_scores = [], []
    for row in dataset.select(range(min(limit, len(dataset)))):
        question = row[question_field]
        context = row[context_field] if context_field else ""
        prompt = f"Answer the question briefly.\nContext: {context}\nQuestion: {question}" if context else question
        prediction = generate_answer(prompt)
        references = row[answer_field]
        if isinstance(references, dict):
            references = references.get("text", [])
        if isinstance(references, str):
            references = [references]
        references = [value for value in references if value]
        if not references:
            references = [""]
        em_scores.append(max(exact_match(prediction, value) for value in references))
        f1_scores.append(max(token_f1(prediction, value) for value in references))
    print(f"{name}: Exact Match={sum(em_scores)/len(em_scores):.3f}, Token F1={sum(f1_scores)/len(f1_scores):.3f}, samples={len(em_scores)}")


def run_arc(limit=20):
    dataset = load_dataset("ai4bharat/ai2_arc-hi", "ARC-Challenge", split="validation")
    correct = 0
    count = min(limit, len(dataset))
    for row in dataset.select(range(count)):
        labels = row["choices"]["label"]
        texts = row["choices"]["text"]
        options = "\n".join(f"{label}. {text}" for label, text in zip(labels, texts))
        prompt = (
            "Choose the correct option. Reply with only its letter.\n"
            f"Question: {row['question']}\n{options}"
        )
        prediction = generate_answer(prompt).strip().upper()
        correct += int(row["answerKey"].upper() in prediction[:8])
    print(f"AI2 ARC Hindi: Accuracy={correct/count:.3f}, samples={count}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--samples", type=int, default=20)
    parser.add_argument("--include-indicquest", action="store_true")
    args = parser.parse_args()

    xquad = load_dataset("google/xquad", "xquad.hi", split="validation")
    run_text_qa("XQuAD Hindi", xquad, "question", "answers", "context", args.samples)

    squad = load_dataset("rajpurkar/squad_v2", split="validation")
    run_text_qa("SQuAD 2.0 English", squad, "question", "answers", "context", args.samples)

    run_arc(args.samples)

    if args.include_indicquest:
        indicquest = load_dataset(
            "l3cube-pune/IndicQuest-v2",
            data_files="hindi.csv",
            split="train",
        )
        run_text_qa("IndicQuest v2 Hindi", indicquest, "question", "answer", limit=args.samples)


if __name__ == "__main__":
    main()
