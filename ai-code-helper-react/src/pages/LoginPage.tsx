import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { login, register } from '../api/chat';

export default function LoginPage() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [nickname, setNickname] = useState('');
  const [isRegister, setIsRegister] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!username.trim() || !password.trim()) return;
    setLoading(true);
    setError('');
    try {
      const result = isRegister
        ? await register(username, password, nickname)
        : await login(username, password);
      if (result.code === 200 && result.data?.token) {
        localStorage.setItem('token', result.data.token);
        navigate('/skills');
      } else {
        setError(result.message || '操作失败');
      }
    } catch {
      setError('网络错误');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div style={{ maxWidth: 400, margin: '80px auto', padding: 32, background: 'var(--surface)', borderRadius: 12, border: '1px solid var(--border)' }}>
      <h2 style={{ textAlign: 'center', marginBottom: 24, fontSize: 20, fontWeight: 600 }}>
        {isRegister ? '注册' : '登录'}
      </h2>

      {error && (
        <div style={{ marginBottom: 16, padding: '8px 12px', borderRadius: 6, background: '#fef2f2', border: '1px solid #fecaca', color: '#dc2626', fontSize: 13 }}>
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <input
          value={username} onChange={(e) => setUsername(e.target.value)}
          placeholder="用户名"
          style={{ padding: '10px 12px', borderRadius: 6, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--text)', fontSize: 14 }}
        />
        <input
          type="password"
          value={password} onChange={(e) => setPassword(e.target.value)}
          placeholder="密码"
          style={{ padding: '10px 12px', borderRadius: 6, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--text)', fontSize: 14 }}
        />
        {isRegister && (
          <input
            value={nickname} onChange={(e) => setNickname(e.target.value)}
            placeholder="昵称（可选）"
            style={{ padding: '10px 12px', borderRadius: 6, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--text)', fontSize: 14 }}
          />
        )}
        <button
          type="submit"
          disabled={loading || !username.trim() || !password.trim()}
          style={{
            padding: '10px', borderRadius: 8, border: 'none',
            background: (loading || !username.trim() || !password.trim()) ? '#94a3b8' : 'var(--primary)',
            color: '#fff', fontSize: 14, fontWeight: 500, cursor: 'pointer', marginTop: 4,
          }}
        >
          {loading ? '请稍候...' : (isRegister ? '注册' : '登录')}
        </button>
      </form>

      <p style={{ textAlign: 'center', marginTop: 16, fontSize: 13, color: 'var(--text-secondary)' }}>
        {isRegister ? '已有账号？' : '没有账号？'}
        <button
          onClick={() => { setIsRegister(!isRegister); setError(''); }}
          style={{ background: 'none', border: 'none', color: 'var(--primary)', cursor: 'pointer', fontWeight: 500 }}
        >
          {isRegister ? '去登录' : '去注册'}
        </button>
      </p>
    </div>
  );
}
