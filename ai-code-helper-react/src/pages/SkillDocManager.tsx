import { useEffect, useState, useRef } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Plus, Trash2, FileText } from 'lucide-react';
import type { RagDocument } from '../api/chat';
import { fetchSkillDocs, addSkillDoc, uploadSkillDoc, deleteSkillDoc } from '../api/chat';

export default function SkillDocManager() {
  const { skillId } = useParams<{ skillId: string }>();
  const sid = Number(skillId);
  const navigate = useNavigate();
  const [docs, setDocs] = useState<RagDocument[]>([]);
  const [loading, setLoading] = useState(true);
  const [showAdd, setShowAdd] = useState(false);
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [saving, setSaving] = useState(false);
  const fileRef = useRef<HTMLInputElement>(null);

  const load = () => {
    setLoading(true);
    fetchSkillDocs(sid).then(setDocs).catch(() => {}).finally(() => setLoading(false));
  };
  useEffect(() => { load(); }, [sid]);

  const handleAddText = async () => {
    if (!title.trim() || !content.trim()) return;
    setSaving(true);
    await addSkillDoc(sid, title, content);
    setTitle('');
    setContent('');
    setShowAdd(false);
    setSaving(false);
    load();
  };

  const handleUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setSaving(true);
    await uploadSkillDoc(sid, file.name.replace(/\.[^.]+$/, ''), file);
    setSaving(false);
    load();
  };

  const handleDelete = async (docId: number) => {
    if (!confirm('确定删除这篇文档吗？')) return;
    await deleteSkillDoc(sid, docId);
    load();
  };

  return (
    <div style={{ maxWidth: 800, margin: '0 auto', padding: 24 }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 24 }}>
        <button onClick={() => navigate('/skills')} style={{ background: 'none', border: 'none', cursor: 'pointer', color: 'var(--text-secondary)' }}>
          <ArrowLeft size={20} />
        </button>
        <h2 style={{ flex: 1, fontSize: 20, fontWeight: 600 }}>知识库管理</h2>
        <input ref={fileRef} type="file" accept=".txt,.md,.pdf" onChange={handleUpload} style={{ display: 'none' }} />
        <button
          onClick={() => fileRef.current?.click()}
          disabled={saving}
          style={{ padding: '6px 14px', fontSize: 13, border: '1px solid var(--border)', borderRadius: 6, background: 'transparent', cursor: 'pointer', marginRight: 8 }}
        >
          <FileText size={14} style={{ marginRight: 4, display: 'inline', verticalAlign: 'middle' }} />
          上传文件
        </button>
        <button
          onClick={() => setShowAdd(true)}
          style={{
            display: 'flex', alignItems: 'center', gap: 4, padding: '6px 14px',
            background: 'var(--primary)', color: '#fff', border: 'none',
            borderRadius: 6, cursor: 'pointer', fontSize: 13,
          }}
        >
          <Plus size={14} /> 添加文本
        </button>
      </div>

      {showAdd && (
        <div style={{ marginBottom: 20, padding: 16, background: 'var(--surface)', borderRadius: 8, border: '1px solid var(--border)' }}>
          <input
            value={title} onChange={(e) => setTitle(e.target.value)}
            placeholder="文档标题"
            style={{ width: '100%', padding: '8px 12px', borderRadius: 6, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--text)', fontSize: 14, marginBottom: 8 }}
          />
          <textarea
            value={content} onChange={(e) => setContent(e.target.value)}
            placeholder="粘贴或输入文档内容..."
            rows={8}
            style={{ width: '100%', padding: '12px', borderRadius: 6, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--text)', fontSize: 13, fontFamily: 'monospace', resize: 'vertical', marginBottom: 8 }}
          />
          <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
            <button onClick={() => { setShowAdd(false); setTitle(''); setContent(''); }} style={{ padding: '6px 16px', border: '1px solid var(--border)', borderRadius: 6, background: 'transparent', cursor: 'pointer' }}>取消</button>
            <button onClick={handleAddText} disabled={saving || !title.trim() || !content.trim()} style={{ padding: '6px 16px', background: 'var(--primary)', color: '#fff', border: 'none', borderRadius: 6, cursor: 'pointer' }}>添加</button>
          </div>
        </div>
      )}

      {loading ? (
        <div style={{ textAlign: 'center', padding: 48, color: 'var(--text-secondary)' }}>加载中...</div>
      ) : docs.length === 0 ? (
        <div style={{ textAlign: 'center', padding: 48, color: 'var(--text-secondary)' }}>
          知识库为空，上传文件或添加文本
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          {docs.map((d) => (
            <div key={d.id} style={{
              display: 'flex', alignItems: 'center', padding: '10px 14px',
              background: 'var(--surface)', borderRadius: 8, border: '1px solid var(--border)',
            }}>
              <div style={{ flex: 1 }}>
                <div style={{ fontWeight: 500, fontSize: 14 }}>{d.title}</div>
                <div style={{ fontSize: 11, color: 'var(--text-secondary)', marginTop: 2 }}>
                  {d.sourceType} · {d.embeddingStatus === 1 ? '已向量化' : '未向量化'} · {(d.content || '').length} 字
                </div>
              </div>
              <button onClick={() => handleDelete(d.id)} style={{ padding: 6, border: 'none', background: 'transparent', cursor: 'pointer', color: '#ef4444' }}>
                <Trash2 size={16} />
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
