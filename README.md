# 留因 · 收藏动机知识库

> 收藏不是囤积，是给未来的自己留一条召回线索。

一个单用户的 Web 收藏知识库：在「父目的」下保存跨平台链接，写下（或让 AI 起草）不超过 50 字的收藏动机；以横向思维导图组织；用自然语言提问时，AI 只挑出最贴合的 **一条**，并同时点亮叶子收藏和它的父目的；失效链接保留、置灰、不参与检索。

![收藏地图与 AI 检索](docs/screenshots/overview.png)

## 为什么做它

我们通常因为「怕错过」而收藏，却因为「不知道看哪个」而重新搜索。夹子名只回答“放在哪”，收藏动机才回答“什么时候会再用到”。

这个项目把收藏动机当成一等数据：

- **可触发**：每条收藏都必须写清使用场景，而不是只有标题。
- **可检索**：自然语言问题 → 粗筛 → AI 重排 → 只返回最贴合的一条。
- **可信**：失效节点不进入候选，不会用过期链接污染召回。
- **可定位**：结果不只是文字，而是导图上的节点、父目的路径和高亮。

## 已实现

- 系统首次启动创建唯一总结点「我的收藏」。
- 总结点 → 父目的 → 叶子收藏的三层横向思维导图，支持展开 / 折叠、缩放、适应窗口。
- 新增、重命名父目的；重命名总结点；所有节点信息可编辑。
- 新增收藏弹窗：标题、简介、平台、链接、收藏动机；可选 AI 生成动机草稿。
- 收藏动机前后端双重校验，必填且 ≤ 50 字。
- DeepSeek 自然语言检索：有效节点粗筛 → LLM 重排 → 返回 1 条 + 父目的路径 + 理由 + 节点 ID。
- 前端自动展开路径、滚动到目标，并同时高亮叶子和父目的。
- 无候选 / AI 判定不匹配时不高亮，给出换说法或先添加的提示。
- 手动标记失效 / 恢复，状态可逆；失效节点灰色、虚线、不参与检索。
- 本机 MySQL 持久化，数据默认写入 `collection_kb` 数据库。
- 本地 Ollama `qwen3-embedding:4b` 语义索引 + 关键词混合召回；语义服务不可用时自动退回关键词检索。
- AI 未配置或调用失败时有明确错误提示，手动编辑仍可用。

### 检索与定位

提问后只返回一条最贴合收藏，同时点亮叶子节点与对应父目的，并自动展开、滚动到可见区域。

![AI 检索与导图定位](docs/screenshots/search.png)

### 留下收藏动机

弹窗可以手动写，也可以让 AI 根据标题、简介、平台和父目的起草 ≤50 字的动机，再改成自己的话。

![新增收藏与 AI 动机草稿](docs/screenshots/entry-modal.png)

移动端将 AI 侧栏切换为全屏面板，导图可横向滑动查看。


## 技术栈

| 层 | 选型 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3.3.5、Spring Web、Spring Data JPA、Bean Validation |
| 数据库 | MySQL 8+ / 9.x（本机 9.2.0），utf8mb4，JPA 自动建表 |
| Embedding | 本机 Ollama `qwen3-embedding:4b`，2,560 维，归一化后存 MySQL |
| 检索 | 中文 n-gram 关键词 + 语义余弦，加权 RRF 融合，DeepSeek 重排 |
| AI | DeepSeek `deepseek-chat`，JSON 输出，服务端校验与截断 |
| 前端 | React 18、TypeScript、Vite 5、Lucide 图标 |
| 导图 | 自研布局 + SVG 贝塞尔连接线，无重型图形依赖 |
| 测试 | JUnit 5 + MockMvc + Mockito，测试使用 H2 内存库；前端 TypeScript 严格类型检查与生产构建 |

## 快捷启动

### 重要：不要直接 `javac` 运行入口类

这是标准的 Maven + Spring Boot 多模块工程，入口类依赖 `target/classes` 和 Maven 下载的 Spring Boot 依赖。直接在 VS Code 里对 `CollectionMotivationApplication.java` 执行：

