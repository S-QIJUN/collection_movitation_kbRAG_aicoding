# API 参考

所有接口都以 `/api` 为前缀，请求和响应均为 `application/json; charset=UTF-8`。本地开发时前端通过 Vite 代理访问后端，因此浏览器端不需要配置跨域地址。

## 约定

- 收藏状态在 JSON 中使用小写：`active` / `invalid`。
- 时间使用 ISO-8601 UTC 字符串，例如 `2026-12-01T06:58:43Z`。
- 校验失败时返回 `400`，错误结构见文末。
- 当前版本没有登录和用户体系，服务默认只监听 `127.0.0.1`。

## 健康检查

`GET /api/health`

```json
{
  "status": "ok",
  "aiConfigured": true,
  "model": "deepseek-chat",
  "stats": {
    "purposeCount": 3,
    "leafCount": 7,
    "activeCount": 6,
    "invalidCount": 1
  },
  "embedding": {
    "enabled": true,
    "ready": true,
    "indexing": false,
    "model": "qwen3-embedding:4b",
    "dimensions": 2560,
    "activeEntries": 6,
    "indexedEntries": 6,
    "staleEntries": 0,
    "totalEmbeddings": 7,
    "processedInRun": 7,
    "totalInRun": 7,
    "failedInRun": 0,
    "lastIndexedAt": "2026-12-01T09:09:40Z"
  }
}
```

`aiConfigured` 只表示后端进程是否读到了 `DEEPSEEK_API_KEY`，不会把 Key 返回给前端。`embedding.ready` 表示当前有效收藏是否都有新鲜向量；`indexing=true` 时问一问仍可用，只是索引尚未完成。

## 获取整棵树

`GET /api/tree`

```json
{
  "root": {
    "id": 1,
    "name": "我的收藏",
    "nodeType": "root",
    "children": [
      {
        "id": 2,
        "name": "面试准备",
        "nodeType": "purpose",
        "parentId": 1,
        "children": [
          {
            "id": 3,
            "name": "JVM 内存模型 10 分钟速记",
            "nodeType": "leaf",
            "parentId": 2,
            "entry": {
              "id": 1,
              "url": "https://example.com/demo/jvm-memory",
              "title": "JVM 内存模型 10 分钟速记",
              "description": "用一张图讲清堆、栈、方法区和程序计数器。",
              "platform": "B站",
              "whySaved": "面试被问内存分区时，快速回忆堆、栈和方法区",
              "status": "active",
              "createdAt": "2026-12-01T06:58:43Z",
              "updatedAt": "2026-12-01T06:58:43Z"
            },
            "children": [],
            "leafCount": 0,
            "invalidLeafCount": 0
          }
        ],
        "leafCount": 3,
        "invalidLeafCount": 1
      }
    ],
    "leafCount": 7,
    "invalidLeafCount": 1
  },
  "stats": {
    "purposeCount": 3,
    "leafCount": 7,
    "activeCount": 6,
    "invalidCount": 1
  }
}
```

## 新增父目的

`POST /api/purpose`

```json
{ "name": "面试准备" }
```

返回 `201 Created` 和新建的 purpose 节点。名称必填，最长 80 个字符。

## 重命名父目的

`PUT /api/purpose/{id}`

```json
{ "name": "求职面试" }
```

## 重命名总结点

`PUT /api/root`

```json
{ "name": "我的第二大脑" }
```

接口草案之外补充的两个编辑接口；总结点始终只有一个。

## 新增叶子收藏

`POST /api/entry`

```json
{
  "parentId": 2,
  "title": "JVM 内存模型 10 分钟速记",
  "description": "用一张图讲清堆、栈、方法区和程序计数器。",
  "platform": "B站",
  "url": "https://example.com/demo/jvm-memory",
  "whySaved": "面试被问内存分区时，快速回忆堆、栈和方法区"
}
```

字段约束：

| 字段 | 必填 | 约束 |
| --- | --- | --- |
| `parentId` | 是 | 必须是已存在的 purpose 节点 |
| `title` | 是 | ≤ 120 字符 |
| `description` | 否 | ≤ 500 字符 |
| `platform` | 是 | ≤ 40 字符 |
| `url` | 是 | 仅支持 `http://` / `https://`，≤ 2048 字符 |
| `whySaved` | 是 | 1–50 字符，后端同时按 Unicode 码点校验 |

新增时在同一个事务里写入 `collection_entry` 和 `tree_node`，返回新建的 leaf 节点（包含 `entry`）。新节点状态固定为 `active`。

## 编辑叶子收藏

`PUT /api/entry/{id}`

路径参数是 **collection entry ID**，不是节点 ID。

```json
{
  "title": "JVM 内存模型速记（更新）",
  "description": "新增了垃圾回收器对比。",
  "platform": "B站",
  "url": "https://example.com/demo/jvm-memory",
  "whySaved": "面试前十分钟复习 JVM 内存分区"
}
```

