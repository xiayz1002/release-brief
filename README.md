# Release Brief

一个逐步开发中的 Java GitHub 仓库版本更新简报工具。

当前阶段：本地后端原型，已实现 Release 采集查询与 AI 摘要生成、保存和查询。同步摘要 HTTP 接口已验收，开始第三阶段持久化任务与异步执行。

## 已实现

- 读取本地 JSON，并转换为 Release 对象。
- 使用 Java HttpClient 请求 GitHub Release 列表。
- 将 GitHub 返回字段转换为项目中的 Release 对象。
- 筛选正式版本并打印版本信息。
- 处理文件读取、网络请求、线程中断和 JSON 解析异常。
- PostgreSQL 去重入库、按仓库查询及 Spring Boot HTTP 入口。
- DeepSeek 单条摘要生成、保存与独立查询；摘要 HTTP GET/POST 已由用户确认真实调用成功。

## 技术栈

Java 21、Maven、Spring Boot、Gson、PostgreSQL、原生 JDBC、HikariCP、GitHub REST API、DeepSeek API。

## 如何运行

1. 安装 JDK 21，用 IntelliJ IDEA 打开项目。
2. 将 pom.xml 加载为 Maven 项目，等待依赖下载。
3. 运行 src/main/java/com/example/releasebrief/demo/Main.java：读取项目根目录的 releases.json。
4. 运行 src/main/java/com/example/releasebrief/demo/GitHubDemo.java：获取 GitHub 上的真实 Release。

本地文件示例的工作目录应为项目根目录。网络示例需要能够访问 api.github.com。

默认请求仓库为 spring-projects/spring-ai，可在 GitHubDemo 的程序参数中填写 google/gson 等 owner/repo 来指定仓库。每次只请求一页、最多三条 Release，因此筛选后可能没有正式版本。

源码按职责划分子包，测试跟随对应包结构。Demo 的完整类名现在为 `com.example.releasebrief.demo.类名`；原有运行配置需使用新的主类名。环境变量和程序实参保持原设置。

## 代码结构

```text
src/main/java/com/example/releasebrief/
├─ ReleaseBriefApplication.java       启动类，保留在根包
├─ controller/                       HTTP 入口
│  ├─ HealthController.java
│  ├─ ReleaseCollectController.java
│  ├─ ReleaseController.java
│  └─ SummaryController.java
├─ service/                          业务流程
│  ├─ ReleaseCollectService.java
│  ├─ ReleaseService.java
│  └─ SummaryService.java
├─ repository/                       JDBC 数据访问
│  ├─ ReleaseRepository.java
│  └─ SummaryRepository.java
├─ client/                           外部 API 通信
│  ├─ GitHubReleaseClient.java
│  └─ DeepSeekClient.java
├─ model/                            数据对象
│  ├─ Release.java
│  ├─ GitHubRelease.java
│  ├─ ReleaseSummary.java
│  └─ CollectResult.java
├─ support/                          解析与筛选
│  ├─ ReleaseParser.java
│  └─ ReleaseFilter.java
└─ demo/                             独立练习与验收入口
   ├─ Main.java
   ├─ GitHubDemo.java
   ├─ DatabaseInsertDemo.java
   ├─ DatabaseFindDemo.java
   ├─ DeepSeekDemo.java
   ├─ SummaryDatabaseDemo.java
   └─ SummaryServiceDemo.java

src/test/java/com/example/releasebrief/
├─ controller/SummaryControllerTest.java
└─ support/
   ├─ ReleaseParserTest.java
   └─ ReleaseFilterTest.java
```

application.properties 仍在 src/main/resources，SQL 脚本仍在 sql/，releases.json 仍在项目根目录。
启动类继续扫描根包及子包，HTTP 路径、SQL 和模型请求逻辑保持不变。
包迁移后先运行 Maven clean，再运行 test，清除 target 中旧包的 class，随后启动应用验证。
包迁移后 13 个测试通过；用户已确认摘要 GET/POST 真实调用成功。

## IDEA 运行配置主类

应用启动类保持 `com.example.releasebrief.ReleaseBriefApplication`。
IDEA 正在运行时可能把旧配置写回磁盘，请在“运行 → 编辑配置”中核对并修改 Demo 的主类。
只改主类，不需要重新填写或更换原有环境变量、程序实参；只修改顶部显示名称不会改变启动入口。