```text
javac CollectionMotivationApplication.java
java CollectionMotivationApplication
```

只会编译一个文件，必然出现 `程序包 org.springframework.boot不存在`。请使用 Maven 启动，或直接使用本项目的启动脚本/任务。

### 0. 前置条件

- JDK 17+
- Maven 3.9+
- Node.js 18+
- MySQL 8+ 或 9.x，且 `127.0.0.1:3306` 可连接
- Ollama 正在运行，并已安装 `qwen3-embedding:4b`（语义检索用）

### 1. 一键启动（推荐）

在项目根目录执行：

```powershell
powershell -ExecutionPolicy Bypass -File run-dev.ps1
```

脚本会各开一个 PowerShell 窗口启动后端和前端，并在端口已占用时跳过重复启动。

VS Code 也可以使用 `终端 → 运行任务 → Dev: start backend and frontend`，或分别运行 `Backend: Spring Boot` / `Frontend: Vite`。项目内置的 `.vscode` 配置会把 Java 的 Code Runner 命令改为调用后端启动脚本，不会再执行单文件 `javac`。

请把 `collectionMotivationKB` 作为 VS Code 工作区根目录打开，这样 Code Runner 才能找到 `scripts/run-backend.ps1`。

### 2. 确认 MySQL 与 API Key

默认数据库为 `collection_kb`，数据源已按本机账号配置在 `backend/src/main/resources/application.yml`，可用 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 环境变量覆盖。

如果数据库还不存在，先手动建库（推荐显式指定 utf8mb4）：

```powershell
mysql -h 127.0.0.1 -P 3306 -u root -p -e "CREATE DATABASE IF NOT EXISTS collection_kb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

即使不手动执行，JDBC URL 里的 `createDatabaseIfNotExist=true` 也会尝试自动建库，但显式建库可以确保字符集为 utf8mb4，避免 emoji 等字符丢失。

后端从**进程环境变量**读取 `DEEPSEEK_API_KEY`，不会把 Key 写入代码或配置文件。如果当前终端还读不到用户级变量，可以只在本终端继承一次：

```powershell
$env:DEEPSEEK_API_KEY = [Environment]::GetEnvironmentVariable('DEEPSEEK_API_KEY', 'User')
```

### 3. 分步启动后端

推荐直接使用脚本，它会自动从用户环境继承 Key、寻找 JDK 17 并启动 Maven：

```powershell
powershell -ExecutionPolicy Bypass -File scripts/run-backend.ps1
```

也可以手动执行，但必须先确保 `JAVA_HOME` 指向 JDK 17：

```powershell
$env:JAVA_HOME = 'D:\laboratory\tool\jdk 17.0.12'
cd backend
mvn spring-boot:run
```

当前机器的 `JAVA_HOME` 实际仍指向 JDK 8（尽管 `java` 命令是 17），所以直接运行 `mvn` 前必须显式切换，否则 Maven 会用 JDK 8 编译并失败。`run-backend.ps1` 会自动处理这一点。

后端默认监听 `http://127.0.0.1:8080`。健康检查：

```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/health
```

### 4. 启动前端

另开一个终端：

```powershell
powershell -ExecutionPolicy Bypass -File scripts/run-frontend.ps1
```

或手动：

```powershell
cd frontend
npm install
npm run dev
```

打开 `http://127.0.0.1:5173`。Vite 会把 `/api` 代理到 8080，前后端不需要额外配置跨域。

### 5. 可选：写入演示数据

后端启动后，在项目根目录执行：

```powershell
powershell -ExecutionPolicy Bypass -File scripts/seed-demo.ps1
```

会写入 3 个父目的、7 条收藏，其中 1 条被标记为失效，用来演示灰色状态和检索隔离。收藏库非空时脚本会拒绝重复执行。

### 6. 可选：查看 MySQL 数据

```powershell
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 collection_kb
```

常用查询：

