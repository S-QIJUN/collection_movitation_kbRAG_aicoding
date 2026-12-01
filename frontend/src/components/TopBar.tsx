import { Database, Sparkles } from 'lucide-react';
import type { TreeStats } from '../types';
import { cx } from '../utils';

interface TopBarProps {
  stats?: TreeStats;
  aiConfigured: boolean;
  onOpenSearch: () => void;
}

export function TopBar({ stats, aiConfigured, onOpenSearch }: TopBarProps) {
  return (
    <header className="topbar">
      <div className="brand">
        <span className="brand-mark" aria-hidden="true">
          <svg viewBox="0 0 64 64" role="img">
            <path d="M17 14h18c9 0 16 7 16 16v20H33c-9 0-16-7-16-16V14Z" />
            <path className="brand-mark-cut" d="M25 24c6 0 11 5 11 11v8h-8c-6 0-11-5-11-11v-8h8Z" />
            <circle cx="48" cy="17" r="5" />
          </svg>
        </span>
        <div className="brand-copy">
          <span className="brand-name">留因</span>
          <span className="brand-sub">收藏动机知识库</span>
        </div>
      </div>

      <div className="topbar-metrics" aria-label="收藏统计">
        <div className="metric">
          <span className="metric-value">{stats?.purposeCount ?? '—'}</span>
          <span className="metric-label">父目的</span>
        </div>
        <i className="metric-divider" />
        <div className="metric">
          <span className="metric-value">{stats?.activeCount ?? '—'}</span>
          <span className="metric-label">有效收藏</span>
        </div>
        <i className="metric-divider" />
        <div className="metric">
          <span className="metric-value metric-value--muted">{stats?.invalidCount ?? '—'}</span>
          <span className="metric-label">已失效</span>
        </div>
      </div>

      <div className="topbar-right">
        <span className="local-note" title="数据保存在本机 H2 文件数据库">
          <Database size={13} />
          本地存储
        </span>
        <span className={cx('topbar-ai', aiConfigured ? 'is-on' : 'is-off')}>
          <i />
          {aiConfigured ? 'DeepSeek 已连接' : 'DeepSeek 未连接'}
        </span>
        <button type="button" className="button button--ink mobile-search-button" onClick={onOpenSearch}>
          <Sparkles size={15} />
          问一问
        </button>
      </div>
    </header>
  );
}
