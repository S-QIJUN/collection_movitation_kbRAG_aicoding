import { useCallback, useEffect, useMemo, useState } from 'react';
import { AlertTriangle, RefreshCw } from 'lucide-react';
import { api, ApiRequestError } from './api';
import { EntryModal } from './components/EntryModal';
import { MindMap } from './components/MindMap';
import { NameModal, type NameModalMode } from './components/NameModal';
import { SearchPanel } from './components/SearchPanel';
import { ToastViewport, useToasts } from './components/Toasts';
import { TopBar } from './components/TopBar';
import type {
  EntryInput,
  FocusTarget,
  HealthResponse,
  SearchHit,
  TreeResponse,
  TreeNode,
  WhySavedInput,
} from './types';
import { cx } from './utils';

type NameModalState =
  | { mode: 'create-purpose' }
  | { mode: 'rename-purpose'; purpose: TreeNode }
  | { mode: 'rename-root' };

type EntryModalState =
  | { mode: 'create'; purposeId: number }
  | { mode: 'edit'; leaf: TreeNode };

export default function App() {
  const [tree, setTree] = useState<TreeResponse | null>(null);
  const [health, setHealth] = useState<HealthResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [collapsedPurposes, setCollapsedPurposes] = useState<Set<number>>(new Set());
  const [focus, setFocus] = useState<FocusTarget | null>(null);
  const [nameModal, setNameModal] = useState<NameModalState | null>(null);
  const [entryModal, setEntryModal] = useState<EntryModalState | null>(null);
  const [searchOpen, setSearchOpen] = useState(false);
  const [statusBusy, setStatusBusy] = useState(false);
  const { toasts, push, dismiss } = useToasts();

  const refreshTree = useCallback(async () => {
    const next = await api.getTree();
    setTree(next);
    setHealth((current) => (current ? { ...current, stats: next.stats } : current));
    return next;
  }, []);

  const loadInitial = useCallback(async () => {
    setLoading(true);
    setLoadError('');
    const [treeResult, healthResult] = await Promise.allSettled([
      api.getTree(),
      api.getHealth(),
    ]);
    if (treeResult.status === 'fulfilled') {
      setTree(treeResult.value);
    } else {
      setLoadError(
        treeResult.reason instanceof ApiRequestError
          ? treeResult.reason.message
          : '无法连接到后端，请确认 Spring Boot 已在 8080 端口启动',
      );
    }
    if (healthResult.status === 'fulfilled') {
      setHealth(healthResult.value);
    }
    setLoading(false);
  }, []);

  useEffect(() => {
    void loadInitial();
  }, [loadInitial]);

  const handleTogglePurpose = useCallback((purposeId: number) => {
    setCollapsedPurposes((current) => {
      const next = new Set(current);
      if (next.has(purposeId)) next.delete(purposeId);
      else next.add(purposeId);
      return next;
    });
  }, []);

  const handleExpandAll = useCallback(() => {
    setCollapsedPurposes(new Set());
  }, []);

  const handleCollapseAll = useCallback(() => {
    if (!tree) return;
    setCollapsedPurposes(new Set(tree.root.children.map((purpose) => purpose.id)));
  }, [tree]);

  const handleFocusHit = useCallback((hit: SearchHit) => {
    setCollapsedPurposes((current) => {
      const next = new Set(current);
      next.delete(hit.purposeId);
      return next;
    });
    setFocus({ nodeId: hit.nodeId, purposeId: hit.purposeId, nonce: Date.now() });
    setSearchOpen(false);
  }, []);

  const handleAddLeaf = (purposeId: number) => {
    setEntryModal({ mode: 'create', purposeId });
  };

  const handleEditEntry = (leaf: TreeNode) => {
    setEntryModal({ mode: 'edit', leaf });
  };

  const handleQuickAdd = () => {
    if (!tree) return;
    if (tree.root.children.length === 0) {
      setNameModal({ mode: 'create-purpose' });
      return;
    }
    setEntryModal({ mode: 'create', purposeId: tree.root.children[0].id });
  };

  const handleNameSubmit = async (name: string) => {
    if (!nameModal) return;
    const modal = nameModal;
    if (modal.mode === 'create-purpose') {
      await api.createPurpose(name);
      setNameModal(null);
      push('父目的已创建');
    } else if (modal.mode === 'rename-purpose') {
      await api.renamePurpose(modal.purpose.id, name);
      setNameModal(null);
      push('父目的名称已更新');
    } else {
      await api.renameRoot(name);
      setNameModal(null);
      push('总结点名称已更新');
    }

    try {
      await refreshTree();
    } catch (error) {
      push(
        error instanceof ApiRequestError ? `已保存，但刷新失败：${error.message}` : '已保存，但刷新失败',
        'error',
      );
    }
  };

  const handleSaveEntry = async (input: EntryInput) => {
    if (!entryModal) return;
    const modal = entryModal;
    const purposeId = modal.mode === 'create' ? modal.purposeId : modal.leaf.parentId;

    const saved =
      modal.mode === 'create'
        ? await api.createEntry(input)
        : await api.updateEntry(modal.leaf.entry!.id, {
            title: input.title,
            description: input.description,
            platform: input.platform,
            url: input.url,
            whySaved: input.whySaved,
          });

    setEntryModal(null);
    setCollapsedPurposes((current) => {
      const next = new Set(current);
      if (purposeId !== undefined) next.delete(purposeId);
      return next;
    });
    if (purposeId !== undefined) {
      setFocus({ nodeId: saved.id, purposeId, nonce: Date.now() });
    }
    push(modal.mode === 'create' ? '收藏已加入导图' : '收藏信息已更新');

    try {
      await refreshTree();
    } catch (error) {
      push(
        error instanceof ApiRequestError
          ? `已保存，但刷新失败：${error.message}`
          : '已保存，但刷新失败，请刷新页面',
        'error',
      );
    }
  };

  const handleGenerateWhySaved = async (input: WhySavedInput) => {
    const result = await api.generateWhySaved(input);
    return result.whySaved;
  };

  const handleToggleStatus = async (leaf: TreeNode) => {
    if (!leaf.entry || statusBusy) return;
    const nextStatus = leaf.entry.status === 'active' ? 'invalid' : 'active';
    setStatusBusy(true);
    try {
      await api.updateEntryStatus(leaf.entry.id, nextStatus);
      if (nextStatus === 'invalid' && focus?.nodeId === leaf.id) {
        setFocus(null);
      }
      await refreshTree();
      if (nextStatus === 'active') {
        setFocus({
          nodeId: leaf.id,
          purposeId: leaf.parentId ?? 0,
          nonce: Date.now(),
        });
      }
      push(nextStatus === 'invalid' ? '已标记失效，该收藏不再参与检索' : '已恢复有效，重新参与检索');
    } catch (error) {
      push(error instanceof ApiRequestError ? error.message : '状态更新失败', 'error');
    } finally {
      setStatusBusy(false);
    }
  };

  const editPurpose =
    entryModal?.mode === 'edit'
      ? tree?.root.children.find((purpose) => purpose.id === entryModal.leaf.parentId)
      : undefined;

  const stats = tree?.stats ?? health?.stats;
  const aiConfigured = health?.aiConfigured ?? false;
  const modalInitialName = useMemo(() => {
    if (!nameModal) return '';
    if (nameModal.mode === 'rename-purpose') return nameModal.purpose.name;
    if (nameModal.mode === 'rename-root') return tree?.root.name ?? '';
    return '';
  }, [nameModal, tree?.root.name]);

  return (
    <div className="app-shell">
      <TopBar
        stats={stats}
        aiConfigured={aiConfigured}
        onOpenSearch={() => {
          setSearchOpen(true);
          window.setTimeout(() => {
            document.querySelector<HTMLTextAreaElement>('.search-composer textarea')?.focus();
          }, 220);
        }}
      />

      {loading && !tree ? (
        <main className="loading-state">
          <div className="loading-map" aria-hidden="true">
            <span className="skeleton skeleton-root" />
            <span className="skeleton skeleton-purpose skeleton-purpose-a" />
            <span className="skeleton skeleton-purpose skeleton-purpose-b" />
            <span className="skeleton skeleton-leaf skeleton-leaf-a" />
            <span className="skeleton skeleton-leaf skeleton-leaf-b" />
          </div>
          <p>正在展开你的收藏地图…</p>
        </main>
      ) : !tree ? (
        <main className="error-state">
          <span className="error-icon">
            <AlertTriangle size={24} />
          </span>
          <h1>暂时打不开收藏地图</h1>
          <p>{loadError || '后端没有响应，请确认 Spring Boot 已启动。'}</p>
          <button type="button" className="button button--primary" onClick={() => void loadInitial()}>
            <RefreshCw size={15} />
            重新连接
          </button>
          <code>cd backend && mvn spring-boot:run</code>
        </main>
      ) : (
        <main className="workspace">
          <MindMap
            root={tree.root}
            collapsedPurposes={collapsedPurposes}
            focus={focus}
            onTogglePurpose={handleTogglePurpose}
            onExpandAll={handleExpandAll}
            onCollapseAll={handleCollapseAll}
            onAddPurpose={() => setNameModal({ mode: 'create-purpose' })}
            onAddLeaf={handleAddLeaf}
            onEditPurpose={(purpose) => setNameModal({ mode: 'rename-purpose', purpose })}
            onEditRoot={() => setNameModal({ mode: 'rename-root' })}
            onEditEntry={handleEditEntry}
            onToggleStatus={(leaf) => void handleToggleStatus(leaf)}
            onClearFocus={() => setFocus(null)}
          />

          {searchOpen && (
            <button
              type="button"
              className="search-backdrop"
              aria-label="收起检索面板"
              onClick={() => setSearchOpen(false)}
            />
          )}

          <div className={cx('search-shell', searchOpen && 'is-open')}>
            <SearchPanel
              tree={tree}
              aiConfigured={aiConfigured}
              activeNodeId={focus?.nodeId}
              onFocusResult={handleFocusHit}
              onQuickAdd={handleQuickAdd}
              onClearHighlight={() => setFocus(null)}
              onClose={() => setSearchOpen(false)}
            />
          </div>
        </main>
      )}

      {nameModal && (
        <NameModal
          mode={nameModal.mode as NameModalMode}
          initialName={modalInitialName}
          onClose={() => setNameModal(null)}
          onSubmit={handleNameSubmit}
        />
      )}

      {entryModal?.mode === 'create' && tree && (
        <EntryModal
          mode="create"
          purposes={tree.root.children}
          initialPurposeId={entryModal.purposeId}
          aiConfigured={aiConfigured}
          onClose={() => setEntryModal(null)}
          onSave={handleSaveEntry}
          onGenerate={handleGenerateWhySaved}
        />
      )}

      {entryModal?.mode === 'edit' && entryModal.leaf.entry && tree && (
        <EntryModal
          mode="edit"
          purposes={tree.root.children}
          entry={entryModal.leaf.entry}
          purposeName={editPurpose?.name}
          aiConfigured={aiConfigured}
          onClose={() => setEntryModal(null)}
          onSave={handleSaveEntry}
          onGenerate={handleGenerateWhySaved}
        />
      )}

      <ToastViewport toasts={toasts} onDismiss={dismiss} />
    </div>
  );
}