```sql
SELECT id, title, platform, why_saved, status FROM collection_entry;
SELECT id, name, parent_id, node_type, entry_id FROM tree_node ORDER BY id;
SELECT entry_id, model, dimensions, content_hash, LENGTH(vector) AS vector_bytes
FROM entry_embedding;
SHOW CREATE TABLE entry_embedding;
```

参考 DDL 见根目录的 [`collection_entry.sql`](collection_entry.sql)、[`tree_node.sql`](tree_node.sql) 和 [`entry_embedding.sql`](entry_embedding.sql)。

## 配置

| 位置 | 变量 | 默认值 | 说明 |
| --- | --- | --- | --- |
| 后端环境 | `DEEPSEEK_API_KEY` | 空 | 必填，缺失时 AI 生成和检索返回 503 |
| 后端环境 | `DB_URL` | `jdbc:mysql://127.0.0.1:3306/collection_kb?...` | 数据源地址，可指向其他 MySQL |
| 后端环境 | `DB_USERNAME` | `root` | 数据库用户 |
| 后端环境 | `DB_PASSWORD` | 已在 `application.yml` 中写入本机密码 | 建议改用环境变量，不把密码提交到仓库 |
| 后端环境 | `EMBEDDING_ENABLED` | `true` | 是否启用语义检索 |
| 后端环境 | `EMBEDDING_BASE_URL` | `http://127.0.0.1:11434` | Ollama 地址 |
| 后端环境 | `EMBEDDING_MODEL` | `qwen3-embedding:4b` | 本机 embedding 模型 |
| 后端环境 | `EMBEDDING_DIMENSIONS` | `2560` | 向量维度，更换模型时需要同步 |
| `backend/src/main/resources/application.yml` | `app.ai.base-url` | `https://api.deepseek.com` | DeepSeek API 地址 |
| 同上 | `app.ai.model` | `deepseek-chat` | 模型名 |
| 同上 | `app.ai.max-search-candidates` | `10` | 粗排/融合后交给 LLM 的最大候选数 |
| 同上 | `app.embedding.startup-backfill` | `true` | 启动后是否后台补齐失效索引 |
| 同上 | `server.port` | `8080` | 后端端口 |
| 前端环境 | `VITE_API_BASE` | 空 | 需要直连其他后端地址时设置，例如 `http://127.0.0.1:8080` |

数据库表由 Hibernate 在启动时自动创建/更新（`spring.jpa.hibernate.ddl-auto=update`）。当前 MySQL 中的 `collection_kb` 已按 `utf8mb4` 初始化。

Ollama 需要保持运行。首次回填会加载模型，之后 `keep_alive=30m` 保持常驻：

```powershell
ollama list
ollama serve
```

当前本机已有 `qwen3-embedding:4b`（2,560 维），不需要重复下载。

> 安全提示：按当前本机便捷使用的要求，数据库密码已写入 `application.yml` 的默认值；如果要把项目分享出去，请把它改成只从 `DB_PASSWORD` 环境变量读取。

## 架构

```text
React + TypeScript
  ├─ 自研导图布局 / 高亮滚动
  ├─ 新增、编辑、状态切换
  └─ AI 对话侧栏
          │  /api (Vite proxy)
          ▼
Spring Boot
  ├─ Controller  参数校验 / HTTP 语义
  ├─ Service     事务、状态机、检索编排
  ├─ TreeNode + CollectionEntry + EntryEmbedding (JPA)
  ├─ EmbeddingIndexService  → 异步重建 / 启动补索引
  ├─ OllamaEmbeddingProvider → qwen3-embedding:4b
  └─ DeepSeekAiGateway
          ├─ /api/ai/why-saved   → 生成 ≤50 字动机（不使用 RAG）
          └─ /api/search         → 语义 + 关键词混合候选 → DeepSeek 重排
          ▼
MySQL collection_kb (utf8mb4)
  ├─ collection_entry
  ├─ tree_node
  └─ entry_embedding (LONGBLOB，归一化 float32)
```

### 数据模型

核心表是两张，另加一张可重建的语义索引表：

