import { useEffect, useRef } from 'react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import type { ChatMessage } from '../../hooks/useChat';
import ToolCallCard from './ToolCallCard';
import { Bot, User } from 'lucide-react';

interface Props {
  messages: ChatMessage[];
}

export default function ChatPanel({ messages }: Props) {
  const bottomRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  if (messages.length === 0) {
    return (
      <div style={{
        flex: 1, display: 'flex', flexDirection: 'column',
        justifyContent: 'center', alignItems: 'center', padding: 32,
        color: 'var(--text-secondary)',
      }}>
        <div style={{ fontSize: 48, marginBottom: 16 }}>🤖</div>
        <h2 style={{ fontSize: 20, marginBottom: 8, color: 'var(--text)' }}>AI 编程小助手</h2>
        <p style={{ marginBottom: 4 }}>我可以帮你：</p>
        <ul style={{ listStyle: 'none', textAlign: 'center' }}>
          <li>📚 规划编程学习路线</li>
          <li>💻 运行并解释代码</li>
          <li>🔍 搜索开源项目</li>
          <li>📝 辅导面试求职</li>
        </ul>
        <p style={{ marginTop: 16, fontSize: 13 }}>选择左侧 Agent 开始对话</p>
      </div>
    );
  }

  return (
    <div style={{
      flex: 1, overflowY: 'auto', padding: '16px 24px',
      display: 'flex', flexDirection: 'column', gap: 16,
    }}>
      {messages.map((msg) => (
        <div key={msg.id} className="animate-in" style={{
          display: 'flex', gap: 12,
          justifyContent: msg.role === 'user' ? 'flex-end' : 'flex-start',
        }}>
          {/* Avatar */}
          <div style={{
            width: 36, height: 36, borderRadius: '50%',
            display: 'flex', alignItems: 'center', justifyContent: 'center',
            background: msg.role === 'user' ? 'var(--primary)' : '#64748b',
            color: '#fff', flexShrink: 0,
          }}>
            {msg.role === 'user' ? <User size={18} /> : <Bot size={18} />}
          </div>

          {/* Content */}
          <div style={{ maxWidth: '75%', minWidth: 120 }}>
            {/* ReAct Steps */}
            {msg.reactSteps.length > 0 && (
              <div style={{ marginBottom: 8, display: 'flex', flexDirection: 'column', gap: 4 }}>
                {msg.reactSteps.map((step, i) => (
                  <ToolCallCard key={i} step={step} />
                ))}
              </div>
            )}

            {/* Text bubble */}
            {msg.content && (
              <div style={{
                padding: '12px 16px', borderRadius: 16,
                borderBottomRightRadius: msg.role === 'user' ? 4 : 16,
                borderBottomLeftRadius: msg.role === 'assistant' ? 4 : 16,
                background: msg.role === 'user' ? 'var(--primary)' : 'var(--surface)',
                color: msg.role === 'user' ? '#fff' : 'var(--text)',
                boxShadow: msg.role === 'assistant' ? '0 1px 3px rgba(0,0,0,0.08)' : 'none',
              }}>
                <div className="md-body">
                  <ReactMarkdown remarkPlugins={[remarkGfm]}>
                    {msg.content}
                  </ReactMarkdown>
                </div>
              </div>
            )}

            {/* Streaming indicator */}
            {msg.isStreaming && !msg.content && msg.reactSteps.length === 0 && (
              <div style={{ padding: '12px 16px', borderRadius: 16, background: 'var(--surface)', display: 'flex', gap: 4 }}>
                <span className="typing-dot" style={{ width: 6, height: 6, borderRadius: '50%', background: '#94a3b8', display: 'inline-block' }} />
                <span className="typing-dot" style={{ width: 6, height: 6, borderRadius: '50%', background: '#94a3b8', display: 'inline-block' }} />
                <span className="typing-dot" style={{ width: 6, height: 6, borderRadius: '50%', background: '#94a3b8', display: 'inline-block' }} />
              </div>
            )}
          </div>
        </div>
      ))}
      <div ref={bottomRef} />
    </div>
  );
}
