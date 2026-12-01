import { useId, useMemo, useState, type FormEvent } from 'react';
import {
  AlertCircle,
  ExternalLink,
  LoaderCircle,
  Sparkles,
  Target,
  WandSparkles,
} from 'lucide-react';
import { ApiRequestError } from '../api';
import type { CollectionEntry, EntryInput, TreeNode, WhySavedInput } from '../types';
import { countChars, cx, isHttpUrl } from '../utils';
import { Modal } from './Modal';

interface EntryModalProps {
  mode: 'create' | 'edit';
  purposes: TreeNode[];
  initialPurposeId?: number;
  entry?: CollectionEntry;
  purposeName?: string;
  aiConfigured: boolean;
  onClose: () => void;
  onSave: (input: EntryInput) => Promise<void>;
  onGenerate: (input: WhySavedInput) => Promise<string>;
}

const PLATFORM_SUGGESTIONS = [
  '小红书',
  'B站',
  '抖音',
  '微信公众号',
  '知乎',
  'YouTube',
  'X / Twitter',
  '个人博客',
];

export function EntryModal({
  mode,
  purposes,
  initialPurposeId,
  entry,
  purposeName,
  aiConfigured,
  onClose,
  onSave,
  onGenerate,
}: EntryModalProps) {
  const [purposeId, setPurposeId] = useState<number | undefined>(
    initialPurposeId ?? purposes[0]?.id,
  );
  const [title, setTitle] = useState(entry?.title ?? '');
  const [description, setDescription] = useState(entry?.description ?? '');
  const [platform, setPlatform] = useState(entry?.platform ?? '');
  const [url, setUrl] = useState(entry?.url ?? '');
  const [whySaved, setWhySaved] = useState(entry?.whySaved ?? '');
  const [generating, setGenerating] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [generated, setGenerated] = useState(false);
  const [touched, setTouched] = useState(false);
  const formId = useId();
  const linkInputId = useId();

  const selectedPurpose = purposes.find((purpose) => purpose.id === purposeId);
  const effectivePurposeName = mode === 'edit' ? (purposeName ?? '') : (selectedPurpose?.name ?? '');
  const whyLength = countChars(whySaved);
  const urlValid = isHttpUrl(url.trim());
  const formValid =
    title.trim().length > 0 &&
    platform.trim().length > 0 &&
    urlValid &&
    whySaved.trim().length > 0 &&
    whyLength <= 50 &&
    (mode === 'edit' || selectedPurpose !== undefined);
  const canGenerate =
    aiConfigured &&
    !generating &&
    title.trim().length > 0 &&
    platform.trim().length > 0 &&
    effectivePurposeName.length > 0;

  const whyTone = useMemo(() => {
    if (whyLength > 50) return 'is-over';
    if (whyLength >= 45) return 'is-near';
    return '';
  }, [whyLength]);

  const handleGenerate = async () => {
    if (!canGenerate) return;
    setGenerating(true);
    setError('');
    try {
      const draft = await onGenerate({
        title: title.trim(),
        description: description.trim(),
        platform: platform.trim(),
        purposeName: effectivePurposeName,
      });
      setWhySaved(draft);
      setGenerated(true);
    } catch (generateError) {
      setError(
        generateError instanceof ApiRequestError ? generateError.message : '生成失败，请稍后重试',
      );
    } finally {
      setGenerating(false);
    }
  };

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    if (saving) return;
    if (!formValid) {
      const message =
        !title.trim()
          ? '请先填写标题'
          : !platform.trim()
            ? '请先填写平台'
            : !urlValid
              ? '请填写完整的 http/https 链接'
              : !whySaved.trim()
                ? '收藏动机不能为空'
                : whyLength > 50
                  ? `收藏动机超出 ${whyLength - 50} 个字，请删减后再保存`
                  : '请先选择一个父目的';
      setError(message);
      return;
    }
    setSaving(true);
    setError('');
    try {
      await onSave({
        parentId: mode === 'create' ? purposeId : undefined,
        title: title.trim(),
        description: description.trim(),
        platform: platform.trim(),
        url: url.trim(),
        whySaved: whySaved.trim(),
      });
    } catch (saveError) {
      setError(saveError instanceof ApiRequestError ? saveError.message : '保存失败，请重试');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal
      title={mode === 'create' ? '留下一条收藏' : '编辑这条收藏'}
      eyebrow={mode === 'create' ? 'NEW COLLECTION' : 'EDIT COLLECTION'}
      description={
        mode === 'edit'
          ? '修改信息不会改变失效状态；链接失效时可单独切换状态。'
          : '链接可以以后再打开，但“为什么留下”值得现在写清楚。'
      }
      size="lg"
      onClose={onClose}
      footer={
        <>
          <span className="footer-note">
            {mode === 'create' ? '保存后出现在父目的末端' : `收藏 ID #${entry?.id ?? ''}`}
          </span>
          <button type="button" className="button button--ghost" onClick={onClose} disabled={saving}>
            取消
          </button>
          <button
            type="button"
            className="button button--primary"
            onClick={() => {
              const form = document.getElementById(formId) as HTMLFormElement | null;
              form?.requestSubmit();
            }}
            disabled={saving}
          >
            {saving ? '保存中…' : mode === 'create' ? '保存到导图' : '保存修改'}
          </button>
        </>
      }
    >
      <form id={formId} className="form-stack" onSubmit={handleSubmit}>
        {mode === 'create' ? (
          <label className="field">
            <span className="field-label">
              父目的
              <span className="field-required">必填</span>
            </span>
            <select
              value={purposeId ?? ''}
              onChange={(event) => setPurposeId(Number(event.target.value))}
              className="select"
            >
              {purposes.length === 0 && <option value="">请先新增一个父目的</option>}
              {purposes.map((purpose) => (
                <option key={purpose.id} value={purpose.id}>
                  {purpose.name}
                </option>
              ))}
            </select>
          </label>
        ) : (
          <div className="edit-context">
            <span className="context-label">所属父目的</span>
            <span className="context-value">{purposeName || '—'}</span>
          </div>
        )}

        <div className="form-grid">
          <label className="field field--wide">
            <span className="field-label">
              标题
              <span className="field-required">必填</span>
              <span className="field-count">{countChars(title)}/120</span>
            </span>
            <input
              value={title}
              onChange={(event) => setTitle(event.target.value)}
              placeholder="这条收藏讲了什么？"
              maxLength={120}
              autoComplete="off"
              data-autofocus
            />
          </label>

          <label className="field">
            <span className="field-label">
              平台
              <span className="field-required">必填</span>
            </span>
            <input
              value={platform}
              onChange={(event) => setPlatform(event.target.value)}
              placeholder="例如：小红书"
              maxLength={40}
              list="platform-suggestions"
              autoComplete="off"
            />
            <datalist id="platform-suggestions">
              {PLATFORM_SUGGESTIONS.map((item) => (
                <option key={item} value={item} />
              ))}
            </datalist>
          </label>

          <div className="field">
            <div className="field-label">
              <label className="field-label-text" htmlFor={linkInputId}>
                链接
                <span className="field-required">必填</span>
              </label>
              {urlValid && (
                <a
                  className="field-inline-link"
                  href={url.trim()}
                  target="_blank"
                  rel="noreferrer"
                  title="在新标签页打开链接"
                >
                  <ExternalLink size={12} />
                  在新标签页打开链接
                </a>
              )}
            </div>
            <input
              id={linkInputId}
              value={url}
              onChange={(event) => setUrl(event.target.value)}
              onBlur={() => setTouched(true)}
              placeholder="https://..."
              maxLength={2048}
              inputMode="url"
              autoComplete="off"
              className={cx(touched && url.length > 0 && !urlValid && 'input-invalid')}
            />
            {touched && url.length > 0 && !urlValid && (
              <span className="field-error">请输入完整的 http/https 链接</span>
            )}
          </div>

          <label className="field field--wide">
            <span className="field-label">
              简介
              <span className="field-optional">选填</span>
              <span className="field-count">{countChars(description)}/500</span>
            </span>
            <textarea
              value={description}
              onChange={(event) => setDescription(event.target.value)}
              placeholder="补充内容要点、作者、时长或适合谁看"
              rows={2}
              maxLength={500}
            />
          </label>
        </div>

        <div className="why-field">
          <div className="why-head">
            <span className="field-label">
              <Target size={15} />
              收藏动机
              <span className="field-required">必填</span>
            </span>
            <span className={cx('char-count', whyTone)}>{whyLength}/50</span>
          </div>
          <textarea
            value={whySaved}
            onChange={(event) => {
              setWhySaved(event.target.value);
              setGenerated(false);
            }}
            placeholder="为什么留下它？解决什么问题？什么场景会再打开？"
            rows={3}
            aria-describedby="why-help"
          />
          <div className="why-meta" id="why-help">
            <span className={cx('why-hint', whyLength > 50 && 'is-over')}>
              {whyLength > 50
                ? `超出 ${whyLength - 50} 个字，请删减后再保存`
                : '写“遇到什么问题时打开”，比“很有用”更容易被搜到'}
            </span>
            <button
              type="button"
              className="ai-draft-button"
              onClick={handleGenerate}
              disabled={!canGenerate}
              title={
                !aiConfigured
                  ? '后端未检测到 DEEPSEEK_API_KEY'
                  : !canGenerate
                    ? '填写标题、平台和父目的后可生成'
                    : '根据已填信息生成草稿'
              }
            >
              {generating ? (
                <LoaderCircle size={15} className="spin" />
              ) : (
                <WandSparkles size={15} />
              )}
              {generating ? '正在想…' : '生成收藏目的'}
              <Sparkles size={12} className="ai-spark" />
            </button>
          </div>
          {generated && (
            <p className="ai-note">
              AI 草稿已填入。建议改成一两句更像“你”的话，之后检索会更准。
            </p>
          )}
          {!aiConfigured && (
            <p className="ai-note ai-note--muted">
              当前后端未配置 AI Key，仍可手动填写收藏动机。
            </p>
          )}
        </div>

        {error && (
          <div className="form-error form-error--block" role="alert">
            <AlertCircle size={16} />
            {error}
          </div>
        )}
      </form>
    </Modal>
  );
}