| 入口名称 | 新的完整主类名 |
|---|---|
| Main | com.example.releasebrief.demo.Main |
| GitHubDemo | com.example.releasebrief.demo.GitHubDemo |
| DatabaseInsertDemo | com.example.releasebrief.demo.DatabaseInsertDemo |
| DatabaseFindDemo | com.example.releasebrief.demo.DatabaseFindDemo |
| DeepSeekDemo | com.example.releasebrief.demo.DeepSeekDemo |
| SummaryDatabaseDemo | com.example.releasebrief.demo.SummaryDatabaseDemo |
| SummaryServiceDemo | com.example.releasebrief.demo.SummaryServiceDemo |

## 开发计划

- [x] Java 项目初始化与 Git 提交
- [x] 本地 JSON 读取与版本筛选
- [x] GitHub Release 请求与对象转换代码
- [ ] 整理真实接口运行结果与异常验证记录
- [x] 从命令行参数指定仓库
- [x] 保留 Release ID、原始链接与发布时间
- [x] 拆分 GitHub JSON 解析和正式版本筛选
- [x] 拆分 GitHub 网络请求客户端
- [ ] 进一步拆分展示逻辑
- [x] 接入 Spring Boot 与 PostgreSQL
- [x] Release 入库去重
- [ ] 持久化任务状态与有限重试
- [x] 接入 AI 中文摘要、持久化并关联来源（Service 和 HTTP 均已验证）

代码实现和运行验证分别记录；同步摘要接口已验收，三条摘要人工评估记录仍待补充。定时调度、持久化任务、自动重试和部署仍在计划中。

## PostgreSQL 初始化

本项目使用 PostgreSQL。运行 Java 程序前，需要创建数据库并初始化表。

连接 PostgreSQL 后执行：

```sql
CREATE DATABASE release_brief;
```

切换到项目数据库：

```text
\c release_brief
```

在 psql 中执行建表文件，路径替换为本机实际项目路径：

```text
\i 'D:/JavaCode/release-breif/sql/schema.sql'
```

检查表是否创建成功：

```text
\d github_release
```

在 IDEA 的相关运行配置中设置环境变量 DB_PASSWORD。
密码不要写入源码或提交到 Git。

## 摘要表初始化与手动验收

摘要表和 Java 保存/查询已实现；Service 生成真实摘要和进程重启后查询已有用户运行证据。摘要 HTTP GET/POST 已由用户确认真实调用成功。

先创建 `github_release`（见上节），再在同一数据库执行：

```text
\i 'D:/JavaCode/release-breif/sql/create_release_summary.sql'
\d release_summary
```

`release_summary` 保存仓库名、GitHub Release ID、摘要、模型及创建/更新时间。
`(repository, external_id)` 唯一约束保证每个版本一份摘要；复合外键要求对应 Release 已存在。
版本号、原文和来源链接从关联的 `github_release` 读取。

已有至少一条 Release 时，可执行可回滚的验收脚本：

```text
\i 'D:/JavaCode/release-breif/sql/verify_release_summary.sql'
```

脚本在事务中选取一条已有 Release，保存模拟摘要，再更新同一版本并查询关联结果。
检查两次返回的 id 相同、created_at 不变，最终查询只有一行且内容为更新后的模拟摘要。
如果返回零行，先采集一条 Release，不能据此判定验收通过。

最后的 `ROLLBACK` 撤销脚本的摘要写入；已有摘要也会恢复。
identity 序列编号可能前进，编号不连续是正常现象。
脚本应在没有其他未提交操作的 psql 会话中执行；如执行中断，应输入 `ROLLBACK;` 结束测试事务。

默认值只在插入时填充时间，不会自动刷新 updated_at；更新必须显式赋值。
示例使用 `ON CONFLICT ... DO UPDATE` 覆盖内容、模型和更新时间，不改 created_at。
同一事务中的 CURRENT_TIMESTAMP 相同，因此本脚本不以两次时间严格递增作为验收条件。
`CREATE TABLE IF NOT EXISTS` 不会升级同名旧表；后续变更需要另写迁移脚本。

## 摘要 HTTP 接口与文件分层

SummaryService 的生成保存、退出后独立查询已由用户通过 Demo 验证。
以下 HTTP 接口已由用户确认真实调用成功。包迁移后的本地报告为 13 个测试全部通过（2026-12-02），远程 CI 状态尚未核验。

启动 `ReleaseBriefApplication`，为该运行配置设置 DB_PASSWORD、DEEPSEEK_API_KEY。
先完成上面的建表步骤，并确保对应 Release 已采集入库。

| 请求 | 作用 |
|---|---|
| POST /summaries?repository=google/gson&externalId=422443422 | 调模型生成并保存摘要；同一版本再次生成会覆盖已有摘要 |
| GET /summaries?repository=google/gson&externalId=422443422 | 只读取已有摘要，不调用模型 |