- `collection_entry`：链接、标题、简介、平台、收藏动机、状态。
- `tree_node`：root / purpose / leaf 三类节点，`parent_id` 自关联，leaf 通过唯一的 `entry_id` 一对一关联条目。
- `entry_embedding`：收藏的语义索引，保存模型名、维度、内容 hash 和归一化向量；不是收藏本体，删掉也可以从收藏重建。

新增叶子时在**同一个事务**里写两张业务表：

```text
BEGIN
  INSERT collection_entry (...)
  INSERT tree_node (node_type='LEAF', parent_id=?, entry_id=?)
COMMIT
  → after commit: 异步生成 entry_embedding
```

参考 DDL 见 [`collection_entry.sql`](collection_entry.sql)、[`tree_node.sql`](tree_node.sql) 和 [`entry_embedding.sql`](entry_embedding.sql)。它们只用于阅读和人工排查，运行时以 JPA 生成的表结构为准。

### 新增动作挂在父节点上

新增操作不单独放在全局工具栏，而是作为“给当前节点加子节点”的动作存在：

- 总结点节点右上角 `+` → 新增父目的
- 父目的节点右侧 `+` → 新增叶子收藏
- 空状态里的“新增第一个父目的”只是首次使用的引导入口

后续增加第一层最大节点时，可以复用同一套“父节点上的新增子节点”交互，而不是再做一个全局“新增”按钮。

### 检索链路

```text
用户问题
  → 只读取 status=active 的 leaf（失效节点根本不进内存）
  → 关键词排名：中文 2–4 gram + 英文 token，按标题/动机/父目的加权
  → 语义排名：Ollama qwen3-embedding 查询向量 × 新鲜收藏向量
  → 加权 RRF 融合，取 Top 10 候选
  → DeepSeek 判断“是否真能解决当前问题”，可以拒绝硬凑
  → 校验返回的 entryId 必须属于候选集合
  → 映射 nodeId / purposeId / path，返回唯一结果
  → 前端展开父目的并高亮 leaf + purpose
```

Embedding 只用于 `/api/search`（问一问）的召回。`/api/ai/why-saved` 仍然只把标题、简介、平台、父目的发给 DeepSeek 生成 ≤50 字草稿，不查询任何收藏或向量。

索引更新策略：

- 新增/编辑收藏：事务提交后异步重建该收藏向量。
- 父目的改名：异步重建该父目的下所有收藏的向量。
- 应用启动：后台补齐缺失或过期的向量。
- 向量只对“模型 + 维度 + 内容 hash”都匹配的收藏参与语义排名。
- Ollama 不可用、部分收藏没有向量或索引仍在回填时，自动退回关键词检索，不阻塞问一问。

为什么不是全量丢给模型：收藏多起来后 token 成本和延迟不可控，也更容易被无关条目干扰；混合召回把“候选集合”变成可控的上下文，LLM 只负责语义重排，系统边界更清晰。

为什么不做多结果列表：产品目标是降低“不知道看哪个”的选择成本，一次只给出一个最贴合项，用户不满意可以换个问法。

## API

完整字段、示例和错误码见 [`docs/API.md`](docs/API.md)。

| 方法 | 路径 | 作用 |
| --- | --- | --- |
| GET | `/api/tree` | 获取整棵树和统计 |
| POST | `/api/purpose` | 在总结点下新增父目的 |
| PUT | `/api/purpose/{id}` | 重命名父目的 |
| PUT | `/api/root` | 重命名总结点（补充接口） |
| POST | `/api/entry` | 新增叶子收藏（事务写两表） |
| PUT | `/api/entry/{id}` | 编辑条目信息 |
| PATCH | `/api/entry/{id}/status` | 切换有效 / 失效 |
| POST | `/api/ai/why-saved` | 生成 ≤50 字收藏动机草稿（不接 RAG） |
| POST | `/api/search` | 语义 + 关键词混合检索，返回唯一最贴合收藏 |
| GET | `/api/embeddings/status` | 查看 embedding 索引进度与健康状态 |
| POST | `/api/embeddings/reindex` | 手动触发全量重建，`{"force":true}` 强制重算 |
| GET | `/api/health` | 服务、AI 与 embedding 状态 |

