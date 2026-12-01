import type {
  EntryInput,
  EntryStatus,
  HealthResponse,
  SearchResponse,
  TreeResponse,
  TreeNode,
  WhySavedInput,
} from './types';

const API_BASE = import.meta.env.VITE_API_BASE ?? '';

export class ApiRequestError extends Error {
  readonly status: number;
  readonly code?: string;
  readonly fieldErrors?: Record<string, string>;

  constructor(
    message: string,
    status = 0,
    code?: string,
    fieldErrors?: Record<string, string>,
  ) {
    super(message);
    this.name = 'ApiRequestError';
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

interface RequestOptions extends Omit<RequestInit, 'body'> {
  body?: unknown;
  timeoutMs?: number;
}

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { body, timeoutMs = 30_000, headers, ...rest } = options;
  const controller = new AbortController();
  const timer = window.setTimeout(() => controller.abort(), timeoutMs);

  try {
    const response = await fetch(`${API_BASE}${path}`, {
      ...rest,
      signal: controller.signal,
      headers: {
        Accept: 'application/json',
        ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
        ...headers,
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    });

    const raw = await response.text();
    let payload: unknown = undefined;
    if (raw) {
      try {
        payload = JSON.parse(raw);
      } catch {
        payload = { message: raw };
      }
    }

    if (!response.ok) {
      const errorPayload = (payload ?? {}) as {
        message?: string;
        code?: string;
        fieldErrors?: Record<string, string>;
      };
      throw new ApiRequestError(
        errorPayload.message || `请求失败（HTTP ${response.status}）`,
        response.status,
        errorPayload.code,
        errorPayload.fieldErrors,
      );
    }

    return payload as T;
  } catch (error) {
    if (error instanceof ApiRequestError) {
      throw error;
    }
    if (error instanceof DOMException && error.name === 'AbortError') {
      throw new ApiRequestError('请求超时了，请检查网络或稍后重试');
    }
    throw new ApiRequestError(
      error instanceof Error ? error.message : '网络连接失败，请确认后端已启动',
    );
  } finally {
    window.clearTimeout(timer);
  }
}

export const api = {
  getTree: () => request<TreeResponse>('/api/tree'),

  getHealth: () => request<HealthResponse>('/api/health', { timeoutMs: 10_000 }),

  createPurpose: (name: string) =>
    request<TreeNode>('/api/purpose', { method: 'POST', body: { name } }),

  renamePurpose: (id: number, name: string) =>
    request<TreeNode>(`/api/purpose/${id}`, { method: 'PUT', body: { name } }),

  renameRoot: (name: string) =>
    request<TreeNode>('/api/root', { method: 'PUT', body: { name } }),

  createEntry: (input: EntryInput) =>
    request<TreeNode>('/api/entry', {
      method: 'POST',
      body: {
        parentId: input.parentId,
        title: input.title,
        description: input.description,
        platform: input.platform,
        url: input.url,
        whySaved: input.whySaved,
      },
    }),

  updateEntry: (id: number, input: Omit<EntryInput, 'parentId'>) =>
    request<TreeNode>(`/api/entry/${id}`, {
      method: 'PUT',
      body: {
        title: input.title,
        description: input.description,
        platform: input.platform,
        url: input.url,
        whySaved: input.whySaved,
      },
    }),

  updateEntryStatus: (id: number, status: EntryStatus) =>
    request<TreeNode>(`/api/entry/${id}/status`, {
      method: 'PATCH',
      body: { status },
    }),

  generateWhySaved: (input: WhySavedInput) =>
    request<{ whySaved: string }>('/api/ai/why-saved', {
      method: 'POST',
      body: input,
      timeoutMs: 75_000,
    }),

  search: (query: string) =>
    request<SearchResponse>('/api/search', {
      method: 'POST',
      body: { query },
      timeoutMs: 80_000,
    }),
};
