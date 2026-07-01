import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Pencil, Trash2, Plus, ArrowLeft } from 'lucide-react';
import type { SkillConfig } from '../api/chat';
import { fetchSkills, deleteSkill } from '../api/chat';

export default function SkillManager() {
  const [skills, setSkills] = useState<SkillConfig[]>([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  const load = () => {
    setLoading(true);
    fetchSkills()
      .then(setSkills)
      .catch(() => {})
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  const handleDelete = async (id: number, name: string) => {
    if (!confirm(`确定删除 "${name}" 吗？关联的知识库文档也会被删除。`)) return;
    await deleteSkill(id);
    load();
  };

  return (
    <div style={{ maxWidth: 800, margin: '0 auto', padding: 24 }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 24 }}>
        <button onClick={() => navigate('/')} style={{ background: 'none', border: 'none', cursor: 'pointer', color: 'var(--text-secondary)' }}>
          <ArrowLeft size={20} />
        </button>
        <h2 style={{ flex: 1, fontSize: 20, fontWeight: 600 }}>我的技能</h2>
        <button
          onClick={() => navigate('/skills/new')}
          style={{
            display: 'flex', alignItems: 'center', gap: 6, padding: '8px 16px',
            background: 'var(--primary)', color: '#fff', border: 'none',
            borderRadius: 8, cursor: 'pointer', fontSize: 14, fontWeight: 500,
          }}
        >
          <Plus size={16} /> 创建技能
        </button>
      </div>

      {loading ? (
        <div style={{ textAlign: 'center', padding: 48, color: 'var(--text-secondary)' }}>加载中...</div>
      ) : skills.length === 0 ? (
        <div style={{ textAlign: 'center', padding: 48 }}>
          <p style={{ color: 'var(--text-secondary)', marginBottom: 16 }}>还没有创建任何技能</p>
          <button onClick={() => navigate('/skills/new')} style={{ padding: '8px 20px', background: 'var(--primary)', color: '#fff', border: 'none', borderRadius: 8, cursor: 'pointer' }}>
            创建第一个技能
          </button>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          {skills.map((s) => (
            <div key={s.id} style={{
              display: 'flex', alignItems: 'center', padding: '12px 16px',
              background: 'var(--surface)', borderRadius: 8, border: '1px solid var(--border)',
            }}>
              <div style={{ flex: 1 }}>
                <div style={{ fontWeight: 600, marginBottom: 2 }}>{s.name}</div>
                <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>{s.description || '无描述'}</div>
                <div style={{ fontSize: 11, color: 'var(--text-secondary)', marginTop: 4 }}>
                  tools: {(s.enabledTools as unknown as string[] || []).join(', ') || 'none'} · ReAct x{s.maxReactLoops || 5}
                </div>
              </div>
              <button
                onClick={() => navigate(`/skills/${s.id}/docs`)}
                style={{ padding: '4px 10px', fontSize: 12, border: '1px solid var(--border)', borderRadius: 6, background: 'transparent', cursor: 'pointer', marginRight: 8 }}
              >
                知识库
              </button>
              <button
                onClick={() => navigate(`/skills/${s.id}/edit`)}
                style={{ padding: 6, border: 'none', background: 'transparent', cursor: 'pointer', color: 'var(--text-secondary)', marginRight: 4 }}
              >
                <Pencil size={16} />
              </button>
              <button
                onClick={() => handleDelete(s.id!, s.name)}
                style={{ padding: 6, border: 'none', background: 'transparent', cursor: 'pointer', color: '#ef4444' }}
              >
                <Trash2 size={16} />
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
