import { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowUpRight,
  ChevronDown,
  ChevronRight,
  ExternalLink,
  Maximize2,
  Minimize2,
  Minus,
  Pencil,
  Plus,
  Power,
  Quote,
  RotateCcw,
} from 'lucide-react';
import type { FocusTarget, TreeNode } from '../types';
import { cx, formatRelativeDate, purposeAccent } from '../utils';

interface MindMapProps {
  root: TreeNode;
  collapsedPurposes: Set<number>;
  focus: FocusTarget | null;
  onTogglePurpose: (purposeId: number) => void;
  onExpandAll: () => void;
  onCollapseAll: () => void;
  onAddPurpose: () => void;
  onAddLeaf: (purposeId: number) => void;
  onEditPurpose: (purpose: TreeNode) => void;
  onEditRoot: () => void;
  onEditEntry: (leaf: TreeNode) => void;
  onToggleStatus: (leaf: TreeNode) => void;
  onClearFocus: () => void;
}

const PAD_X = 52;
const PAD_Y = 64;
const ROOT_W = 228;
const ROOT_H = 124;
const PURPOSE_W = 238;
const PURPOSE_H = 92;
const LEAF_W = 356;
const LEAF_H = 154;
const ADD_H = 58;
const GAP_X = 98;
const GAP_Y = 18;
const PURPOSE_GAP = 36;

interface NodePosition {
  x: number;
  y: number;
  w: number;
  h: number;
}

interface LeafPosition extends NodePosition {
  leaf: TreeNode | null;
  add: boolean;
}

interface PurposeLayout extends NodePosition {
  purpose: TreeNode;
  index: number;
  accent: string;
  leaves: LeafPosition[];
}

function buildPath(x1: number, y1: number, x2: number, y2: number): string {
  const mid = (x1 + x2) / 2;
  return `M ${x1} ${y1} C ${mid} ${y1}, ${mid} ${y2}, ${x2} ${y2}`;
}

