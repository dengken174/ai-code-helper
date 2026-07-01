import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { isLoggedIn, logout } from '../../api/chat';
import { LogIn, LogOut, Settings } from 'lucide-react';

interface HeaderProps {
  onClear: () => void;
  messageCount: number;
}

export default function Header({ onClear, messageCount }: HeaderProps) {
  const [loggedIn, setLoggedIn] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
    setLoggedIn(isLoggedIn());
  }, []);

  const handleLogout = () => {
    logout();
    setLoggedIn(false);
  };

  return (
    <header style={{
      background: 'var(--surface)', borderBottom: '1px solid var(--border)',
      padding: '12px 24px', display: 'flex', justifyContent: 'space-between',
      alignItems: 'center', flexShrink: 0,
    }}>
      <div>
        <h1 style={{ fontSize: 20, fontWeight: 600, color: 'var(--text)' }}>AI 编程小助手</h1>
        <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
          多智能体协作 · ReAct 推理模式
        </p>
      </div>
      <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
        {messageCount > 0 && (
          <button
            onClick={onClear}
            style={{
              padding: '6px 14px', borderRadius: 6, border: '1px solid var(--border)',
              background: 'var(--surface)', color: 'var(--text-secondary)',
              fontSize: 13, cursor: 'pointer',
            }}
          >
            清空对话
          </button>
        )}
        <button
          onClick={() => navigate('/skills')}
          style={{
            display: 'flex', alignItems: 'center', gap: 4, padding: '6px 14px', borderRadius: 6,
            border: '1px solid var(--border)', background: 'var(--surface)',
            color: 'var(--text-secondary)', fontSize: 13, cursor: 'pointer',
          }}
        >
          <Settings size={14} /> 技能
        </button>
        {loggedIn ? (
          <button
            onClick={handleLogout}
            style={{
              display: 'flex', alignItems: 'center', gap: 4, padding: '6px 14px', borderRadius: 6,
              border: '1px solid var(--border)', background: 'var(--surface)',
              color: 'var(--text-secondary)', fontSize: 13, cursor: 'pointer',
            }}
          >
            <LogOut size={14} /> 退出
          </button>
        ) : (
          <button
            onClick={() => navigate('/login')}
            style={{
              display: 'flex', alignItems: 'center', gap: 4, padding: '6px 14px', borderRadius: 6,
              border: '1px solid var(--primary)', background: 'var(--primary)',
              color: '#fff', fontSize: 13, cursor: 'pointer',
            }}
          >
            <LogIn size={14} /> 登录
          </button>
        )}
      </div>
    </header>
  );
}
