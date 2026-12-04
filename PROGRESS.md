# 开发记录

更新日期：2026-11-28。

按当前分支截至 `9826a4c` 的 Git 提交顺序补充。日期表示提交日期，不代表每项功能都在当天从零完成。运行结果来自已有记录、用户运行反馈和本地测试报告；Git 提交本身只证明代码已提交，不证明测试通过。

每个阶段记录：完成内容、如何验证、遇到的问题、下一步。后续 Maven 编译和测试由用户自行执行；本次整理没有运行程序、测试或连接数据库，也没有提交或推送。

## 2026-11-03：初始化项目与命令行原型

关联提交：`9b110b7`（初始化）、`89eced9`（打印方法）、`7c074af`（GitHub 数据解析与正式版本展示）。

### 完成内容

- 完成项目初始化、版本对象封装与正式版本筛选。
- 完成本地 JSON 文件读取与基础异常处理。
- 编写 GitHub Release 请求、JSON 解析和对象转换。
- 使用 Maven 标准目录组织源码，保留本地示例和网络采集两个运行入口。

### 本轮学习

- HTTP 请求地址、方法、请求头、状态码与响应正文。
- try/catch、throw/throws 和资源自动关闭。
- Gson 反序列化与外部数据到内部对象的字段映射。

### 当时待验证

- 记录 GitHub 请求返回 200 时的实际输出。
- 验证不存在仓库、网络失败和 JSON 格式错误时的提示。

### 当时的下一个小目标

从命令行参数指定仓库，避免每次修改源码。

## 2026-11-04：真实数据、启动参数与来源字段

关联提交：`99d697b`（补齐 Release 来源链接、发布时间和外部标识）。

### 完成内容

- GitHubDemo 支持 owner/repo 启动参数，无参数时默认查询 spring-projects/spring-ai。
- Release 补充 externalId、htmlUrl、publishedAt，保留来源信息，为后续去重与追溯准备数据。
- 新增 README 和本开发记录。

### 用户实际运行记录

- 参数：google/gson；HTTP 状态码：200。
- 获取三条 Release，筛选后均为正式版本。
- 版本标签：gson-parent-2.15.0、gson-parent-2.14.0、gson-parent-2.13.2。
- 成功展示仓库名、版本标签和原始更新说明。

### 原有编译与参数验证记录

- 使用 JDK 21 与现有 Gson 依赖重新编译源码：通过。
- 错误格式参数 google：提示格式错误且不发送请求。
- 不传参数：请求地址使用默认仓库 spring-projects/spring-ai。
- 默认仓库网络请求返回 200。

### 默认仓库当次运行摘要

```text
正在请求：https://api.github.com/repos/spring-projects/spring-ai/releases?per_page=3
HTTP 状态码：200
本次获取 3 条 Release
其中正式版本 1 条
```

### 验证边界与下一步

每次只请求一页，最多三条，不代表完整历史。继续拆分解析与筛选；不存在仓库、网络故障和本地 JSON 错误的验证逐步补齐。

## 2026-11-04：拆分解析与筛选职责

关联提交：`9d08f0a`（拆分 GitHub Release 解析与正式版本筛选）。

### 完成内容

- 新增 ReleaseParser.parseGitHub：将 GitHub JSON 转换为 Release 列表。
- 新增 ReleaseFilter.onlyStable：返回正式版本列表，不修改原列表。
- GitHubDemo 保留请求和流程组织，复用 Main.printRelease 展示。
- 同步 README 的启动参数、字段补齐与代码结构说明。

### 原有验证记录

- 全部 Java 源码编译通过。
- 临时断言检查通过：七个字段映射、空更新说明回退、正式版本筛选、原列表保留、空列表、全预发布列表、无效 JSON、null 数组与 null 元素拒绝。
- Main 本地 JSON 示例仍展示两个正式版本。
- GitHubDemo google/gson 真实请求与三条数据解析验证通过。
- 本轮使用临时检查程序，尚未添加正式 JUnit 测试文件。

### 当时的下一步

为解析与筛选添加 JUnit 测试，再拆分网络请求。