PowerShell 生成命令：

```powershell
Invoke-RestMethod -Method Post -Uri 'http://localhost:8081/summaries?repository=google/gson&externalId=422443422' | ConvertTo-Json
```

查询可以在浏览器访问同一 URL，也可以用：

```powershell
Invoke-RestMethod -Method Get -Uri 'http://localhost:8081/summaries?repository=google/gson&externalId=422443422' | ConvertTo-Json
```

成功返回 ReleaseSummary 的 JSON。缺少参数、数字转换失败、仓库格式错误或非正数 ID 返回 400；
生成时找不到原始 Release、查询时没有已保存摘要返回 404；模型请求/JSON 解析异常返回 502，
数据库故障返回 500，中断返回 503。缺少密钥或原文为空等状态异常返回 500，详情查看服务端日志。
具体错误正文由 Spring Boot 配置决定，不保证包含代码中的原因文本。

目前生成接口同步等待模型并保存，不是异步任务。模型成功后写库仍可能失败，此时返回错误；没有自动重试。
响应中的 repository/externalId 关联原始 Release；版本号、原文和来源链接仍在 github_release 中。

生产代码已按 controller、service、repository、client、model、support 分包，练习入口集中到 demo。以下列出摘要相关类的职责：

| 层次 | 文件 | 职责 |
|---|---|---|
| HTTP 入口 | SummaryController.java | 接收 GET/POST、绑定参数、调用 Service、转换 HTTP 错误 |
| 业务 | SummaryService.java | 查原文、归还连接、调用模型、再借连接保存；独立查询已存摘要 |
| 外部通信 | DeepSeekClient.java | 提示词、请求 JSON、HTTP、状态检查及响应解析；异常时不返回正常摘要 |
| 数据访问 | SummaryRepository.java | 摘要 UPSERT 和单条查询，不决定 HTTP 状态、不自行管理连接事务 |
| 共享数据访问 | ReleaseRepository.java | 查询对应 Release 原文；生成摘要时复用，不重新采集 GitHub |
| 摘要数据 | ReleaseSummary.java | 摘要记录及仓库、外部 ID、模型、时间等字段 |
| 原始数据 | Release.java | 版本、原始说明、来源链接等数据 |
| 命令行入口 | DeepSeekDemo.java | 查单条 Release、调用客户端并打印摘要，不保存摘要 |
| JDBC 验收入口 | SummaryDatabaseDemo.java | 模拟摘要保存、更新和查询，最后回滚 |
| Service 验收入口 | SummaryServiceDemo.java | 启动 Spring、不启动 Web；generate 保存真实摘要，query 独立查询 |
| 数据库结构 | sql/create_release_summary.sql | 建表、唯一约束、外键 |
| SQL 验收 | sql/verify_release_summary.sql | 模拟写入、更新与关联查询，最后回滚 |
| HTTP 自动测试 | src/test/java/com/example/releasebrief/controller/SummaryControllerTest.java | MockMvc + 模拟 Service，检查路由、参数、JSON 和主要错误状态 |

生产调用关系：Controller → Service → Client/Repository。数据对象用于在这些层之间传值。
三个 Demo 是不同的运行入口，不是生产调用链中必须逐个执行的步骤。
Controller 不调用 Demo；GET 查询不调用 DeepSeekClient。

SummaryControllerTest 不启动真实数据库、不访问模型；Maven test 会执行它和原有六个解析/筛选测试。
这能验证 HTTP 契约，不等于真实数据库、模型和整个应用的端到端验收。

## 阶段进度（2026-12-03）

第二阶段“单条 Release 中文摘要闭环”的核心开发和主要运行验收完成：
生成真实摘要、保存、进程退出后查询、HTTP GET/POST 与 13 个自动测试均有验证证据。
三条摘要的人工质量评估、最新远程 CI 结果仍待补齐，不能用调用成功代替内容正确。

第三阶段开始做数据库持久化任务与异步生成。第一小步已准备：

- `sql/create_summary_task.sql`：任务表及索引脚本，待用户在 psql 执行。
- [第三阶段计划](docs/phase-3-plan.md)：状态、接口、重试恢复边界与分步验收目标。

目前没有 Java 任务代码或后台执行器，原 POST /summaries 仍同步工作。
建表脚本存在不等于数据库中已经建表，也不代表接口已实现异步。

## 开发记录

见 PROGRESS.md，持续记录每个小目标、验证结果和遇到的问题。
