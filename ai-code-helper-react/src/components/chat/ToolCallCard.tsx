import { Wrench, Eye, ChevronDown, ChevronRight } from 'lucide-react';
import { useState } from 'react';
import type { ReActEvent } from '../../api/chat';

interface Props {
  step: ReActEvent;
}

export default function ToolCallCard({ step }: Props) {
  const [expanded, setExpanded] = useState(false);

  if (step.type === 'action') {
    return (
      <div style={{
        fontSize: 12, background: '#f0f9ff', border: '1px solid #bae6fd',
        borderRadius: 8, padding: '8px 10px',
      }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 6, color: '#0369a1' }}>
          <Wrench size={14} />
          <span style={{ fontWeight: 600 }}>调用工具</span>
          <span style={{
            background: '#0ea5e9', color: '#fff', padding: '1px 6px',
            borderRadius: 4, fontSize: 11,
          }}>
            {step.toolName}
          </span>
        </div>
        <button
          onClick={() => setExpanded(!expanded)}
          style={{
            background: 'none', border: 'none', cursor: 'pointer',
            color: '#0284c7', fontSize: 11, marginTop: 4,
            display: 'flex', alignItems: 'center', gap: 2, padding: 0,
          }}
        >
          {expanded ? <ChevronDown size={12} /> : <ChevronRight size={12} />}
          参数
        </button>
        {expanded && (
          <pre style={{
            marginTop: 4, fontSize: 11, background: '#fff',
            padding: 6, borderRadius: 4, overflow: 'auto', maxHeight: 100,
          }}>
            {formatJson(step.toolInput)}
          </pre>
        )}
      </div>
    );
  }

  if (step.type === 'observation') {
    return (
      <div style={{
        fontSize: 12, background: '#f0fdf4', border: '1px solid #bbf7d0',
        borderRadius: 8, padding: '8px 10px',
      }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 6, color: '#15803d' }}>
          <Eye size={14} />
          <span style={{ fontWeight: 600 }}>工具结果</span>
          <span style={{
            background: '#22c55e', color: '#fff', padding: '1px 6px',
            borderRadius: 4, fontSize: 11,
          }}>
            {step.toolName}
          </span>
        </div>
        <button
          onClick={() => setExpanded(!expanded)}
          style={{
            background: 'none', border: 'none', cursor: 'pointer',
            color: '#15803d', fontSize: 11, marginTop: 4,
            display: 'flex', alignItems: 'center', gap: 2, padding: 0,
          }}
        >
          {expanded ? <ChevronDown size={12} /> : <ChevronRight size={12} />}
          结果
        </button>
        {expanded && (
          <pre style={{
            marginTop: 4, fontSize: 11, background: '#fff',
            padding: 6, borderRadius: 4, overflow: 'auto',
            maxHeight: 200, whiteSpace: 'pre-wrap',
          }}>
            {step.toolOutput}
          </pre>
        )}
      </div>
    );
  }

  return null;
}

function formatJson(str?: string) {
  if (!str) return '';
  try {
    return JSON.stringify(JSON.parse(str), null, 2);
  } catch {
    return str;
  }
}
