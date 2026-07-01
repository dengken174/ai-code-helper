const BASE = '/api';

export interface ReActEvent {
  type: 'thought' | 'action' | 'observation' | 'answer' | 'error';
  content?: string;
  toolName?: string;
  toolInput?: string;
  toolOutput?: string;
}

export type AgentType = 'auto' | 'coding' | 'interview' | 'research' | string;

// ======================== SSE Chat ========================

export function createChatStream(
  memoryId: number,
  message: string,
  agent: AgentType,
  onEvent: (event: ReActEvent) => void,
  onError: (err: string) => void,
  onDone: () => void
): EventSource {
  const params = new URLSearchParams({ memoryId: String(memoryId), message, agent });
  const url = `${BASE}/ai/chat?${params}`;
  const es = new EventSource(url);
  let hasReceivedAnswer = false;

  es.addEventListener('action', (e) => onEvent({ type: 'action', ...JSON.parse(e.data) }));
  es.addEventListener('observation', (e) => onEvent({ type: 'observation', ...JSON.parse(e.data) }));
  es.addEventListener('answer', (e) => {
    hasReceivedAnswer = true;
    onEvent({ type: 'answer', ...JSON.parse(e.data) });
  });
  es.addEventListener('error', (e) => {
    if (e.data) {
      try {
        const parsed = JSON.parse(e.data);
        onEvent({ type: 'error', ...parsed });
        es.close();
        onDone();
        return;
      } catch { /* not valid JSON — let onerror handle it */ }
    }
  });
  es.onerror = () => {
    es.close();
    if (hasReceivedAnswer) {
      onDone();
    } else {
      onError('SSE connection failed');
      onDone();
    }
  };
  return es;
}

// ======================== Skill ========================

export interface SkillConfig {
  id?: number;
  userId?: number;
  name: string;
  description: string;
  icon: string;
  systemPrompt: string;
  enabledTools: string[];
  temperature: number;
  maxTokens: number;
  maxReactLoops: number;
  ragMaxResults: number;
  ragMinScore: number;
  isEnabled: number;
  createTime?: string;
  updateTime?: string;
}

export interface RagDocument {
  id: number;
  title: string;
  content: string;
  agentType: string;
  sourceType: string;
  sourcePath?: string;
  segmentCount: number;
  embeddingStatus: number;
  createTime: string;
}

function authHeaders(): Record<string, string> {
  const token = localStorage.getItem('token');
  return token ? { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' } : { 'Content-Type': 'application/json' };
}

export async function fetchSkills(): Promise<SkillConfig[]> {
  const res = await fetch(`${BASE}/skill`, { headers: authHeaders() });
  if (!res.ok) throw new Error('Failed to fetch skills');
  return res.json();
}

export async function fetchSkill(id: number): Promise<SkillConfig> {
  const res = await fetch(`${BASE}/skill/${id}`, { headers: authHeaders() });
  if (!res.ok) throw new Error('Failed to fetch skill');
  return res.json();
}

export async function createSkill(cfg: SkillConfig): Promise<SkillConfig> {
  const res = await fetch(`${BASE}/skill`, {
    method: 'POST',
    headers: authHeaders(),
    body: JSON.stringify(cfg),
  });
  if (!res.ok) throw new Error('Failed to create skill');
  return res.json();
}

export async function updateSkill(id: number, cfg: SkillConfig): Promise<SkillConfig> {
  const res = await fetch(`${BASE}/skill/${id}`, {
    method: 'PUT',
    headers: authHeaders(),
    body: JSON.stringify(cfg),
  });
  if (!res.ok) throw new Error('Failed to update skill');
  return res.json();
}

export async function deleteSkill(id: number): Promise<void> {
  const res = await fetch(`${BASE}/skill/${id}`, { method: 'DELETE', headers: authHeaders() });
  if (!res.ok) throw new Error('Failed to delete skill');
}

export async function fetchSkillDocs(skillId: number): Promise<RagDocument[]> {
  const res = await fetch(`${BASE}/skill/${skillId}/docs`, { headers: authHeaders() });
  if (!res.ok) throw new Error('Failed to fetch docs');
  return res.json();
}

export async function addSkillDoc(skillId: number, title: string, content: string): Promise<RagDocument> {
  const form = new URLSearchParams();
  form.set('title', title);
  form.set('content', content);
  const res = await fetch(`${BASE}/skill/${skillId}/docs`, {
    method: 'POST',
    headers: { ...authHeaders(), 'Content-Type': 'application/x-www-form-urlencoded' },
    body: form.toString(),
  });
  if (!res.ok) throw new Error('Failed to add doc');
  return res.json();
}

export async function uploadSkillDoc(skillId: number, title: string, file: File): Promise<RagDocument> {
  const form = new FormData();
  form.set('title', title);
  form.set('file', file);
  const headers: Record<string, string> = {};
  const token = localStorage.getItem('token');
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${BASE}/skill/${skillId}/docs/upload`, {
    method: 'POST',
    headers,
    body: form,
  });
  if (!res.ok) throw new Error('Failed to upload doc');
  return res.json();
}

export async function deleteSkillDoc(skillId: number, docId: number): Promise<void> {
  const res = await fetch(`${BASE}/skill/${skillId}/docs/${docId}`, { method: 'DELETE', headers: authHeaders() });
  if (!res.ok) throw new Error('Failed to delete doc');
}

// ======================== Auth ========================

export interface AuthResult {
  code: number;
  message: string;
  data?: { token: string; isAdmin: boolean };
}

export async function login(username: string, password: string): Promise<AuthResult> {
  const form = new URLSearchParams();
  form.set('username', username);
  form.set('password', password);
  const res = await fetch(`${BASE}/user/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: form.toString(),
  });
  return res.json();
}

export async function register(username: string, password: string, nickname?: string): Promise<AuthResult> {
  const form = new URLSearchParams();
  form.set('username', username);
  form.set('password', password);
  if (nickname) form.set('nickname', nickname);
  const res = await fetch(`${BASE}/user/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: form.toString(),
  });
  return res.json();
}

export function getToken(): string | null {
  return localStorage.getItem('token');
}

export function isLoggedIn(): boolean {
  return !!localStorage.getItem('token');
}

export function logout(): void {
  localStorage.removeItem('token');
  fetch(`${BASE}/user/logout`, { method: 'POST' }).catch(() => {});
  window.location.href = '/';
}