## 测试与构建

后端：

```powershell
cd backend
mvn test
mvn package
```

测试覆盖：默认根节点、父目的创建、事务式新增收藏、URL 校验、50 字限制、失效过滤、AI 重排、结果映射、父目的/总结点重命名；新增向量归一化/编码、内容 hash、语义与关键词 RRF 融合、混合检索只使用有效节点、Ollama 失败时回退关键词。

测试通过 Mock 网关和 Mock embedding 运行，不需要真实 API Key 或 Ollama，也不需要本机 MySQL（测试 profile 使用 H2 内存库）。共 10 个测试。

前端：

```powershell
cd frontend
npm run build
```

TypeScript 严格模式会检查所有组件；Vite 产物位于 `frontend/dist/`。本地预览生产构建：

```powershell
cd frontend
npm run preview
```

`preview` 同样把 `/api` 代理到 8080，访问 `http://127.0.0.1:4173`。

## 目录

```text
collectionMotivationKB/
├─ .vscode/              推荐扩展、任务与调试配置
├─ backend/
│  ├─ src/main/java/com/liuyin/kb/
│  │  ├─ domain/        实体与枚举
│  │  ├─ repository/    Spring Data JPA
│  │  ├─ service/       树、条目、混合检索、AI 网关
│  │  ├─ service/embedding/  Ollama 客户端、索引、向量融合
│  │  ├─ dto/           请求 / 响应记录
│  │  └─ web/           Controller 与统一异常处理
│  └─ src/test/         MockMvc 集成测试 + 向量/融合单元测试
├─ frontend/
│  └─ src/
│     ├─ components/    导图、检索侧栏、弹窗、提示
│     ├─ api.ts         类型化请求封装
│     ├─ types.ts       前后端共享语义的前端类型
│     └─ styles.css     设计令牌与响应式样式
├─ docs/API.md
├─ scripts/seed-demo.ps1
├─ run-dev.ps1          一键启动前后端
├─ collection_entry.sql
├─ tree_node.sql
└─ entry_embedding.sql
```

## 验收对照

| PRD 验收项 | 实现 |
| --- | --- |
| 默认唯一总结点 | `RootInitializer` 首次启动创建「我的收藏」 |
| 新增父目的 | 总结点节点上的 `+`（空状态 / 侧栏空状态也有入口） |
| 父目的下新增叶子 | 父目的 `+`、叶子列“添加一条收藏” |
| AI 生成 ≤50 字动机 | `/api/ai/why-saved`，模型返回后清洗、截断、校验 |
| 空/超长不可保存 | 前端计数、禁存提示 + 后端 Bean Validation / 码点校验 |
| 保存后出现在导图 | 事务写两表后刷新树，并定位新节点 |
| 提问返回 1 条 + 路径 + 理由 + nodeId | `/api/search` + 侧栏命中卡 |
| 高亮叶子和父目的、展开滚动 | `handleFocusHit` + `MindMap` 的 ref 滚动 |
| 失效灰色、不参与检索 | `status` 状态机；检索只查 `ACTIVE` |
| 失效可编辑、可恢复 | 编辑接口不改状态；`PATCH status` 可逆 |
| 无候选不高亮并提示 | 检索开始即清除旧高亮；未命中返回提示 |

## 设计边界

