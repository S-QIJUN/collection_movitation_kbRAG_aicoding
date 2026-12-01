import { useId, useState, type FormEvent } from 'react';
import { FolderPlus, Pencil } from 'lucide-react';
import { ApiRequestError } from '../api';
import { countChars } from '../utils';
import { Modal } from './Modal';

export type NameModalMode = 'create-purpose' | 'rename-purpose' | 'rename-root';

interface NameModalProps {
  mode: NameModalMode;
  initialName?: string;
  onClose: () => void;
  onSubmit: (name: string) => Promise<void>;
}

const COPY: Record<NameModalMode, { title: string; eyebrow: string; description: string; placeholder: string }> = {
  'create-purpose': {
    title: '新增一个父目的',
    eyebrow: 'PURPOSE',
    description: '用“什么场景会用到”来命名，比“视频 / 文章”这样的分类更容易触发回忆。',
    placeholder: '例如：面试准备、旅行拍照、装修避坑',
  },
  'rename-purpose': {
    title: '重命名父目的',
    eyebrow: 'EDIT PURPOSE',
    description: '改名不会影响下面的收藏和已有的动机。',
    placeholder: '父目的名称',
  },
  'rename-root': {
    title: '重命名总结点',
    eyebrow: 'SUMMARY NODE',
    description: '总结点是你所有收藏的总入口。',
    placeholder: '我的收藏',
  },
};

export function NameModal({ mode, initialName = '', onClose, onSubmit }: NameModalProps) {
  const [name, setName] = useState(initialName);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const formId = useId();
  const copy = COPY[mode];
  const trimmed = name.trim();

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    if (!trimmed || submitting) return;
    setSubmitting(true);
    setError('');
    try {
      await onSubmit(trimmed);
    } catch (submitError) {
      setError(submitError instanceof ApiRequestError ? submitError.message : '保存失败，请重试');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      title={copy.title}
      eyebrow={copy.eyebrow}
      description={copy.description}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="button button--ghost" onClick={onClose} disabled={submitting}>
            取消
          </button>
          <button
            type="submit"
            form={formId}
            className="button button--primary"
            disabled={!trimmed || submitting}
          >
            {submitting ? '保存中…' : '保存'}
          </button>
        </>
      }
    >
      <form id={formId} onSubmit={handleSubmit} className="form-stack">
        <label className="field">
          <span className="field-label">
            {mode === 'rename-root' ? '总结点名称' : '父目的名称'}
            <span className="field-required">必填</span>
          </span>
          <div className="input-with-icon">
            {mode === 'create-purpose' ? <FolderPlus size={17} /> : <Pencil size={16} />}
            <input
              value={name}
              onChange={(event) => setName(event.target.value)}
              placeholder={copy.placeholder}
              maxLength={80}
              autoComplete="off"
              data-autofocus
            />
          </div>
          <span className="field-hint">
            <span>建议 4–12 个字，写得像一句使用场景</span>
            <span className={countChars(name) > 80 ? 'is-over' : ''}>{countChars(name)}/80</span>
          </span>
        </label>
        {error && <p className="form-error">{error}</p>}
      </form>
    </Modal>
  );
}
