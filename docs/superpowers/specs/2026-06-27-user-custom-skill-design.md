# User Custom Skill — Design Spec

Date: 2026-06-27
Branch: `feature/user-custom-skill`

## Overview

Allow each user to create, configure, and use their own AI Skills — custom combinations of system prompt, tools, knowledge base, and runtime parameters. Skills appear alongside the 3 built-in Agents in the chat interface. AUTO routing considers user Skills before falling back to built-in Agents.

## Scope

- Private per-user Skills (each user sees only their own)
- Full configuration: system prompt + tool selection + knowledge base + runtime params
- Coexists with existing built-in Agents (coding/interview/research), AUTO routing extended
- Knowledge base: text paste + file upload, per-Skill isolated ES index

## Data Model

### t_skill_config

| Column | Type | Notes |
|--------|------|-------|
| id | BIGINT PK AUTO_INCREMENT | |
| user_id | BIGINT NOT NULL | FK to t_user.id |
| name | VARCHAR(64) NOT NULL | Display name |
| description | VARCHAR(256) | Short description shown in selector |
| icon | VARCHAR(32) | lucide-react icon name, default "Sparkles" |
| system_prompt | TEXT NOT NULL | Role + behavior instructions |
| enabled_tools | VARCHAR(512) | JSON array e.g. `["runCode","searchGitHubRepos"]` |
| temperature | DOUBLE DEFAULT 0.7 | 0.0–2.0 |
| max_tokens | INT DEFAULT 2048 | Max output tokens |
| max_react_loops | INT DEFAULT 5 | ReAct depth limit |
| rag_max_results | INT DEFAULT 5 | RAG retrieval count |
| rag_min_score | DOUBLE DEFAULT 0.5 | RAG similarity threshold |
| is_enabled | TINYINT DEFAULT 1 | 0=disabled 1=enabled |
| create_time | DATETIME | Auto-fill |
| update_time | DATETIME | Auto-fill |

### t_rag_document (reuse)

Existing table. The `agent_type` column currently stores "coding"/"interview"/"research". Extended to also store `skill:{skillId}` for Skill-owned documents.

### Available Tools

| Tool Key | @Tool Name | Class |
|----------|-----------|-------|
| runCode | runCode | CodeExecutionTool |
| searchGitHubRepos | searchGitHubRepos | GitHubSearchTool |
| getRepoReadme | getRepoReadme | GitHubSearchTool |
| interviewQuestionSearch | interviewQuestionSearch | InterviewQuestionTool |
| webSearch | (MCP) | McpToolProvider |

## Architecture

### Component Diagram

```
AiController (SSE endpoint)
  └─> AgentOrchestrator.execute(memoryId, message, agentType, userId)
        ├── resolveAgent()
        │     ├── agent=auto → skill keyword match → built-in keyword → LLM
        │     ├── agent=coding|interview|research → built-in (unchanged)
        │     └── agent=skill:{id} → SkillRegistry.get(id)
        │
        ├── SkillRegistry (new)
        │     ├── ConcurrentHashMap<Long, AgentService> cache
        │     ├── ConcurrentHashMap<Long, SkillConfig> meta
        │     ├── buildAndCache(SkillConfig) → AiServices.builder()...build()
        │     ├── reload(id) / remove(id)
        │     └── @PostConstruct loadAllOnStartup()
        │
        ├── AgentServiceConfig (modified)
        │     ├── 3 built-in Agent @Beans (existing, refactored to use common builder)
        │     └── buildAgent(...) — shared builder method
        │
        └── RagConfig (modified)
              └── getOrCreateStore(indexName) — dynamic ES index per Skill

SkillService (new)
  ├── CRUD SkillConfig via SkillConfigMapper
  └── on save/update/delete → SkillRegistry.reload/remove

SkillController (new)
  ├── POST   /api/skill
  ├── PUT    /api/skill/{id}
  ├── DELETE /api/skill/{id}
  ├── GET    /api/skill
  ├── GET    /api/skill/{id}
  ├── POST   /api/skill/{id}/docs       (multipart file or text body)
  ├── DELETE /api/skill/{id}/docs/{docId}
  └── GET    /api/skill/{id}/docs
```

### Routing Logic

```
resolveAgent(requested, message, userId):
  1. If requested != AUTO → return requested (supports skill:{id} key)
  2. If userId present: iterate user's Skills, keyword-match against Skill name + description
  3. Built-in keyword match (existing arrays: interview/research/coding)
  4. LLM route via SupervisorPrompt (enhanced to include user Skill list in system message)
  5. Default → CODING_TUTOR
```

### SkillRegistry Lifecycle