## 2026-11-10：添加 JUnit 与 GitHub Actions

关联提交：`6386ce5`（添加 JUnit 测试和 GitHub 自动测试流程）。

### 完成内容

- 新增 ReleaseParserTest、ReleaseFilterTest，共六个测试。
- 覆盖字段映射、空数组、无效 JSON、正式版本筛选、原列表保留及无正式版本等情况。
- 新增 `.github/workflows/test.yml`，配置 push、pull_request 时使用 Java 21 执行 Maven test。

### 验证范围

- 原有开发记录已记录六个测试通过，用户也曾反馈通过。
- 六个测试针对解析和筛选，不覆盖真实网络、数据库连接、HTTP 接口或连接池。
- 工作流已提交；每次 CI 是否成功仍需查看 GitHub Actions，不能仅凭工作流存在就认定通过。

### 下一步

拆出 GitHub 网络客户端，减少入口类承担的工作。

## 2026-11-10：拆分 GitHub 网络请求客户端

关联提交：`64b2762`（拆分 GitHub Release 网络请求客户端）。

### 完成内容

- 新增 GitHubReleaseClient.fetchReleases(repository)，封装 URL、请求头、连接与请求超时、请求发送及状态码检查。
- 客户端成功时返回原始 JSON；非 200 响应转为 IOException，包含状态码和响应正文，由入口显示错误。
- GitHubDemo 保留参数校验、调用解析与筛选、结果展示和异常处理。
- HttpClient 使用 try-with-resources 自动关闭，保持原有资源管理方式。
- README 同步代码职责与任务状态。

### 原有验证结果

- Maven test：六个测试全部通过，零失败、零错误。
- GitHubDemo google/gson：真实请求返回 200，解析并展示三条正式版本。
- 不存在仓库：返回 404，客户端抛出异常，入口展示带状态码的失败原因。
- Main 本地 JSON 示例仍展示两个正式版本。

### 本轮学习与下一步

HttpRequest.build() 只准备请求，HttpClient.send() 才真正向 GitHub 发请求；response.body() 是字符串，还需要解析。下一阶段接入持久化，让采集结果能够独立查询。

## 2026-11-24：PostgreSQL 入库、去重与查询

关联提交：`effab70`（实现 PostgreSQL 入库去重和按仓库查询）。

### 完成内容

- 引入 PostgreSQL JDBC 驱动，使用本机 release_brief 数据库。
- 新增 ReleaseRepository，提供 insertRelease、findByRepository。
- 使用 PreparedStatement 绑定参数，完成记录与 Release 对象的映射。
- GitHubDemo 接通“真实采集 → 解析 → 入库”，输出新增与重复跳过数量。
- 新增 DatabaseInsertDemo 练习模拟插入，DatabaseFindDemo 独立查询数据库。
- 密码从 DB_PASSWORD 环境变量获取，不写入源码。

### 去重与数据规则

- 使用 `(repository, external_id)` 唯一约束区分同一仓库的同一 Release。
- 插入使用 `ON CONFLICT (repository, external_id) DO NOTHING`：新增返回 1，指定唯一冲突时跳过返回 0。
- 正式版本和预发布版都尝试入库，正式版筛选放在展示阶段。
- 查询按发布时间倒序、空时间最后，再按本地主键倒序；没有记录返回空列表。
- 发布时间在 Java 字符串、OffsetDateTime 与 PostgreSQL 时间列之间转换，缺失时写 SQL NULL。
- 保留逐条自动提交：某条失败时，之前成功的记录仍保留，重复采集时依靠去重补齐。

### 已有用户验证记录

- 模拟记录首次插入返回 1，再次插入返回 0，数据库中仅保留一行。
- google/gson 真实采集：采集三条、新增三条、重复零条。
- 再次采集：采集三条、新增零条、跳过三条。
- 使用 DatabaseFindDemo 独立查到该仓库的三条记录。

### 问题与边界

