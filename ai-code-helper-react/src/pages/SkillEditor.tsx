import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Save } from 'lucide-react';
import type { SkillConfig } from '../api/chat';
import { fetchSkill, createSkill, updateSkill } from '../api/chat';

const AVAILABLE_TOOLS = [
  { key: 'runCode', label: '代码执行 (runCode)', desc: '在沙箱中运行 Java/Python/JS 代码' },
  { key: 'searchGitHubRepos', label: 'GitHub 搜索', desc: '搜索开源仓库' },
  { key: 'getRepoReadme', label: 'GitHub README', desc: '获取仓库 README 文档' },
  { key: 'interviewQuestionSearch', label: '面试题搜索', desc: '从面试鸭搜索面试题' },
  { key: 'webSearch', label: '网络搜索 (MCP)', desc: '通过智谱 BigModel 搜索网络' },
  { key: 'rag', label: '知识库 (RAG)', desc: '启用专属知识库检索增强' },
];

const defaultCfg: SkillConfig = {
  name: '',
  description: '',
  icon: 'Sparkles',
  systemPrompt: '',
  enabledTools: [],
  temperature: 0.7,
  maxTokens: 2048,
  maxReactLoops: 5,
  ragMaxResults: 5,
  ragMinScore: 0.5,
  isEnabled: 1,
};

