import { useRef, useState, useCallback } from 'react';
import { createChatStream } from '../api/chat';
import type { ReActEvent, AgentType } from '../api/chat';

export interface ChatMessage {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  reactSteps: ReActEvent[];
  timestamp: number;
  isStreaming: boolean;
}

export function useChat() {
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [isStreaming, setIsStreaming] = useState(false);
  const esRef = useRef<EventSource | null>(null);
  const msgRef = useRef<ChatMessage | null>(null);
  const bufferRef = useRef<string>('');
  const timerRef = useRef<number | null>(null);
  const doneRef = useRef(false);
  const memoryIdRef = useRef<number>(Date.now() % 1000000);

  const flushBuffer = useCallback(() => {
    const current = msgRef.current;
    if (!current || bufferRef.current.length === 0) {
      if (doneRef.current && timerRef.current !== null) {
        clearInterval(timerRef.current);
        timerRef.current = null;
      }
      return;
    }
    const char = bufferRef.current[0];
    bufferRef.current = bufferRef.current.slice(1);
    setMessages((prev) =>
      prev.map((m) =>
        m.id === current.id
          ? { ...m, content: m.content + char, isStreaming: bufferRef.current.length > 0 || !doneRef.current }
          : m
      )
    );
    if (bufferRef.current.length === 0 && doneRef.current && timerRef.current !== null) {
      clearInterval(timerRef.current);
      timerRef.current = null;
    }
  }, []);

  const stopTyping = useCallback(() => {
    if (timerRef.current !== null) {
      clearInterval(timerRef.current);
      timerRef.current = null;
    }
    const current = msgRef.current;
    if (current && bufferRef.current.length > 0) {
      setMessages((prev) =>
        prev.map((m) =>
          m.id === current.id
            ? { ...m, content: m.content + bufferRef.current, isStreaming: false }
            : m
        )
      );
      bufferRef.current = '';
    }
  }, []);

  const sendMessage = useCallback((content: string, agent: AgentType = 'auto') => {
    // 停止上一次的打字机并关闭旧连接
    stopTyping();
    esRef.current?.close();
    esRef.current = null;
    doneRef.current = false;
    bufferRef.current = '';

    const memoryId = memoryIdRef.current;
    const userMsg: ChatMessage = {
      id: crypto.randomUUID(),
      role: 'user',
      content,
      reactSteps: [],
      timestamp: Date.now(),
      isStreaming: false,
    };
    const aiMsg: ChatMessage = {
      id: crypto.randomUUID(),
      role: 'assistant',
      content: '',
      reactSteps: [],
      timestamp: Date.now(),
      isStreaming: true,
    };

    setMessages((prev) => [...prev, userMsg, aiMsg]);
    setIsStreaming(true);
    msgRef.current = aiMsg;

    // 启动打字机定时器
    timerRef.current = window.setInterval(flushBuffer, 25);

    const es = createChatStream(
      memoryId,
      content,
      agent,
      (event) => {
        const current = msgRef.current;
        if (!current) return;

        if (event.type === 'answer') {
          const chunk = event.content || '';
          bufferRef.current += chunk;
        } else {
          // action / observation / error / thought
          setMessages((prev) =>
            prev.map((m) =>
              m.id === current.id
                ? { ...m, reactSteps: [...m.reactSteps, event] }
                : m
            )
          );
        }
      },
      (err) => {
        stopTyping();
        const current = msgRef.current;
        if (!current) return;
        setMessages((prev) =>
          prev.map((m) =>
            m.id === current.id ? { ...m, content: err, isStreaming: false } : m
          )
        );
        setIsStreaming(false);
      },
      () => {
        doneRef.current = true;
        // 等待 buffer 清空后停止
        const checkDone = setInterval(() => {
          if (bufferRef.current.length === 0) {
            clearInterval(checkDone);
            if (timerRef.current !== null) {
              clearInterval(timerRef.current);
              timerRef.current = null;
            }
            setIsStreaming(false);
            esRef.current = null;
          }
        }, 50);
      }
    );

    esRef.current = es;
  }, [flushBuffer, stopTyping]);

  const cancelStream = useCallback(() => {
    stopTyping();
    esRef.current?.close();
    esRef.current = null;
    setIsStreaming(false);
  }, [stopTyping]);

  const clearMessages = useCallback(() => {
    setMessages([]);
    memoryIdRef.current = Date.now() % 1000000;
  }, []);

  return { messages, isStreaming, sendMessage, cancelStream, clearMessages };
}
