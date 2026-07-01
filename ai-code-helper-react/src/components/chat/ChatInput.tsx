import { useState, useRef, KeyboardEvent } from 'react';
import { Send, Square } from 'lucide-react';

interface Props {
  onSend: (text: string) => void;
  disabled: boolean;
  onCancel: () => void;
}

export default function ChatInput({ onSend, disabled, onCancel }: Props) {
  const [text, setText] = useState('');
  const textareaRef = useRef<HTMLTextAreaElement>(null);

  const handleSend = () => {
    const trimmed = text.trim();
    if (!trimmed || disabled) return;
    onSend(trimmed);
    setText('');
    textareaRef.current?.focus();
  };

  const handleKeyDown = (e: KeyboardEvent) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  return (
    <div style={{
      padding: '12px 24px 16px', borderTop: '1px solid var(--border)',
      background: 'var(--surface)', flexShrink: 0,
    }}>
      <div style={{
        display: 'flex', gap: 8, alignItems: 'flex-end',
        background: 'var(--bg)', borderRadius: 12, padding: '8px 12px',
        border: '1px solid var(--border)',
      }}>
        <textarea
          ref={textareaRef}
          value={text}
          onChange={(e) => setText(e.target.value)}
          onKeyDown={handleKeyDown}
          placeholder="输入你的问题... (Enter 发送, Shift+Enter 换行)"
          rows={2}
          disabled={disabled}
          style={{
            flex: 1, border: 'none', outline: 'none', resize: 'none',
            background: 'transparent', fontSize: 14, lineHeight: 1.5,
            fontFamily: 'inherit', color: 'var(--text)',
          }}
        />
        <button
          onClick={disabled ? onCancel : handleSend}
          disabled={!disabled && !text.trim()}
          style={{
            width: 38, height: 38, borderRadius: 8, border: 'none',
            background: disabled ? 'var(--error)' : 'var(--primary)',
            color: '#fff', cursor: 'pointer', display: 'flex',
            alignItems: 'center', justifyContent: 'center',
            opacity: (!disabled && !text.trim()) ? 0.5 : 1,
            flexShrink: 0,
          }}
        >
          {disabled ? <Square size={16} /> : <Send size={16} />}
        </button>
      </div>
    </div>
  );
}