export default function SkillEditor() {
  const { id } = useParams<{ id: string }>();
  const isEdit = !!id;
  const navigate = useNavigate();
  const [cfg, setCfg] = useState<SkillConfig>(defaultCfg);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (isEdit) {
      fetchSkill(Number(id)).then(setCfg).catch(() => navigate('/skills'));
    }
  }, [id, isEdit, navigate]);

  const toggleTool = (key: string) => {
    const tools = Array.isArray(cfg.enabledTools) ? [...cfg.enabledTools] : [];
    const idx = tools.indexOf(key);
    if (idx >= 0) tools.splice(idx, 1);
    else tools.push(key);
    setCfg({ ...cfg, enabledTools: tools });
  };

  const handleSave = async () => {
    if (!cfg.name.trim() || !cfg.systemPrompt.trim()) return;
    setSaving(true);
    setError('');
    try {
      if (isEdit) {
        await updateSkill(Number(id), cfg);
      } else {
        await createSkill(cfg);
      }
      navigate('/skills');
    } catch (e: any) {
      setError(e.message || '保存失败');
    } finally {
      setSaving(false);
    }
  };

  const update = (field: keyof SkillConfig, value: unknown) => setCfg({ ...cfg, [field]: value });

  return (
    <div style={{ maxWidth: 800, margin: '0 auto', padding: 24 }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 24 }}>
        <button onClick={() => navigate('/skills')} style={{ background: 'none', border: 'none', cursor: 'pointer', color: 'var(--text-secondary)' }}>
          <ArrowLeft size={20} />
        </button>
        <h2 style={{ flex: 1, fontSize: 20, fontWeight: 600 }}>{isEdit ? '编辑技能' : '创建技能'}</h2>
      </div>

      {error && (
        <div style={{ marginBottom: 16, padding: '10px 14px', borderRadius: 8, background: '#fef2f2', border: '1px solid #fecaca', color: '#dc2626', fontSize: 13 }}>
          {error}
        </div>
      )}

        <button
          onClick={handleSave}
          disabled={saving || !cfg.name.trim() || !cfg.systemPrompt.trim()}
          style={{
            display: 'flex', alignItems: 'center', gap: 6, padding: '8px 20px',
            background: (saving || !cfg.name.trim() || !cfg.systemPrompt.trim()) ? '#94a3b8' : 'var(--primary)',
            color: '#fff', border: 'none', borderRadius: 8, cursor: 'pointer', fontSize: 14, fontWeight: 500,
          }}
        >
          <Save size={16} /> {saving ? '保存中...' : '保存'}
        </button>

      {/* Basic Info */}
      <section style={{ marginBottom: 24 }}>
        <h3 style={{ fontSize: 14, fontWeight: 600, marginBottom: 12 }}>基本信息</h3>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div>
            <label style={{ fontSize: 13, fontWeight: 500, display: 'block', marginBottom: 4 }}>名称 *</label>
            <input
              value={cfg.name}
              onChange={(e) => update('name', e.target.value)}
              placeholder="如：MySQL 优化顾问"
              style={{ width: '100%', padding: '8px 12px', borderRadius: 6, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--text)', fontSize: 14 }}
            />
          </div>
          <div>
            <label style={{ fontSize: 13, fontWeight: 500, display: 'block', marginBottom: 4 }}>描述</label>
            <input
              value={cfg.description}
              onChange={(e) => update('description', e.target.value)}
              placeholder="简短说明这个技能的用途"
              style={{ width: '100%', padding: '8px 12px', borderRadius: 6, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--text)', fontSize: 14 }}
            />
          </div>
        </div>
      </section>

      {/* System Prompt */}
      <section style={{ marginBottom: 24 }}>
        <h3 style={{ fontSize: 14, fontWeight: 600, marginBottom: 12 }}>System Prompt *</h3>
        <textarea
          value={cfg.systemPrompt}
          onChange={(e) => update('systemPrompt', e.target.value)}
          placeholder={`你是一名专业的...\n你的职责：\n1. ...\n2. ...\n\n始终用中文回答，除非用户要求用英文。`}
          rows={10}
          style={{ width: '100%', padding: '12px', borderRadius: 6, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--text)', fontSize: 13, fontFamily: 'monospace', resize: 'vertical' }}
        />
      </section>

      {/* Tools */}
      <section style={{ marginBottom: 24 }}>
        <h3 style={{ fontSize: 14, fontWeight: 600, marginBottom: 12 }}>启用工具</h3>
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
          {AVAILABLE_TOOLS.map((t) => {
            const checked = Array.isArray(cfg.enabledTools) && cfg.enabledTools.includes(t.key);
            return (
              <label key={t.key} style={{
                display: 'flex', alignItems: 'flex-start', gap: 8, padding: '10px 12px',
                borderRadius: 8, border: checked ? '2px solid var(--primary)' : '1px solid var(--border)',
                background: checked ? 'var(--primary)10' : 'var(--surface)', cursor: 'pointer',
              }}>
                <input type="checkbox" checked={checked} onChange={() => toggleTool(t.key)} style={{ marginTop: 2 }} />
                <div>
                  <div style={{ fontSize: 13, fontWeight: 500 }}>{t.label}</div>
                  <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>{t.desc}</div>
                </div>
              </label>
            );
          })}
        </div>
      </section>

      {/* Parameters */}
      <section style={{ marginBottom: 24 }}>
        <h3 style={{ fontSize: 14, fontWeight: 600, marginBottom: 12 }}>参数设置</h3>
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 12 }}>
          {([
            { key: 'temperature' as const, label: 'Temperature', min: 0, max: 2, step: 0.1 },
            { key: 'maxTokens' as const, label: 'Max Tokens', min: 256, max: 8192, step: 256 },
            { key: 'maxReactLoops' as const, label: 'ReAct 深度', min: 1, max: 20, step: 1 },
            { key: 'ragMaxResults' as const, label: 'RAG 召回数', min: 1, max: 20, step: 1 },
            { key: 'ragMinScore' as const, label: 'RAG 阈值', min: 0, max: 1, step: 0.05 },
          ]).map(({ key, label, min, max, step }) => (
            <div key={key}>
              <label style={{ fontSize: 12, fontWeight: 500, display: 'block', marginBottom: 4 }}>
                {label}: {cfg[key]}
              </label>
              <input
                type="range"
                min={min} max={max} step={step}
                value={cfg[key]}
                onChange={(e) => update(key, parseFloat(e.target.value))}
                style={{ width: '100%' }}
              />
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