- IDEA 各运行配置的环境变量独立，曾因变量名拼写、配置入口不同而无法读取 DB_PASSWORD。
- 目前重复记录只跳过，不同步 GitHub 后续编辑过的更新说明。
- 当前去重验证针对 Release 入库，不代表已经实现摘要任务幂等或完整重试系统。

### 下一步

补充建表脚本，之后将已有数据库查询接入 HTTP 接口。

## 2026-11-24：建表脚本与初始化说明

关联提交：`b849115`（补充 PostgreSQL 建表脚本和初始化说明）。

### 完成内容

- 新增 `sql/schema.sql`，记录 github_release 表字段、主键、必填约束及联合唯一约束。
- README 补充创建数据库、执行脚本、检查表结构和设置环境变量的步骤。

### 核对与边界

- 已核对脚本包含 identity 主键、external_id、TIMESTAMPTZ 发布时间、created_at 默认值及去重约束。
- 脚本只初始化表，不负责创建数据库。
- `CREATE TABLE IF NOT EXISTS` 不能验证或修正旧表结构；后续结构变化需要另写迁移脚本。
- 本次补记未重新执行 SQL。

### 下一步

启动 Spring Boot，并逐步接入数据库查询。

## 2026-11-28：包迁移、Web 查询、Service 与 DataSource

关联提交：`9826a4c`（整理项目结构并完善 Release 查询接口）。该提交包含前面逐步完成的 Spring Boot 接入与本轮改动。

### 已提交的实现

- 接入 Spring Boot，新增 ReleaseBriefApplication 和 HealthController；Web 端口设为 8081。
- 将默认包中的十个业务类和 Demo、两个测试类迁入 `com.example.releasebrief`，同步 README 中的运行路径。
- 新增 `GET /releases?repository=owner/repo`：只读数据库，返回正式版本的 JSON 数组。
- Controller 接收、校验参数，将查询失败转换为 HTTP 500 并记录日志。
- 新增 ReleaseService，组织数据库查询和正式版本筛选；Controller 通过构造器注入 Service。
- 引入 spring-boot-starter-jdbc，配置 DataSource；Service 通过构造器注入 DataSource，并调用 getConnection() 获取连接。
- 连接配置移入 application.properties，密码使用 `${DB_PASSWORD}` 占位符。
- Repository 仍由 Service 手动创建，SQL 和对象映射继续使用原生 JDBC。

### 本轮学习

- Java 的 main 是入口方法，Main 只是普通类名；同一项目可以有多个入口，启动时选择其中一个。
- 静态方法通过类名调用，实例方法通过对象调用；调用 Main.printRelease 不会执行 Main.main。
- Tomcat 监听端口、收发 HTTP；Spring Web 根据注解匹配方法、绑定参数并处理响应。
- `@GetMapping` 指定请求方法和路径，`@RequestParam` 指定参数从请求中如何获取。
- Controller 处理 HTTP，Service 组织业务，Repository 执行 SQL。
- 构造器注入表示“声明需要什么对象，由 Spring 提供”；Spring 管理的对象称为 Bean。
- DataSource 是 Java 接口，HikariCP 是连接池实现，Spring Boot 根据依赖与配置完成集成。
- try-with-resources 离开代码块时自动 close；使用连接池时通常是归还连接，和 GC 回收对象内存是两件事。

### 已有验证证据

- 包迁移后执行过一次 `clean test`：六个原有测试通过，零失败、零错误、零跳过。
- 本地测试报告时间为 2026-11-28 13:43:52；该结果验证了当时的包迁移、编译及解析/筛选测试，不代表之后所有改动都已通过验证。
- 用户提供 Spring Boot 启动日志：Tomcat 在 8081 启动；随后确认 `/health` 返回 `ok`。
- 用户提供浏览器截图：`/releases?repository=google/gson` 返回三条 Release JSON，包含版本、原文、外部 ID、来源链接和发布时间。
- 用户反馈完成三项边界验证：缺少参数返回 400、格式错误返回 400、无已保存记录返回 200 和空数组。
- 用户提供推送成功截图：远程 master 已更新到 `9826a4c`。

### 尚未单独确认的验证

