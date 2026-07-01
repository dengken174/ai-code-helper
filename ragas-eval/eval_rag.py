"""RAG 评估脚本 — 基于 RAGAS 指标逻辑，用 DeepSeek API 作为评判 LLM

用法:
    python eval_rag.py               # 跑全部测试
    python eval_rag.py --sample 2    # 采样跑 2 题
"""

import json
import sys
import os
import time
import httpx
from openai import OpenAI

# ─── 配置 ───────────────────────────────────────────────────
JAVA_API_BASE = "http://localhost:8081/api/admin/rag/eval"
DEEPSEEK_API_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
DEEPSEEK_BASE_URL = "https://api.deepseek.com/v1"
DEEPSEEK_MODEL = "deepseek-chat"
TEST_FILE = os.path.join(os.path.dirname(__file__), "test_questions.json")

client = OpenAI(api_key=DEEPSEEK_API_KEY, base_url=DEEPSEEK_BASE_URL)


def llm_judge(prompt: str) -> str:
    """调用 DeepSeek 作为评判 LLM"""
    resp = client.chat.completions.create(
        model=DEEPSEEK_MODEL,
        messages=[{"role": "user", "content": prompt}],
        temperature=0,
        max_tokens=500,
    )
    return resp.choices[0].message.content.strip()


def fetch_from_java(question: str, agent_type: str) -> dict:
    """调用后端 RAG eval 端点，拿到 contexts 和 answer"""
    params = {"question": question, "agentType": agent_type}
    resp = httpx.get(JAVA_API_BASE + "/query", params=params, timeout=120.0)
    resp.raise_for_status()
    return resp.json()


# ─── 指标 1: Context Precision ──────────────────────────────

def context_precision(question: str, contexts: list[str]) -> float:
    """判断检索到的每个 context 是否与问题相关，返回相关比例"""
    if not contexts:
        return 0.0
    scores = []
    for ctx in contexts:
        prompt = f"""判断以下文本是否与问题相关。只回答 YES 或 NO。

问题: {question}
文本: {ctx[:1000]}

相关吗？"""
        answer = llm_judge(prompt).upper()
        scores.append(1.0 if "YES" in answer else 0.0)
    return sum(scores) / len(scores)


# ─── 指标 2: Context Recall ─────────────────────────────────

def context_recall(question: str, contexts: list[str], ground_truth: str) -> float:
    """判断 ground truth 中的信息是否能从 contexts 中得出"""
    if not contexts:
        return 0.0
    ctx_text = "\n---\n".join(c[:800] for c in contexts)
    prompt = f"""判断参考答案中的每条关键信息，是否能在给定上下文中找到或推断出来。
以 0.0 到 1.0 的分数回答（0.0=完全找不到, 0.5=部分能找到, 1.0=全部能找到）。
只回答一个浮点数。

问题: {question}
上下文:
{ctx_text}

参考答案: {ground_truth[:1000]}

分数:"""
    try:
        return float(llm_judge(prompt))
    except ValueError:
        return 0.0


# ─── 指标 3: Faithfulness ───────────────────────────────────

def faithfulness(answer: str, contexts: list[str]) -> float:
    """提取回答中的事实主张，逐一验证是否被 contexts 支撑"""
    if not contexts or not answer:
        return 0.0

    # Step 1: 提取主张
    ctx_text = "\n---\n".join(c[:800] for c in contexts)
    claims_prompt = f"""从以下回答中提取所有事实性主张。每个主张一行，用"|"分隔。
只列出可以在上下文中验证的事实主张，不要包含主观评论或客套用语。

回答: {answer[:1500]}

主张（每行一个）:"""
    claims_text = llm_judge(claims_prompt)
    claims = [c.strip() for c in claims_text.split("\n") if c.strip() and "|" not in c]
    # Fallback: 按行分割
    if not claims:
        claims = [c.strip() for c in claims_text.replace("|", "\n").split("\n") if len(c.strip()) > 10]
    if not claims:
        return 1.0  # 没有可验证的主张，默认忠实

    # Step 2: 逐一验证
    verdicts = []
    for claim in claims[:5]:  # 最多验证5个主张
        verify_prompt = f"""根据给定上下文，判断以下主张是否成立。只回答 YES 或 NO。

上下文:
{ctx_text[:1500]}

主张: {claim}

该主张是否可以从上下文中推断出来？"""
        verdict = llm_judge(verify_prompt).upper()
        verdicts.append(1.0 if "YES" in verdict else 0.0)

    return sum(verdicts) / len(verdicts)