编辑不会改变状态。失效收藏仍可编辑，之后可通过状态接口恢复。

## 切换有效 / 失效

`PATCH /api/entry/{id}/status`

```json
{ "status": "invalid" }
```

```json
{ "status": "active" }
```

失效节点仍保留在树中，但 `/api/search` 的候选查询只读取 `active`。

## 生成收藏动机

`POST /api/ai/why-saved`

```json
{
  "title": "手机夜景人像怎么拍",
  "description": "讲夜景人像的打光、参数和后期。",
  "platform": "B站",
  "purposeName": "拍照技巧"
}
```

```json
{ "whySaved": "旅行夜拍人像时按此调参数和打光" }
```

不会把 URL 发给模型。模型返回 JSON 后由后端清洗、截断到 50 个字符。未配置 Key 时返回 `503 AI_NOT_CONFIGURED`。

这个接口**不使用 RAG**：不会查询这条收藏之外的其他收藏，也不会读取 embedding。

## 自然语言检索

`POST /api/search`

```json
{ "query": "面试前想快速复习 JVM 内存模型，该看哪条？" }
```

命中：

```json
{
  "matched": true,
  "hit": {
    "nodeId": 3,
    "entryId": 1,
    "title": "JVM 内存模型 10 分钟速记",
    "platform": "B站",
    "whySaved": "面试被问内存分区时，快速回忆堆、栈和方法区",
    "purposeId": 2,
    "purposeName": "面试准备",
    "path": ["我的收藏", "面试准备"],
    "reason": "收藏动机直接对应面试复习场景。",
    "answer": "先看这条速记，再顺着它回忆内存分区。"
  },
  "retrieval": {
    "mode": "hybrid",
    "semanticUsed": true,
    "model": "qwen3-embedding:4b",
    "semanticCandidates": 6,
    "lexicalCandidates": 10,
    "candidateCount": 10
  }
}
```

当 Ollama 不可用或还没有任何新鲜向量时，`retrieval.mode` 会退化为 `lexical`，`semanticUsed=false`，搜索仍然返回关键词检索结果。

未命中：

```json
{
  "matched": false,
  "message": "这次没找到真正贴合的收藏。可以换个更具体的说法，或先添加一条。"
}
```

检索流程：

1. 从数据库读取所有 `active` leaf，完全不加载失效条目。
2. 用父目的、标题、收藏动机、简介、平台做中文 n-gram 与英文关键词排名。
3. 取新鲜 embedding，把问题用 `qwen3-embedding:4b` 转成向量，计算余弦语义排名。
4. 对两种排名做加权 RRF 融合，取 Top 10；Ollama 不可用时直接使用关键词排名。
5. 把问题与候选交给 DeepSeek，要求返回至多 1 条最贴合收藏；模型可以明确返回“不匹配”。
6. 后端校验模型返回的 entry ID 必须属于候选集合，再映射回节点 ID 和路径。
7. 前端收到命中后同时高亮 leaf 与 purpose，并滚动到可见区域。

`nodeId` 用于前端定位，`entryId` 用于编辑与状态切换。

## Embedding 状态与重建

`GET /api/embeddings/status`

```json
{
  "enabled": true,
  "ready": true,
  "indexing": false,
  "model": "qwen3-embedding:4b",
  "dimensions": 2560,
  "activeEntries": 6,
  "indexedEntries": 6,
  "staleEntries": 0,
  "totalEmbeddings": 7,
  "processedInRun": 7,
  "totalInRun": 7,
  "failedInRun": 0,
  "lastIndexedAt": "2026-12-01T09:09:40Z"
}
```

`POST /api/embeddings/reindex`

```json
{ "force": true }
```

返回 `202 Accepted`：

```json
{ "accepted": true, "force": true }
```

`force=false` 时只补齐缺失/过期向量；`force=true` 时重算全部叶子收藏。重建在后台执行，可通过 `GET /api/embeddings/status` 查看进度。

## 错误结构

```json
{
  "code": "VALIDATION_ERROR",
  "message": "收藏动机不能超过 50 个字符",
  "fieldErrors": {
    "whySaved": "收藏动机不能超过 50 个字符"
  },
  "timestamp": "2026-12-01T06:58:43Z"
}
```

常见错误码：

| HTTP | code | 含义 |
| --- | --- | --- |
| 400 | `VALIDATION_ERROR` | 字段缺失或超长 |
| 400 | `INVALID_URL` | 链接不是合法的 http/https 地址 |
| 404 | `NOT_FOUND` | 条目或节点不存在 |
| 502 | `AI_UNAVAILABLE` | DeepSeek 请求失败 |
| 502 | `AI_RESPONSE_INVALID` | 模型返回的 JSON/ID 不合法 |
| 503 | `AI_NOT_CONFIGURED` | 后端进程没有读到 Key |