- **单用户、单树、单总结点**。没有登录；服务默认只监听本机 `127.0.0.1`。
- **不做 URL 抓取、字幕、元数据、自动失效检测**。链接只保存和做基础格式校验。
- **不做删除**。第一版只有新增、编辑和可逆失效，避免误删收藏和动机。
- **不引入独立向量数据库**。MySQL 保存 2,560 维归一化 float32，Java 内计算余弦；个人收藏规模下更简单。规模明显增长后再迁移到 Qdrant/pgvector 等。
- **生成目的不接 RAG**。`why-saved` 只使用当前填写的标题、简介、平台、父目的；不查相似收藏，不读取 embedding。
- **AI 不可用不阻塞基础功能**。手动填动机、管理树、切换状态都可用；DeepSeek 不可用时语义检索报错，Ollama 不可用时自动退回关键词检索。
- **MySQL 面向个人本地使用**。当前按本机 root 账号配置，没有多租户和并发多实例部署保证；生产环境建议拆出专用数据库用户并使用环境变量注入密码。

## 面试可讲点

- 为什么先混合召回再 LLM 重排：token、延迟、噪声和可控性。
- 为什么 embedding 只做候选召回：生成动机不需要其他收藏作为上下文，避免无关内容污染草稿。
- 加权 RRF：语义与关键词分数不可直接相加，用排名融合避免量纲问题。
- 失效隔离：候选加载层只查 `ACTIVE`，失效节点连向量都不会进入检索。
- 索引新鲜度：model + dimensions + content_hash 三重校验，异步索引和编辑并发时避免旧向量覆盖新内容。
- 降级：Ollama 失败回退关键词检索，DeepSeek 失败才终止问一问。
- 树是展示层而非物理文件夹：父目的可改名，叶子只通过 `entry_id` 关联真实内容。
- 向量库取舍：先让检索效果跑通，再按规模引入向量数据库，而不是一开始增加运维复杂度。

## 常见问题

**对入口类执行 `javac CollectionMotivationApplication.java` 报「程序包 org.springframework.boot 不存在」**

这不是代码错误，而是启动方式错误。Spring Boot 依赖由 Maven 管理，单独 `javac` 不会带上任何依赖。请使用：

```powershell
powershell -ExecutionPolicy Bypass -File run-dev.ps1
```

或 VS Code 的 `终端 → 运行任务 → Backend: Spring Boot`。项目内的 `.vscode/settings.json` 已把 Code Runner 的 Java 命令改为调用后端启动脚本。

**页面显示「DeepSeek 未连接」或接口返回 503**

当前启动后端的进程没有读到 `DEEPSEEK_API_KEY`。在同一个终端设置/继承变量后重启后端。用户级变量设置后，已打开的终端不会自动刷新。

**问一问只显示「关键词检索」，或 embedding 状态 stale 不为 0**

检查 Ollama 是否运行、模型是否存在：

```powershell
ollama list
curl.exe http://127.0.0.1:11434/api/tags
```

确认存在 `qwen3-embedding:4b`。如果刚更换模型或维度，调用：

```powershell
curl.exe -X POST http://127.0.0.1:8080/api/embeddings/reindex `
  -H "Content-Type: application/json" `
  -d "{\"force\":true}"
```

查看索引进度：

```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/embeddings/status
```

索引期间搜索会自动使用已有向量 + 关键词，Ollama 不可用时则完全退回关键词。

**`mvn spring-boot:run` 报 Java 版本错误**

项目要求 Java 17。检查 `$env:JAVA_HOME` 和 `mvn -version`，把 Java 17 放到最前。

**后端启动时报数据库连接失败**

确认本机 MySQL 服务已启动、`127.0.0.1:3306` 可访问，并且 `collection_kb` 数据库已存在。可用以下命令自检：

```powershell
mysql -h 127.0.0.1 -P 3306 -u root -p -e "SHOW DATABASES LIKE 'collection_kb';"
```

如果账号或密码不同，修改 `application.yml`，或设置 `DB_URL` / `DB_USERNAME` / `DB_PASSWORD`。

**端口被占用**

修改 `backend/src/main/resources/application.yml` 中的 `server.port`，同时修改 `frontend/vite.config.ts` 的代理目标。

**想清空数据重新开始**

停止后端，删除整个库并重新创建：

```sql
DROP DATABASE IF EXISTS collection_kb;
CREATE DATABASE collection_kb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

再次启动后端后，表结构和唯一总结点「我的收藏」会自动重建。