- 前述接口验证发生在继续讲解 Service/DataSource 之前，不能直接视为最终分层及连接池版本的验证结果。
- 尚未收到最终 DataSource 版本的编译测试、查询复验和数据库故障响应记录。
- 尚未核验 `9826a4c` 对应 GitHub Actions 的执行结果。
- 现有六个测试仍只覆盖解析与筛选，未覆盖 Web、数据库和连接池。

### 遇到的问题

- 原端口 8080 被占用，改用 8081。
- 命名包无法直接引用默认包业务类，通过统一包结构解决。
- `git diff --cached` 进入分页查看器后误输入命令；按 Enter 关闭提示、按 q 退出，之后可用 `git --no-pager diff --cached` 直接输出。
- 当前 README 部分旧的阶段和技术栈描述仍需同步，避免继续把数据库等已实现能力写成纯计划。

### 下一步

1. 由用户对最终 Service/DataSource 版本编译、测试，复验正常查询、缺参、格式错误和空结果。
2. 补充数据库故障场景的 HTTP 状态及日志记录，并确认本次 GitHub Actions 结果。
3. 同步 README 的已实现能力与当前技术栈。
4. 查询接口稳定后，设计手动触发采集接口，打通“HTTP 触发采集 → 入库 → HTTP 查询”。
5. 再逐步接入摘要生成与持久化任务，不把订阅、调度、重试和 AI 同时堆进当前阶段。

## 2026-12-03：第二阶段核心验收与第三阶段启动

### 第二阶段总结

- 完成真实 DeepSeek 模型调用，按仓库名和 externalId 读取 Release 原文生成中文摘要。
- 提取 DeepSeekClient，SummaryRepository 负责摘要 UPSERT 和查询，SummaryService 组织生成保存与只读查询。
- 新建 release_summary 表，以仓库和外部 ID 唯一关联原始 Release，保留模型及创建/更新时间。
- 用户在缺表错误中完成“日志 → 执行 SQL → 实际数据库状态”的定位，执行建表脚本后 Java 验收成功。
- 用户已展示真实摘要保存，退出后再次查询得到相同的摘要 ID 5 和内容，查询不再次调用模型。
- 新增 GET/POST /summaries；用户在本轮明确确认两者的真实 HTTP 调用均成功返回 JSON。
- 源码按职责分包：25 个源码类、3 个测试类，启动类留在根包，Demo 集中放置。
- 已读取到包迁移后的测试报告：2026-12-02 17:16:29，七个 SummaryController 测试和六个解析/筛选测试全部通过，零失败、零错误、零跳过；用户确认最终成功。

### 结论与保留项

第二阶段核心开发和主要运行验收完成，可以进入下一阶段。
原计划三条摘要的人工质量评估记录仍未找到，作为收尾项保留；运行成功不能证明摘要没有遗漏或编造。
最新远程 GitHub Actions 尚未核验，不把本地结果写成远程 CI 成功。
用户决定不添加采集分段日志，这不是待完成任务或阶段阻塞项。

### 第三阶段第一步

- 新增 sql/create_summary_task.sql，设计 PENDING、RUNNING、SUCCEEDED、FAILED 四态，记录执行次数、下次时间、错误及摘要关联。
- 用部分唯一索引约束同一 Release 同时只有一个活动任务，终态后允许新建任务保留历史。
- 新增 docs/phase-3-plan.md，明确接下来先实现任务持久化与提交查询，再做有界执行器、有限重试和单实例重启恢复。
- 本轮只准备 SQL 和文档，没有执行建表、编译、测试、数据库连接或模型调用；没有提交推送。

## 当前能力边界

- 已跑通同步链路：HTTP 采集、Release 去重入库、中文摘要生成保存、HTTP 查询。
- 模型来源通过 Release 的仓库和外部 ID 关联；人工质量评估记录仍待补齐。
- 采集仍为一页最多三条，重复 Release 不更新原始说明。
- 任务表脚本已准备但尚未执行，没有 Java 任务提交、后台执行、有限重试或恢复功能。
- 订阅管理、多实例协调、部署和用户页面尚未实现。