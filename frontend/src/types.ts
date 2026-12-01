export type NodeType = 'root' | 'purpose' | 'leaf';
export type EntryStatus = 'active' | 'invalid';

export interface CollectionEntry {
  id: number;
  url: string;
  title: string;
  description?: string;
  platform: string;
  whySaved: string;
  status: EntryStatus;
  createdAt: string;
  updatedAt: string;
}

export interface TreeNode {
  id: number;
  name: string;
  nodeType: NodeType;
  parentId?: number;
  entry?: CollectionEntry;
  children: TreeNode[];
  leafCount: number;
  invalidLeafCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface TreeStats {
  purposeCount: number;
  leafCount: number;
  activeCount: number;
  invalidCount: number;
}

export interface TreeResponse {
  root: TreeNode;
  stats: TreeStats;
}

export interface EmbeddingStatus {
  enabled: boolean;
  ready: boolean;
  indexing: boolean;
  model: string;
  dimensions: number;
  activeEntries: number;
  indexedEntries: number;
  staleEntries: number;
  totalEmbeddings: number;
  processedInRun: number;
  totalInRun: number;
  failedInRun: number;
  lastIndexedAt?: string;
  lastError?: string;
}

export interface HealthResponse {
  status: string;
  aiConfigured: boolean;
  model: string;
  stats: TreeStats;
  embedding?: EmbeddingStatus;
}

export interface SearchHit {
  nodeId: number;
  entryId: number;
  title: string;
  platform: string;
  whySaved: string;
  purposeId: number;
  purposeName: string;
  path: string[];
  reason: string;
  answer: string;
}

export interface RetrievalInfo {
  mode: 'hybrid' | 'lexical' | string;
  semanticUsed: boolean;
  model: string;
  semanticCandidates: number;
  lexicalCandidates: number;
  candidateCount: number;
}

export interface SearchResponse {
  matched: boolean;
  hit?: SearchHit;
  message?: string;
  retrieval?: RetrievalInfo;
}

export interface EntryInput {
  parentId?: number;
  title: string;
  description: string;
  platform: string;
  url: string;
  whySaved: string;
}

export interface WhySavedInput {
  title: string;
  description: string;
  platform: string;
  purposeName: string;
}

export interface FocusTarget {
  nodeId: number;
  purposeId: number;
  nonce: number;
}