- **Startup**: `@PostConstruct` loads all `is_enabled=1` rows, builds AgentService for each
- **Create/Update**: `SkillService` persists to DB, calls `registry.reload(id)` — evicts old entry, rebuilds
- **Delete**: `SkillService` deletes from DB + associated docs + ES index, calls `registry.remove(id)`
- **Cache safety**: ConcurrentHashMap.compute atomically replaces entries

### Tool Resolution

`enabled_tools` JSON is parsed at build time. Each tool name maps to a pre-instantiated singleton. Tool classes are shared across all Skills — no new instances per Skill.

## API Design

### Skill CRUD

```
POST /api/skill
  Auth: JWT required
  Body: { name, description?, icon?, systemPrompt, enabledTools[], temperature?, maxTokens?, maxReactLoops?, ragMaxResults?, ragMinScore? }
  Response: { id, ...full SkillConfig }

PUT /api/skill/{id}
  Auth: JWT, must own the skill
  Body: (same fields, all optional for partial update)
  Response: updated SkillConfig

DELETE /api/skill/{id}
  Auth: JWT, must own the skill
  Cascades: delete t_rag_document rows (agent_type=skill:{id}), drop ES index ai_code_helper_skill_{id}

GET /api/skill
  Auth: JWT
  Response: [SkillConfig, ...]  (current user's Skills only)

GET /api/skill/{id}
  Auth: JWT, must own
  Response: SkillConfig
```

### Document Management

```
POST /api/skill/{id}/docs
  Auth: JWT, must own the skill
  Content-Type: multipart/form-data (file) or application/json (text paste)
  Body: { title, content? } + file? (PDF/MD/TXT)
  Response: { docId, title, segmentCount, embeddingStatus }

DELETE /api/skill/{id}/docs/{docId}
  Response: 204

GET /api/skill/{id}/docs
  Response: [RagDocument, ...]
```

### SSE Chat (modified)

```
GET /api/ai/chat?memoryId=X&message=Y&agent=skill:123
  agent param now accepts "skill:{id}" in addition to existing values
  AUTO routing now considers user Skills (userId from JWT in SSE handshake)
```

## AgentType Changes

`AgentType` enum stays. A new static method parses `skill:{id}` prefix:

```java
// AgentOrchestrator.resolveAgent handles skill: prefix before AgentType.from()
if (requested.startsWith("skill:")) {
    Long skillId = Long.parseLong(requested.substring(6));
    AgentService service = skillRegistry.get(skillId);
    // execute directly, bypassing AgentType routing
}
```

Skill-routed execution bypasses AgentType entirely — orchestrator gets the AgentService directly from registry.

## Frontend Changes

### AgentSelector.tsx (modified)

- Existing 4 built-in agents remain as "系统预置" section
- New "我的技能" section below, populated from `GET /api/skill`
- Each Skill item: icon + name + description, clickable
- "skill:{id}" passed as agent param value

### New Routes

```
/skills              → SkillManager (list + delete)
/skills/new          → SkillEditor (create form)
/skills/:id/edit     → SkillEditor (edit form)
/skills/:id/docs     → SkillDocManager (document list + upload + paste)
```

### New Components

| Component | Purpose |
|-----------|---------|
| SkillManager | List user's Skills with create/edit/delete actions |
| SkillEditor | Form: name, description, icon picker, system prompt textarea, tool checkboxes, parameter sliders |
| SkillDocManager | Document list + upload zone + paste text dialog |
| IconPicker | Grid of lucide-react icon names to choose from |

### State (Zustand or React Query)

A `useSkills` hook fetches user's Skills and caches. AgentSelector consumes it.

## Error Handling

- **Build failure**: catch in `SkillRegistry.buildAndCache()`, log error, set skill `is_enabled=0` to prevent retry on next startup
- **ES unavailable**: `CustomEsEmbeddingStore.init()` logs warn, Skill operates without RAG
- **Invalid tool name in JSON**: log warn, skip unknown tool
- **Concurrent modification**: ConcurrentHashMap handles visibility; cache reload is atomic per skillId
- **Deleted skill in-flight**: orchestrator checks `registry.get(id) != null` before executing, returns error event if missing

## Migration

No DB migration needed — new tables only. Existing data and APIs unchanged. Backward compatible:

- Agent selector shows built-in agents exactly as before
- `agent=coding|interview|research|auto` works unchanged
- New `agent=skill:{id}` param is additive only

## DDL

```sql
CREATE TABLE t_skill_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(256),
    icon VARCHAR(32) DEFAULT 'Sparkles',
    system_prompt TEXT NOT NULL,
    enabled_tools VARCHAR(512) DEFAULT '[]',
    temperature DOUBLE DEFAULT 0.7,
    max_tokens INT DEFAULT 2048,
    max_react_loops INT DEFAULT 5,
    rag_max_results INT DEFAULT 5,
    rag_min_score DOUBLE DEFAULT 0.5,
    is_enabled TINYINT DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id)
);
```
