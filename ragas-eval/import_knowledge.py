"""批量导入知识库文档到 RAG 系统

用法:
    python import_knowledge.py
    python import_knowledge.py --dry-run   # 仅预览不实际导入
"""

import json
import sys
import os
import httpx
import time

JAVA_API = "http://localhost:8081/api/admin/rag"
DATA_FILE = os.path.join(os.path.dirname(__file__), "knowledge_base.json")


def import_document(title: str, content: str, agent_type: str) -> bool:
    """导入单个文档: 1)创建 2)向量化"""
    # Step 1: 创建文档
    resp = httpx.post(
        f"{JAVA_API}/add",
        json={"title": title, "content": content, "agentType": agent_type},
        timeout=30.0,
    )
    if resp.status_code != 200:
        print(f"    [FAIL] API error: {resp.status_code}")
        return False

    data = resp.json()
    if data.get("code") != 200:
        print(f"    ❌ API 返回错误: {data}")
        return False

    # 从响应中获取文档 ID
    doc_id = None
    if isinstance(data.get("data"), dict):
        doc_id = data["data"].get("id")
    elif isinstance(data.get("data"), (int, str)):
        doc_id = data["data"]

    if not doc_id:
        # 尝试重新查询刚创建的文档
        resp2 = httpx.get(f"{JAVA_API}/page?page=1&size=1", timeout=10.0)
        if resp2.status_code == 200:
            page_data = resp2.json()
            if page_data.get("code") == 200:
                records = page_data.get("data", {}).get("records", [])
                if records:
                    doc_id = records[0].get("id")

    if not doc_id:
        print(f"    ⚠️  无法获取文档ID，跳过向量化")
        return True  # 文档已创建但未向量化

    # Step 2: 触发向量化
    resp3 = httpx.post(f"{JAVA_API}/embedding?id={doc_id}", timeout=60.0)
    if resp3.status_code != 200:
        print(f"    ⚠️  向量化触发失败: {resp3.text}")
        return False

    print(f"    [OK] 导入成功 (id={doc_id})")
    return True


def main():
    dry_run = "--dry-run" in sys.argv

    with open(DATA_FILE, "r", encoding="utf-8") as f:
        docs = json.load(f)

    print(f"{'[预览] ' if dry_run else ''}准备导入 {len(docs)} 篇文档\n")

    success = 0
    for i, doc in enumerate(docs):
        title = doc["title"]
        agent = doc.get("agentType", "coding")
        print(f"[{i+1}/{len(docs)}] [{agent}] {title}")

        if dry_run:
            print(f"    内容 {len(doc['content'])} 字符")
            continue

        if import_document(title, doc["content"], agent):
            success += 1
        time.sleep(1)  # 避免请求过快

    if not dry_run:
        print(f"\n导入完成: {success}/{len(docs)} 成功")
        # 验证 ES 数量
        for idx, label in [
            ("ai_code_helper_emb", "coding"),
            ("ai_code_helper_emb_interview", "interview"),
            ("ai_code_helper_emb_research", "research"),
        ]:
            try:
                resp = httpx.get(
                    f"http://192.168.88.132:9200/{idx}/_count", timeout=5.0
                )
                count = resp.json().get("count", "?")
                print(f"  ES {label}: {count} 条")
            except Exception:
                pass


if __name__ == "__main__":
    main()