export function MindMap({
  root,
  collapsedPurposes,
  focus,
  onTogglePurpose,
  onExpandAll,
  onCollapseAll,
  onAddPurpose,
  onAddLeaf,
  onEditPurpose,
  onEditRoot,
  onEditEntry,
  onToggleStatus,
  onClearFocus,
}: MindMapProps) {
  const viewportRef = useRef<HTMLDivElement>(null);
  const nodeRefs = useRef<Map<number, HTMLElement>>(new Map());
  const fittedRef = useRef(false);
  const [zoom, setZoom] = useState(0.95);
  const purposes = root.children;

  const layout = useMemo(() => {
    const purposeLayouts: PurposeLayout[] = [];
    let cursor = PAD_Y;

    purposes.forEach((purpose, index) => {
      const collapsed = collapsedPurposes.has(purpose.id);
      const leafBlockHeight = collapsed
        ? 0
        : purpose.children.length * LEAF_H +
          purpose.children.length * GAP_Y +
          ADD_H;
      const blockHeight = collapsed ? PURPOSE_H : Math.max(PURPOSE_H, leafBlockHeight);
      const blockTop = cursor;
      const purposeY = blockTop + (blockHeight - PURPOSE_H) / 2;
      const leaves: LeafPosition[] = [];

      let leafTop = blockTop + (blockHeight - leafBlockHeight) / 2;
      if (!collapsed) {
        purpose.children.forEach((leaf) => {
          leaves.push({
            x: PAD_X + ROOT_W + GAP_X + PURPOSE_W + GAP_X,
            y: leafTop,
            w: LEAF_W,
            h: LEAF_H,
            leaf,
            add: false,
          });
          leafTop += LEAF_H + GAP_Y;
        });
        leaves.push({
          x: PAD_X + ROOT_W + GAP_X + PURPOSE_W + GAP_X,
          y: leafTop,
          w: LEAF_W,
          h: ADD_H,
          leaf: null,
          add: true,
        });
      }

      purposeLayouts.push({
        purpose,
        index,
        accent: purposeAccent(index),
        x: PAD_X + ROOT_W + GAP_X,
        y: purposeY,
        w: PURPOSE_W,
        h: PURPOSE_H,
        leaves,
      });

      cursor += blockHeight + PURPOSE_GAP;
    });

    const totalHeight = purposes.length > 0 ? cursor - PURPOSE_GAP + PAD_Y : 560;
    const rootY =
      purposeLayouts.length > 0
        ? Math.max(
            PAD_Y,
            purposeLayouts[0].y + PURPOSE_H / 2 - ROOT_H / 2,
          )
        : 260;

    return {
      root: { x: PAD_X, y: Math.max(PAD_Y, rootY), w: ROOT_W, h: ROOT_H },
      purposes: purposeLayouts,
      width: PAD_X + ROOT_W + GAP_X + PURPOSE_W + GAP_X + LEAF_W + PAD_X,
      height: Math.max(560, totalHeight, rootY + ROOT_H + PAD_Y),
    };
  }, [purposes, collapsedPurposes]);

  const focusPurposeId = focus?.purposeId;
  const focusNodeId = focus?.nodeId;

  const fitToWidth = () => {
    const viewport = viewportRef.current;
    if (!viewport) return;
    const available = viewport.clientWidth - 56;
    const next = Math.min(1, Math.max(0.62, available / layout.width));
    setZoom(Math.round(next * 20) / 20);
  };

  useEffect(() => {
    if (fittedRef.current) return;
    const timer = window.setTimeout(() => {
      fittedRef.current = true;
      fitToWidth();
    }, 80);
    return () => window.clearTimeout(timer);
  }, [layout.width]);

  useEffect(() => {
    if (!focus) return;
    const viewport = viewportRef.current;
    const element = nodeRefs.current.get(focus.nodeId);
    if (!viewport || !element) return;

    const timer = window.setTimeout(() => {
      const scaledWidth = element.offsetWidth * zoom;
      const scaledHeight = element.offsetHeight * zoom;
      const targetLeft =
        element.offsetLeft * zoom + scaledWidth / 2 - viewport.clientWidth / 2;
      const targetTop =
        element.offsetTop * zoom + scaledHeight / 2 - viewport.clientHeight / 2;
      viewport.scrollTo({
        left: Math.max(0, targetLeft),
        top: Math.max(0, targetTop),
        behavior: 'smooth',
      });
    }, 90);
    return () => window.clearTimeout(timer);
  }, [focus, zoom, layout]);

  const registerNode = (id: number, element: HTMLElement | null) => {
    if (element) nodeRefs.current.set(id, element);
    else nodeRefs.current.delete(id);
  };

  const setZoomClamped = (value: number) => {
    setZoom(Math.min(1.3, Math.max(0.55, Math.round(value * 100) / 100)));
  };

  const allCollapsed =
    purposes.length > 0 && purposes.every((purpose) => collapsedPurposes.has(purpose.id));

  return (
    <section className="map-pane" aria-label="收藏地图">
      <div className="map-toolbar">
        <div className="map-heading">
          <p className="eyebrow">THE MAP · 收藏地图</p>
          <div className="map-title-row">
            <h1>{root.name}</h1>
            <span className="map-count">{root.leafCount} 条收藏</span>
          </div>
          <p className="map-subtitle">从用途出发，找到当时留下的那一条。</p>
        </div>
        <div className="map-actions">
          <div className="segmented-actions" role="group" aria-label="展开折叠">
            <button
              type="button"
              className="tool-button"
              onClick={onExpandAll}
              title="展开所有父目的"
              disabled={purposes.length === 0}
            >
              <Maximize2 size={15} />
              <span>展开</span>
            </button>
            <button
              type="button"
              className="tool-button"
              onClick={onCollapseAll}
              title="折叠所有父目的"
              disabled={purposes.length === 0 || allCollapsed}
            >
              <Minimize2 size={15} />
              <span>折叠</span>
            </button>
          </div>
          <div className="zoom-actions" role="group" aria-label="缩放">
            <button
              type="button"
              className="icon-button"
              onClick={() => setZoomClamped(zoom - 0.1)}
              aria-label="缩小"
              title="缩小"
            >
              <Minus size={16} />
            </button>
            <button
              type="button"
              className="zoom-value"
              onClick={fitToWidth}
              title="适应窗口"
            >
              {Math.round(zoom * 100)}%
            </button>
            <button
              type="button"
              className="icon-button"
              onClick={() => setZoomClamped(zoom + 0.1)}
              aria-label="放大"
              title="放大"
            >
              <Plus size={16} />
            </button>
            <button
              type="button"
              className="icon-button"
              onClick={fitToWidth}
              aria-label="适应窗口"
              title="适应窗口"
            >
              <RotateCcw size={15} />
            </button>
          </div>
        </div>
      </div>

      <div className="map-viewport" ref={viewportRef} onClick={onClearFocus}>
        <div
          className="map-scaler"
          style={{ width: layout.width * zoom, height: layout.height * zoom }}
        >
          <div
            className="map-canvas"
            style={{
              width: layout.width,
              height: layout.height,
              transform: `scale(${zoom})`,
            }}
          >
            <svg
              className="map-links"
              width={layout.width}
              height={layout.height}
              aria-hidden="true"
            >
              {layout.purposes.map((purposeLayout) => {
                const isFocusedPurpose = focusPurposeId === purposeLayout.purpose.id;
                return (
                  <path
                    key={`root-${purposeLayout.purpose.id}`}
                    d={buildPath(
                      layout.root.x + layout.root.w,
                      layout.root.y + layout.root.h / 2,
                      purposeLayout.x,
                      purposeLayout.y + purposeLayout.h / 2,
                    )}
                    className={cx('tree-link', isFocusedPurpose && 'tree-link--focused')}
                    style={isFocusedPurpose ? undefined : { stroke: purposeLayout.accent }}
                  />
                );
              })}

              {layout.purposes.flatMap((purposeLayout) =>
                purposeLayout.leaves.map((leafPosition) => {
                  const isFocusedLeaf =
                    leafPosition.leaf !== null && focusNodeId === leafPosition.leaf.id;
                  const isInvalid =
                    leafPosition.leaf?.entry?.status === 'invalid';
                  return (
                    <path
                      key={`leaf-${purposeLayout.purpose.id}-${leafPosition.leaf?.id ?? 'add'}`}
                      d={buildPath(
                        purposeLayout.x + purposeLayout.w,
                        purposeLayout.y + purposeLayout.h / 2,
                        leafPosition.x,
                        leafPosition.y + leafPosition.h / 2,
                      )}
                      className={cx(
                        'tree-link',
                        isFocusedLeaf && 'tree-link--focused',
                        isInvalid && 'tree-link--invalid',
                        leafPosition.add && 'tree-link--dashed',
                      )}
                      style={isFocusedLeaf ? undefined : { stroke: purposeLayout.accent }}
                    />
                  );
                }),
              )}
            </svg>

            <article
              ref={(element) => registerNode(root.id, element)}
              className={cx('node-card', 'root-card')}
              style={{
                left: layout.root.x,
                top: layout.root.y,
                width: layout.root.w,
                height: layout.root.h,
              }}
              onClick={(event) => {
                event.stopPropagation();
                onClearFocus();
              }}
            >
              <div className="root-card-glow" aria-hidden="true" />
              <div className="root-topline">
                <span className="node-kicker">SUMMARY NODE</span>
                <div className="root-topline-actions">
                  <button
                    type="button"
                    className="node-icon-button node-icon-button--light root-add-button"
                    onClick={(event) => {
                      event.stopPropagation();
                      onAddPurpose();
                    }}
                    title="在总结点下新增父目的"
                    aria-label="新增父目的"
                  >
                    <Plus size={15} />
                  </button>
                  <button
                    type="button"
                    className="node-icon-button node-icon-button--light"
                    onClick={(event) => {
                      event.stopPropagation();
                      onEditRoot();
                    }}
                    title="重命名总结点"
                    aria-label="重命名总结点"
                  >
                    <Pencil size={14} />
                  </button>
                </div>
              </div>
              <h2>{root.name}</h2>
              <div className="root-stats">
                <span>{root.children.length} 个目的</span>
                <i />
                <span>{root.leafCount} 条收藏</span>
              </div>
            </article>

            {purposes.length === 0 && (
              <div
                className="map-empty-card"
                style={{
                  left: layout.root.x + layout.root.w + GAP_X,
                  top: layout.root.y - 26,
                }}
                onClick={(event) => event.stopPropagation()}
              >
                <span className="empty-index">01</span>
                <h3>先给收藏一个“用途”</h3>
                <p>比如「面试准备」「旅行拍照」。父目的是你以后提问时的第一条线索。</p>
                <button type="button" className="button button--primary" onClick={onAddPurpose}>
                  <Plus size={15} /> 新增第一个父目的
                </button>
              </div>
            )}

            {layout.purposes.map((purposeLayout) => {
              const { purpose } = purposeLayout;
              const collapsed = collapsedPurposes.has(purpose.id);
              const isFocused = focusPurposeId === purpose.id;
              const activeCount = purpose.leafCount - purpose.invalidLeafCount;
              return (
                <div key={purpose.id}>
                  <article
                    ref={(element) => registerNode(purpose.id, element)}
                    className={cx(
                      'node-card',
                      'purpose-card',
                      isFocused && 'node-card--focused',
                      collapsed && 'purpose-card--collapsed',
                    )}
                    style={{
                      left: purposeLayout.x,
                      top: purposeLayout.y,
                      width: purposeLayout.w,
                      height: purposeLayout.h,
                      ['--branch' as string]: purposeLayout.accent,
                    }}
                    onClick={(event) => {
                      event.stopPropagation();
                      onClearFocus();
                    }}
                  >
                    <button
                      type="button"
                      className="collapse-handle"
                      onClick={(event) => {
                        event.stopPropagation();
                        onTogglePurpose(purpose.id);
                      }}
                      title={collapsed ? '展开这个父目的' : '折叠这个父目的'}
                      aria-label={collapsed ? '展开这个父目的' : '折叠这个父目的'}
                      aria-expanded={!collapsed}
                    >
                      {collapsed ? <ChevronRight size={15} /> : <ChevronDown size={15} />}
                    </button>
                    <span className="purpose-number">
                      {String(purposeLayout.index + 1).padStart(2, '0')}
                    </span>
                    <div className="purpose-content">
                      <h3>{purpose.name}</h3>
                      <p>
                        {purpose.leafCount} 条
                        {purpose.invalidLeafCount > 0 && (
                          <span className="invalid-inline"> · {purpose.invalidLeafCount} 失效</span>
                        )}
                        {purpose.leafCount === 0 && <span> · 暂无收藏</span>}
                      </p>
                    </div>
                    <div className="node-actions">
                      <button
                        type="button"
                        className="node-icon-button"
                        onClick={(event) => {
                          event.stopPropagation();
                          onAddLeaf(purpose.id);
                        }}
                        title="在这个父目的下新增收藏"
                        aria-label="新增收藏"
                      >
                        <Plus size={15} />
                      </button>
                      <button
                        type="button"
                        className="node-icon-button"
                        onClick={(event) => {
                          event.stopPropagation();
                          onEditPurpose(purpose);
                        }}
                        title="重命名父目的"
                        aria-label="重命名父目的"
                      >
                        <Pencil size={14} />
                      </button>
                    </div>
                    <span className="purpose-count-badge">{activeCount}</span>
                  </article>

                  {purposeLayout.leaves.map((leafPosition) => {
                    if (leafPosition.add || !leafPosition.leaf) {
                      return (
                        <button
                          type="button"
                          key={`add-${purpose.id}`}
                          className="node-card add-leaf-card"
                          style={{
                            left: leafPosition.x,
                            top: leafPosition.y,
                            width: leafPosition.w,
                            height: leafPosition.h,
                          }}
                          onClick={(event) => {
                            event.stopPropagation();
                            onAddLeaf(purpose.id);
                          }}
                        >
                          <Plus size={15} />
                          <span>添加一条收藏</span>
                          <small>连接「{purpose.name}」</small>
                        </button>
                      );
                    }

                    const leaf = leafPosition.leaf;
                    const entry = leaf.entry;
                    const invalid = entry?.status === 'invalid';
                    const leafFocused = focusNodeId === leaf.id;
                    return (
                      <article
                        key={leaf.id}
                        ref={(element) => registerNode(leaf.id, element)}
                        className={cx(
                          'node-card',
                          'leaf-card',
                          invalid && 'leaf-card--invalid',
                          leafFocused && 'node-card--focused leaf-card--focused',
                        )}
                        style={{
                          left: leafPosition.x,
                          top: leafPosition.y,
                          width: leafPosition.w,
                          height: leafPosition.h,
                          ['--branch' as string]: purposeLayout.accent,
                        }}
                        onClick={(event) => {
                          event.stopPropagation();
                          onClearFocus();
                        }}
                      >
                        <div className="leaf-topline">
                          <span className="platform-chip">{entry?.platform ?? '未填写平台'}</span>
                          <span className={cx('status-pill', invalid && 'status-pill--invalid')}>
                            <i />
                            {invalid ? '已失效' : '有效'}
                          </span>
                          <div className="node-actions leaf-actions">
                            <button
                              type="button"
                              className="node-icon-button"
                              onClick={(event) => {
                                event.stopPropagation();
                                onEditEntry(leaf);
                              }}
                              title="编辑收藏"
                              aria-label="编辑收藏"
                            >
                              <Pencil size={14} />
                            </button>
                            <button
                              type="button"
                              className={cx(
                                'node-icon-button',
                                invalid && 'node-icon-button--restore',
                              )}
                              onClick={(event) => {
                                event.stopPropagation();
                                onToggleStatus(leaf);
                              }}
                              title={invalid ? '恢复为有效' : '标记为失效'}
                              aria-label={invalid ? '恢复为有效' : '标记为失效'}
                            >
                              <Power size={14} />
                            </button>
                          </div>
                        </div>
                        <h4 title={entry?.title}>{entry?.title ?? leaf.name}</h4>
                        <p className="leaf-why" title={entry?.whySaved}>
                          <Quote size={12} aria-hidden />
                          <span>{entry?.whySaved}</span>
                        </p>
                        <div className="leaf-footer">
                          <span>{entry ? formatRelativeDate(entry.updatedAt) : ''}</span>
                          {entry && (
                            <a
                              href={entry.url}
                              target="_blank"
                              rel="noreferrer"
                              onClick={(event) => event.stopPropagation()}
                              title="打开原始链接"
                            >
                              打开 <ArrowUpRight size={12} />
                            </a>
                          )}
                        </div>
                      </article>
                    );
                  })}
                </div>
              );
            })}
          </div>
        </div>
      </div>

      <div className="map-legend">
        <span><i className="legend-dot legend-dot--active" /> 有效收藏</span>
        <span><i className="legend-dot legend-dot--invalid" /> 失效收藏 · 不参与检索</span>
        <span className="legend-mobile-hint">左右滑动查看完整导图</span>
        <span className="legend-note">点击节点空白处可取消高亮</span>
      </div>
    </section>
  );
}
