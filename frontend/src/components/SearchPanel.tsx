import { useEffect, useRef, useState, type KeyboardEvent } from 'react';
import {
  AlertCircle,
  ArrowUpRight,
  ChevronRight,
  LocateFixed,
  Plus,
  Search,
  Send,
  Sparkles,
  X,
} from 'lucide-react';
import { api, ApiRequestError } from '../api';
import type { SearchHit, SearchResponse, TreeResponse } from '../types';
import { cx } from '../utils';

interface SearchPanelProps {
  tree: TreeResponse | null;
  aiConfigured: boolean;
  activeNodeId?: number;
  onFocusResult: (hit: SearchHit) => void;
  onQuickAdd: () => void;
  onClearHighlight: () => void;
  onClose?: () => void;
}

interface SearchTurn {
  id: number;
  query: string;
  state: 'loading' | 'done' | 'error';
  response?: SearchResponse;
  error?: string;
}

const STATIC_SUGGESTIONS = [
  '旅行时晚上想拍人像，该看哪条？',
  '面试前最该复习哪一条收藏？',
  '有没有能马上用上的 SQL 优化技巧？',
];

export function SearchPanel({
  tree,
  aiConfigured,
  activeNodeId,
  onFocusResult,
  onQuickAdd,
  onClearHighlight,
  onClose,
}: SearchPanelProps) {
  const [input, setInput] = useState('');
  const [turns, setTurns] = useState<SearchTurn[]>([]);
  const [busy, setBusy] = useState(false);
  const threadRef = useRef<HTMLDivElement>(null);
  const textareaRef = useRef<HTMLTextAreaElement>(null);

  const purposes = tree?.root.children ?? [];
  const suggestions = [
    ...(purposes.length > 0
      ? [`关于「${purposes[0].name}」，我该先看哪一条？`]
      : []),
    ...STATIC_SUGGESTIONS,
  ].slice(0, 3);

  useEffect(() => {
    const thread = threadRef.current;
    if (!thread) return;
    thread.scrollTo({ top: thread.scrollHeight, behavior: 'smooth' });
  }, [turns]);

  useEffect(() => {
    const textarea = textareaRef.current;
    if (!textarea) return;
    textarea.style.height = 'auto';
    textarea.style.height = `${Math.min(textarea.scrollHeight, 120)}px`;
  }, [input]);

  const runSearch = async (rawQuery: string) => {
    const query = rawQuery.trim();
    if (!query || busy) return;

    const id = Date.now() + Math.floor(Math.random() * 1000);
    setBusy(true);
    setInput('');
    onClearHighlight();
    setTurns((current) => [
      ...current.slice(-20),
      { id, query, state: 'loading' },
    ]);

    try {
      const response = await api.search(query);
      setTurns((current) =>
        current.map((turn) =>
          turn.id === id ? { ...turn, state: 'done', response } : turn,
        ),
      );
      if (response.matched && response.hit) {
        onFocusResult(response.hit);
      }
    } catch (error) {
      setTurns((current) =>
        current.map((turn) =>
          turn.id === id
            ? {
                ...turn,
                state: 'error',
                error:
                  error instanceof ApiRequestError
                    ? error.message
                    : '检索失败，请稍后再试',
              }
            : turn,
        ),
      );
    } finally {
      setBusy(false);
      window.setTimeout(() => textareaRef.current?.focus(), 60);
    }
  };

  const handleKeyDown = (event: KeyboardEvent<HTMLTextAreaElement>) => {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      void runSearch(input);
    }
  };

  return (
    <aside className="search-panel" aria-label="AI 收藏检索">
      <header className="search-head">
        <div className="search-title">
          <span className="ai-mark">
            <Sparkles size={16} />
          </span>
          <div>
            <p className="eyebrow">RECALL DESK</p>
            <h2>问一问</h2>
          </div>
        </div>
        <span className={cx('ai-status', aiConfigured ? 'ai-status--on' : 'ai-status--off')}>
          <i />
          {aiConfigured ? 'AI 就绪' : 'AI 未连接'}
        </span>
        {onClose && (
          <button
            type="button"
            className="icon-button search-close"
            onClick={onClose}
            aria-label="收起检索面板"
          >
            <X size={18} />
          </button>
        )}
      </header>

      <div className="search-thread" ref={threadRef} aria-live="polite">
        {turns.length === 0 ? (
          <div className="search-intro">
            <p className="search-quote">“你当时，为什么把它留下？”</p>
            <p className="search-intro-copy">
              不用想标题或平台。直接说你正遇到什么问题，AI 会翻遍有效收藏，只挑最贴合的一条，并在左边的导图上点亮它。
            </p>
            {!aiConfigured && (
              <div className="search-warning">
                <AlertCircle size={15} />
                后端未检测到 DeepSeek Key，检索暂不可用。设置环境变量后重启后端即可。
              </div>
            )}
            <div className="suggestion-list">
              <span className="suggestion-label">试试这样问</span>
              {suggestions.map((suggestion) => (
                <button
                  type="button"
                  key={suggestion}
                  className="suggestion-chip"
                  onClick={() => void runSearch(suggestion)}
                  disabled={!aiConfigured || busy}
                >
                  <Search size={13} />
                  {suggestion}
                </button>
              ))}
            </div>
            {tree && tree.stats.leafCount === 0 && (
              <button type="button" className="empty-add-link" onClick={onQuickAdd}>
                <Plus size={14} />
                收藏库是空的，先添加第一条
              </button>
            )}
          </div>
        ) : (
          turns.map((turn) => (
            <div className="search-turn" key={turn.id}>
              <div className="user-bubble">
                <span>{turn.query}</span>
              </div>

              {turn.state === 'loading' && (
                <div className="assistant-card assistant-card--loading">
                  <div className="thinking">
                    <span className="thinking-dots">
                      <i />
                      <i />
                      <i />
                    </span>
                    正在翻你的收藏，比较动机和场景…
                  </div>
                </div>
              )}

              {turn.state === 'error' && (
                <div className="assistant-card assistant-card--error">
                  <div className="assistant-label">
                    <AlertCircle size={14} />
                    检索没有完成
                  </div>
                  <p>{turn.error}</p>
                  <button
                    type="button"
                    className="inline-retry"
                    onClick={() => {
                      setTurns((current) => current.filter((item) => item.id !== turn.id));
                      void runSearch(turn.query);
                    }}
                    disabled={busy}
                  >
                    再试一次
                  </button>
                </div>
              )}

              {turn.state === 'done' && turn.response?.matched && turn.response.hit && (
                <div
                  className={cx(
                    'assistant-card',
                    'hit-card',
                    activeNodeId === turn.response.hit.nodeId && 'hit-card--active',
                  )}
                >
                  <div className="hit-head">
                    <span className="hit-label">
                      <Sparkles size={13} />
                      最贴合 · 1 条
                    </span>
                    <button
                      type="button"
                      className="locate-button"
                      onClick={() => {
                        if (turn.response?.hit) onFocusResult(turn.response.hit);
                      }}
                      title="在左侧导图中定位"
                    >
                      <LocateFixed size={14} />
                      定位
                    </button>
                  </div>
                  <div className="hit-path">
                    {turn.response.hit.path.map((part, index) => (
                      <span key={`${part}-${index}`}>
                        {index > 0 && <ChevronRight size={11} />}
                        {part}
                      </span>
                    ))}
                  </div>
                  <h3>{turn.response.hit.title}</h3>
                  <p className="hit-why">“{turn.response.hit.whySaved}”</p>
                  <div className="hit-reason">
                    <span>为什么是它</span>
                    <p>{turn.response.hit.reason}</p>
                  </div>
                  <p className="hit-answer">{turn.response.hit.answer}</p>
                  <div className="hit-foot">
                    <div className="hit-foot-left">
                      <span>{turn.response.hit.platform}</span>
                      {turn.response.retrieval && (
                        <span
                          className={cx(
                            'retrieval-chip',
                            turn.response.retrieval.semanticUsed && 'retrieval-chip--semantic',
                          )}
                          title={`${turn.response.retrieval.model} · 语义候选 ${turn.response.retrieval.semanticCandidates} · 关键词候选 ${turn.response.retrieval.lexicalCandidates}`}
                        >
                          <Sparkles size={10} />
                          {turn.response.retrieval.semanticUsed ? '语义混合检索' : '关键词检索'}
                        </span>
                      )}
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        if (turn.response?.hit) onFocusResult(turn.response.hit);
                      }}
                    >
                      在导图中高亮 <ArrowUpRight size={12} />
                    </button>
                  </div>
                </div>
              )}

              {turn.state === 'done' && !turn.response?.matched && (
                <div className="assistant-card assistant-card--empty">
                  <div className="assistant-label">
                    <Search size={14} />
                    没有硬凑答案
                  </div>
                  <p>{turn.response?.message ?? '这次没有找到真正贴合的收藏。'}</p>
                  <div className="empty-actions">
                    <button
                      type="button"
                      className="inline-retry"
                      onClick={() => void runSearch(turn.query)}
                      disabled={busy}
                    >
                      换个说法再问
                    </button>
                    <button type="button" className="inline-add" onClick={onQuickAdd}>
                      <Plus size={13} /> 添加一条收藏
                    </button>
                  </div>
                </div>
              )}
            </div>
          ))
        )}
      </div>

      <div className="search-composer">
        <div className={cx('composer-shell', busy && 'composer-shell--busy')}>
          <textarea
            ref={textareaRef}
            value={input}
            onChange={(event) => setInput(event.target.value)}
            onKeyDown={handleKeyDown}
            placeholder={aiConfigured ? '你正想解决什么问题？' : 'AI 未连接，暂不可提问'}
            rows={1}
            maxLength={200}
            disabled={!aiConfigured}
            aria-label="输入检索问题"
          />
          <button
            type="button"
            className="send-button"
            onClick={() => void runSearch(input)}
            disabled={!input.trim() || busy || !aiConfigured}
            aria-label="发送问题"
            title="发送"
          >
            <Send size={16} />
          </button>
        </div>
        <div className="composer-meta">
          <span>Enter 发送 · Shift + Enter 换行</span>
          <span>一次只命中 1 条 · 失效不参与</span>
        </div>
      </div>
    </aside>
  );
}
