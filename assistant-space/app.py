import gradio as gr
import spaces
import torch
from transformers import AutoModelForCausalLM, AutoTokenizer

MODEL_ID = "Qwen/Qwen3-0.6B"
SYSTEM_PROMPT = (
    "You are Nexus Assistant, a careful and helpful assistant. "
    "Answer in the same language as the user: Hindi or English. "
    "Use clear, simple language and structured paragraphs. "
    "If you are unsure, say so instead of inventing facts. "
    "For medical, legal, financial, or time-sensitive topics, explain limits "
    "and recommend checking a qualified professional or official source. "
    "Do not claim to have browsed the internet or checked live information."
)

# ZeroGPU provides a CUDA-compatible environment at module startup.
tokenizer = AutoTokenizer.from_pretrained(MODEL_ID)
model = AutoModelForCausalLM.from_pretrained(
    MODEL_ID,
    torch_dtype=torch.float16,
    device_map="cuda",
)
model.eval()


def generate_answer(question: str) -> str:
    cleaned = (question or "").strip()
    if not cleaned:
        return "Please enter a question."

    messages = [
        {"role": "system", "content": SYSTEM_PROMPT},
        {"role": "user", "content": cleaned[:4000]},
    ]
    prompt = tokenizer.apply_chat_template(
        messages,
        tokenize=False,
        add_generation_prompt=True,
        enable_thinking=False,
    )
    inputs = tokenizer(prompt, return_tensors="pt").to(model.device)

    with torch.inference_mode():
        output = model.generate(
            **inputs,
            max_new_tokens=240,
            do_sample=True,
            temperature=0.6,
            top_p=0.8,
            top_k=20,
            repetition_penalty=1.08,
        )

    new_tokens = output[0][inputs["input_ids"].shape[-1]:]
    answer = tokenizer.decode(new_tokens, skip_special_tokens=True).strip()
    if "<think>" in answer:
        answer = answer.split("</think>")[-1].strip()
    return answer or "I could not prepare a reliable answer. Please try asking in a different way."


@spaces.GPU(duration=45)
def chat(question: str) -> str:
    return generate_answer(question)


demo = gr.Interface(
    fn=chat,
    inputs=gr.Textbox(
        label="Question",
        placeholder="Ask in Hindi or English",
        lines=3,
        max_lines=6,
    ),
    outputs=gr.Textbox(label="Answer", lines=8),
    title="Nexus Life Assistant",
    description="A small Hindi and English assistant. Answers may be incorrect; verify important information.",
    api_name="chat",
)

if __name__ == "__main__":
    demo.launch()