# ─── 指标 4: Answer Relevancy ───────────────────────────────

def answer_relevancy(question: str, answer: str) -> float:
    """判断回答是否切题、完整回答了问题"""
    prompt = f"""判断以下回答对问题的切题程度和完整度。以 0.0 到 1.0 的分数回答。
0.0=完全不相关, 0.5=部分相关但不完整, 1.0=完全切题且完整。
只回答一个浮点数。

问题: {question}
回答: {answer[:1500]}

分数:"""
    try:
        return float(llm_judge(prompt))
    except ValueError:
        return 0.0


# ─── 主流程 ─────────────────────────────────────────────────

def evaluate_all(samples: list[dict]) -> dict:
    """对所有样本计算 4 个指标"""
    cp_scores, cr_scores, ff_scores, ar_scores = [], [], [], []

    for i, s in enumerate(samples):
        q = s["question"]
        ctxs = s["contexts"]
        ans = s["answer"]
        gt = s["ground_truth"]

        print(f"   [{i+1}/{len(samples)}] {q[:35]}...")
        cp = context_precision(q, ctxs)
        print(f"       Context Precision : {cp:.4f}")
        cr = context_recall(q, ctxs, gt)
        print(f"       Context Recall    : {cr:.4f}")
        ff = faithfulness(ans, ctxs)
        print(f"       Faithfulness      : {ff:.4f}")
        ar = answer_relevancy(q, ans)
        print(f"       Answer Relevancy  : {ar:.4f}")

        cp_scores.append(cp)
        cr_scores.append(cr)
        ff_scores.append(ff)
        ar_scores.append(ar)

    return {
        "context_precision": sum(cp_scores) / len(cp_scores),
        "context_recall": sum(cr_scores) / len(cr_scores),
        "faithfulness": sum(ff_scores) / len(ff_scores),
        "answer_relevancy": sum(ar_scores) / len(ar_scores),
    }


def print_report(scores: dict, samples: list[dict]):
    """打印评估报告"""
    print("\n" + "=" * 60)
    print("  RAG 评估报告 (RAGAS 指标 · DeepSeek 评判)")
    print("=" * 60)

    for metric_name, label in [
        ("context_precision", "Context Precision"),
        ("context_recall", "Context Recall"),
        ("faithfulness", "Faithfulness"),
        ("answer_relevancy", "Answer Relevancy"),
    ]:
        bar = "█" * int(scores[metric_name] * 20)
        print(f"  {label:<22s}: {scores[metric_name]:.4f}  {bar}")

    avg = sum(scores.values()) / len(scores)
    print("-" * 60)
    print(f"  {'平均分':<22s}: {avg:.4f}")
    print("=" * 60)
    print(f"\n评判 LLM: DeepSeek ({DEEPSEEK_MODEL})")
    print(f"题目数量: {len(samples)}")

    # 导出 JSON
    report_file = os.path.join(os.path.dirname(__file__), "eval_report.json")
    with open(report_file, "w", encoding="utf-8") as f:
        json.dump({
            "scores": {k: float(v) for k, v in scores.items()},
            "average": float(avg),
            "num_samples": len(samples),
            "judge_model": DEEPSEEK_MODEL,
        }, f, ensure_ascii=False, indent=2)
    print(f"\n报告已保存至: {report_file}")


def main():
    sample_count = None
    if len(sys.argv) > 2 and sys.argv[1] == "--sample":
        sample_count = int(sys.argv[2])

    with open(TEST_FILE, "r", encoding="utf-8") as f:
        questions = json.load(f)

    if sample_count:
        questions = questions[:sample_count]

    print(f"加载 {len(questions)} 道测试题，逐题调用后端 RAG...")

    samples = []
    for i, q in enumerate(questions):
        print(f"[{i+1}/{len(questions)}] {q['question'][:40]}...")
        try:
            result = fetch_from_java(q["question"], q.get("agent_type", "coding"))
            samples.append({
                "question": q["question"],
                "ground_truth": q["ground_truth"],
                "contexts": result.get("contexts", []),
                "answer": result.get("answer", ""),
            })
            print(f"   检索到 {len(result.get('contexts', []))} 条上下文")
        except Exception as e:
            print(f"   ❌ 后端请求失败: {e}")

    if not samples:
        print("没有成功的样本，退出。")
        sys.exit(1)

    print(f"\n开始 RAGAS 指标评估（DeepSeek 评判中，每题约需30-60秒）...")
    scores = evaluate_all(samples)
    print_report(scores, samples)


if __name__ == "__main__":
    main()
