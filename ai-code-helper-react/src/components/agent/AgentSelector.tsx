import { useEffect, useState } from 'react';
import { Bot, Code2, Briefcase, Search, Sparkles, Plus } from 'lucide-react';
import type { AgentType, SkillConfig } from '../../api/chat';
import { fetchSkills } from '../../api/chat';

interface Props {
  current: AgentType;
  onChange: (agent: AgentType) => void;
  onManageSkills?: () => void;
}

const builtInAgents: { key: AgentType; label: string; desc: string; icon: typeof Bot; color: string }[] = [
  { key: 'auto', label: '全能模式', desc: '自动路由到最合适的 Agent', icon: Sparkles, color: '#6366f1' },
  { key: 'coding', label: '编程导师', desc: '学编程·跑代码·查项目', icon: Code2, color: '#3b82f6' },
  { key: 'interview', label: '面试教练', desc: '面试题·简历优化·求职', icon: Briefcase, color: '#8b5cf6' },
  { key: 'research', label: '研究员', desc: 'GitHub·文档·网络搜索', icon: Search, color: '#10b981' },
];

export default function AgentSelector({ current, onChange, onManageSkills }: Props) {
  const [skills, setSkills] = useState<SkillConfig[]>([]);

  useEffect(() => {
    fetchSkills()
      .then(setSkills)
      .catch(() => { /* silently ignore — user may not be logged in */ });
  }, []);

  const isCurrentSkill = (skillId: number) => current === `skill:${skillId}`;

  return (
    <div>
      <h3 style={{ fontSize: 13, fontWeight: 600, color: 'var(--text-secondary)', marginBottom: 8, textTransform: 'uppercase', letterSpacing: 0.5 }}>
        系统预置
      </h3>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 4, marginBottom: 16 }}>
        {builtInAgents.map((a) => {
          const Icon = a.icon;
          const active = current === a.key;
          return (
            <button
              key={a.key}
              onClick={() => onChange(a.key)}
              style={{
                display: 'flex', alignItems: 'center', gap: 10, padding: '10px 12px',
                borderRadius: 8, border: active ? `2px solid ${a.color}` : '1px solid transparent',
                background: active ? `${a.color}10` : 'transparent',
                cursor: 'pointer', textAlign: 'left',
                transition: 'all 0.15s',
              }}
            >
              <Icon size={20} color={a.color} />
              <div className="agent-text">
                <div className="agent-label">{a.label}</div>
                <div className="agent-desc">{a.desc}</div>
              </div>
            </button>
          );
        })}
      </div>

      {skills.length > 0 ? (
        <>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 8 }}>
            <h3 style={{ fontSize: 13, fontWeight: 600, color: 'var(--text-secondary)', textTransform: 'uppercase', letterSpacing: 0.5 }}>
              我的技能
            </h3>
            {onManageSkills && (
              <button
                onClick={onManageSkills}
                style={{
                  display: 'flex', alignItems: 'center', gap: 4, padding: '2px 8px',
                  fontSize: 12, color: 'var(--primary)', border: '1px solid var(--border)',
                  borderRadius: 6, background: 'transparent', cursor: 'pointer',
                }}
              >
                <Plus size={14} /> 管理
              </button>
            )}
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
            {skills.map((s) => {
              const active = isCurrentSkill(s.id!);
              const color = '#8b5cf6';
              return (
                <button
                  key={s.id}
                  onClick={() => onChange(`skill:${s.id}`)}
                  style={{
                    display: 'flex', alignItems: 'center', gap: 10, padding: '10px 12px',
                    borderRadius: 8, border: active ? `2px solid ${color}` : '1px solid transparent',
                    background: active ? `${color}10` : 'transparent',
                    cursor: 'pointer', textAlign: 'left',
                    transition: 'all 0.15s',
                  }}
                >
                  <Bot size={20} color={color} />
                  <div className="agent-text">
                    <div className="agent-label">{s.name}</div>
                    <div className="agent-desc">{s.description || '自定义技能'}</div>
                  </div>
                </button>
              );
            })}
          </div>
        </>
      ) : (
        onManageSkills && (
          <button
            onClick={onManageSkills}
            style={{
              display: 'flex', alignItems: 'center', gap: 6, width: '100%', padding: '10px 12px',
              borderRadius: 8, border: '1px dashed var(--border)', background: 'transparent',
              cursor: 'pointer', color: 'var(--text-secondary)', fontSize: 13,
            }}
          >
            <Plus size={16} /> 创建自定义技能
          </button>
        )
      )}
    </div>
  );
}
