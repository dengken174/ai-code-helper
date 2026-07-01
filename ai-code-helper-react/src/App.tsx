import { useState } from 'react';
import { Routes, Route, useNavigate } from 'react-router-dom';
import { useChat } from './hooks/useChat';
import type { AgentType } from './api/chat';
import Header from './components/layout/Header';
import AgentSelector from './components/agent/AgentSelector';
import ChatPanel from './components/chat/ChatPanel';
import ChatInput from './components/chat/ChatInput';
import SkillManager from './pages/SkillManager';
import SkillEditor from './pages/SkillEditor';
import SkillDocManager from './pages/SkillDocManager';
import LoginPage from './pages/LoginPage';

function ChatApp() {
  const { messages, isStreaming, sendMessage, cancelStream, clearMessages } = useChat();
  const [agent, setAgent] = useState<AgentType>('auto');
  const navigate = useNavigate();

  const handleSend = (text: string) => {
    sendMessage(text, agent);
  };

  return (
    <div style={{ height: '100vh', display: 'flex', flexDirection: 'column' }}>
      <Header onClear={clearMessages} messageCount={messages.length} />
      <div style={{ flex: 1, display: 'flex', overflow: 'hidden' }}>
        <aside style={{
          width: 260, background: 'var(--surface)', borderRight: '1px solid var(--border)',
          padding: '16px', display: 'flex', flexDirection: 'column', gap: '12px',
          flexShrink: 0,
        }}>
          <AgentSelector
            current={agent}
            onChange={setAgent}
            onManageSkills={() => navigate('/skills')}
          />
          <div style={{ flex: 1 }} />
          <div style={{ fontSize: 12, color: 'var(--text-secondary)', textAlign: 'center' }}>
            AI 编程小助手 v2.0<br />Multi-Agent · ReAct
          </div>
        </aside>

        <main style={{
          flex: 1, display: 'flex', flexDirection: 'column',
          maxWidth: 'calc(100% - 260px)', overflow: 'hidden',
        }}>
          <ChatPanel messages={messages} />
          <ChatInput onSend={handleSend} disabled={isStreaming} onCancel={cancelStream} />
        </main>
      </div>
    </div>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<ChatApp />} />
      <Route path="/skills" element={<SkillManager />} />
      <Route path="/skills/new" element={<SkillEditor />} />
      <Route path="/skills/:id/edit" element={<SkillEditor />} />
      <Route path="/skills/:skillId/docs" element={<SkillDocManager />} />
      <Route path="/login" element={<LoginPage />} />
    </Routes>
  );
}
