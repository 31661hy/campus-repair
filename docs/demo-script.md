# 校园报修管理系统 · 5—8 分钟演示脚本

> 用途：第 4 周演示视频录制底稿（课程提交物「5—8 分钟演示」）
> 版本：定稿 v2 · 2026-12-17（周四）彩排核对通过；2026-12-27 更新测试计数与回填说明（未重新录屏）
> 依据：真实仓库 `main`（`224614a`）与彩排原始返回 `docs/evidence/rehearsal-20261217.log`
> 彩排环境：JDK 21.0.5、Maven 3.9.16、MySQL 8.3，应用启动 2.395 秒，`mvn test` 20 条全绿

---

## 一、录制前准备

1. **恢复演示数据**：MySQL 里执行仓库的 `init.sql`（脚本内含 DROP，只在本地 `campus_repair` 演示库执行），确认数据回到 分类 5 / 工单 6 / 处理记录 3，状态分布：PENDING 2 / PROCESSING 2 / DONE 1 / CANCELLED 1。
2. **测试先跑一遍**：`mvn test`，确认 `Tests run: 21, Failures: 0, Errors: 0`（用例带 `@Transactional` 回滚，不会改演示数据）。
3. **启动**：按 README（`mvn clean package -DskipTests` 后 `java -jar target/repair-0.0.1-SNAPSHOT.jar`，或 IDEA 运行 `CampusRepairApplication`，JDK 21），端口 8080。
4. **打开页面**：
   - 浏览器：`http://localhost:8080/swagger-ui.html`（8 个接口，两组标签）；
   - 接口工具：Apifox / Postman，导入仓库 `docs/openapi.json`，或按本稿 §三 建好请求；
   - 数据库客户端：连本地 `campus_repair`，准备看 `repair_order`、`repair_record`（讲事务成功时用）。
5. **录屏设置**：1920x1080，浏览器缩放 110%—125%，关闭通知；麦克风先试录 10 秒。

**演示数据 ID 约定**

| 占位 | 含义 | 刚执行完 `init.sql` 时的值 |
|---|---|---|
| `P` | 一条 `PENDING` 报修单 id | 4（id=1 也是 PENDING） |
| `D` | 一条 `DONE` 报修单 id | 3 |
| `newCategoryId` | 本场新建分类 id | 6（5 条分类之后） |
| `newOrderId` | 本场新建报修单 id | 7（6 条工单之后） |

> 初始数据明细：分类 1 水电维修 / 2 网络故障 / 3 桌椅门窗 / 4 空调制冷 / 5 其他；报修单 1 PENDING、2 PROCESSING（2 条记录）、3 DONE、4 PENDING、5 CANCELLED、6 PROCESSING。**若库不是刚还原的，id 以 `GET /api/repairs` 与新建接口的实际返回为准，不要写死。**

> 成功码说明：当前代码 `code=200` 表示成功（`Result.CODE_SUCCESS = 200`），文档约定的 `0=成功` 尚未统一（第 1 周周报已记为待统一）。**演示照实际返回讲「code 表示业务状态」**；被问就照实说「待组内定稿」。
> 响应里还有 `success` 字段（由 `Result#isSuccess()` 序列化产生），演示时不必专门讲。
> 新增分类（接口 6）返回的 `createdAt` / `updatedAt` / `deleted` 已在 2026-12-27 修复为数据库回填值，并补了 1 条测试（`createReturnsPersistedFields`）；下文 12-17 彩排记录里的 20 条测试是当时的历史数据。

---

## 二、时间轴（总长目标 7 分 30 秒—8 分钟，上限 8 分钟）

| 时间 | 幕 | 内容 | 画面 |
|---|---|---|---|
| 0:00—0:35 | 开场 | 项目定位：第 1 组 · 校园报修管理系统 · 后端接口 | 标题页 / README |
| 0:35—1:25 | 三张表 | 分类、报修单、处理记录的关系；四种状态与合法流转 | `init.sql` / ER 关系图 |
| 1:25—2:00 | 启动 + 接口文档 | README 启动步骤；Swagger 页面 8 个接口分两组 | 浏览器 Swagger UI |
| 2:00—4:10 | 场景一 正常链路 | 查分类 → 新增分类 → 改分类 → 新增报修 → 分页查 → 详情 → 加处理记录（事务成功）→ 改状态 | 接口工具 + 详情 JSON |
| 4:10—4:50 | 场景二 参数校验失败 | 空姓名 + 非法手机号 + 空地点 → 统一 `code=400`；`page=0` 被拒 | 接口工具 |
| 4:50—5:40 | 场景三 业务校验失败 | DONE→PENDING 非法流转被拒；重复分类名被拒；失败后无脏数据 | 接口工具 + 详情对比 |
| 5:40—6:30 | 测试与证据 | 21 条测试全绿；`openapi.json`；`docs/evidence`；PR #1—#5 | 终端 / 证据目录 |
| 6:30—7:20 | AI Skill | `repair-api-smoke`：10 条请求、30 秒、跑完数据仍 5/6/3、2 次使用记录（首次 3 处、第二次 1 处人工修正） | `docs/ai-skill/` |
| 7:20—7:40 | 收尾 | 还原数据 5/6/3；说明提交物清单 | MySQL / 目录 |

---

## 三、逐条请求清单（覆盖 8 个接口）

以下步骤已于 2026-12-17 彩排全过（原始返回见 `docs/evidence/rehearsal-20261217.log`）。

### 场景一 · 正常链路（覆盖接口 5、6、7、1、2、3、8、4）

录制前在 MySQL 里确认：分类 5 / 工单 6 / 记录 3。

| 步 | 接口 | 请求 | 预期（彩排实际） |
|---|---|---|---|
| A1 | **5** 分类列表 | `GET /api/categories?page=1&size=10` | `code=200`，`data.total=5`，5 条分类（id 1—5） |
| A2 | **6** 新增分类 | `POST /api/categories` body：`{"name":"空调维修","sort":99,"enabled":true}` | `code=200`，`data.id=6`（记 `newCategoryId`），`name=空调维修`；`createdAt`/`updatedAt` 此刻为 `null`（见上注） |
| A3 | **7** 修改分类 | `PUT /api/categories/{newCategoryId}` body：`{"name":"空调维修（演示）","sort":99,"enabled":true}` | `code=200`，`name=空调维修（演示）`，`createdAt`/`updatedAt` 已回填 |
| A4 | **1** 新增报修单 | `POST /api/repairs` body：`{"reporterName":"演示同学","reporterPhone":"13800000001","categoryId":{newCategoryId},"location":"3号教学楼302","description":"空调不制冷，需要检修"}` | `code=200`，`data.id=7`（记 `newOrderId`），`repairNo=BX202612170001`（规则：`BX+当天日期+4 位序号`，录制日会变），`status=PENDING` |
| A5 | **2** 分页条件查 | `GET /api/repairs?page=1&size=10&status=PENDING&categoryId={newCategoryId}&keyword=空调` | `code=200`，`data.total=1`，列表里是新工单 |
| A6 | **3** 详情 | `GET /api/repairs/{newOrderId}` | `code=200`，`categoryName=空调维修（演示）`，`records=[]` |
| A7 | **8** 新增处理记录（**事务成功**） | `POST /api/repairs/{newOrderId}/records` body：`{"handlerName":"维修员李师傅","content":"已排期，准备上门检查","status":"PROCESSING"}` | `code=200`，返回处理记录（`id=4`）；同事务把报修单状态改成 `PROCESSING` |
| A8 | **3** 详情再查 | `GET /api/repairs/{newOrderId}` | `status=PROCESSING`，`records` 1 条（「记录落库 + 状态更新同事务」的证据；也可切 MySQL 看 `repair_record` 多 1 行、`repair_order.status` 变了） |
| A9 | **4** 状态流转 | `PATCH /api/repairs/{newOrderId}/status` body：`{"status":"DONE"}` | `code=200`，`status=DONE`（合法流转 PROCESSING→DONE） |

演示后数据：分类 6 / 工单 7 / 记录 4（新增分类、报修单、记录各 1 条）——**录完或讲完后用 `init.sql` 还原回 5/6/3**。

### 场景二 · 参数校验失败（统一异常结构）

| 步 | 接口 | 请求 | 预期（彩排实际，照实念即可） |
|---|---|---|---|
| B1 | **1** | `POST /api/repairs` body：`{"reporterName":"","reporterPhone":"123","categoryId":1,"location":""}` | `code=400`，`message="reporterPhone: 报修人电话格式不正确; reporterName: 报修人姓名不能为空; location: 报修地点不能为空"`（字段顺序由框架决定，可能变化），HTTP 仍为 200 |
| B2 | **2** | `GET /api/repairs?page=0` | `code=400`，`message="page.page: page 不能小于 1"`（`page.page:` 是参数校验框架自带的字段前缀，照实显示） |

### 场景三 · 业务校验失败（后端校验，不靠前端按钮）

| 步 | 接口 | 请求 | 预期（彩排实际） |
|---|---|---|---|
| C1 | **4** | `PATCH /api/repairs/{newOrderId}/status` body：`{"status":"PENDING"}` | `code=400`，`message="不允许从 DONE 变更为 PENDING"`（状态机只放行 3 条合法流转） |
| C2 | **6** | `POST /api/categories` body：`{"name":"空调维修（演示）","sort":1,"enabled":true}` | `code=400`，`message="分类名称已存在：空调维修（演示）"` |
| C3 | **8** | `POST /api/repairs/{newOrderId}/records` body：`{"handlerName":"演示","content":"非法流转测试","status":"PENDING"}` | `code=400`，`message="不允许从 DONE 变更为 PENDING"` |
| C4 | **3** | `GET /api/repairs/{newOrderId}` | 仍是 `status=DONE`、`records` 仍为 1 条——**失败后没有脏数据**（彩排已核对） |

### 场景四 · 测试与证据（口播 + 画面）

- 终端/截图：`mvn test` → `Tests run: 20, Failures: 0, Errors: 0, BUILD SUCCESS`（彩排 2026-12-17 实跑 9.2 秒；12-06 证据在 `docs/evidence/test-run-20261206.md`）；
- `docs/openapi.json` 与 `http://localhost:8080/swagger-ui.html`（8 个操作、6 条路径，两组标签；彩排实测 8 operations）；
- `docs/evidence/`：surefire 报告、启动日志、接口返回原文、本次彩排记录 `rehearsal-20261217.md` / `.log`；
- GitHub PR #1—#5（链接见 `成果台账.md` G-14 / G-17 / G-29 / G-32 / G-33）。

### 场景五 · AI Skill（口播 + 画面）

- `docs/ai-skill/repair-api-smoke.md`：10 条请求、30 秒、零污染冒烟；
- `docs/ai-skill/usage-20261212.md`：输入 / 产出 / 人工修正 / 评价，含 3 处真实人工修正；
- 实跑记录 `docs/evidence/smoke-8-api-20261212.log`：10/10 通过，跑完数据仍 5/6/3。

---

## 四、口播稿（可直接念，约 7 分 30 秒）

### 开场（0:00—0:35）

各位老师好，我们第 1 组的项目是「校园报修管理系统」。系统只做后端接口：学生提交报修单，管理员按分类处理，处理过程留记录。技术栈是 Java 21、Spring Boot 3.2.5、MyBatis-Plus 和 MySQL 8。按要求，我们不做登录鉴权、不做部署，也不把前端算进验收。

### 三张表（0:35—1:25）

整个库只有三张表。`repair_category` 是报修分类；`repair_order` 是报修单，通过 `category_id` 关联分类；`repair_record` 是处理记录，通过 `repair_id` 关联报修单。报修单有四种状态：待处理、处理中、已完成、已取消。状态流转只允许三条路：待处理到处理中、处理中到已完成、待处理到已取消，其他一律由后端拒绝。

### 启动与接口文档（1:25—2:00）

照 README 四步：执行 `init.sql` 建库建表、改数据库连接、启动项目、跑测试。启动以后打开 Swagger 页面，8 个接口分成「报修分类」和「报修单」两组，接口的入参和返回值都能在这里看到。

### 场景一 · 正常链路（2:00—4:10）

先看分类列表，默认 5 条。新增一个分类「空调维修」，接口返回新分类的 id；再用 PUT 把它改名为「空调维修（演示）」，更新时间也刷新了。

接着提交一张报修单：报修人、手机号、分类、地点、描述。返回里自动生成了单号，状态默认是「待处理」。然后用分页接口按状态、分类和关键字「空调」把这张单查出来。再看详情，分类名称拼进来了，处理记录还是空的。

现在给这张单加一条处理记录：处理人、处理说明，目标状态选「处理中」。这里是一个事务场景——接口先写一条处理记录，再把报修单状态改成处理中，两步在同一个事务里。我们再看一次详情：状态变成「处理中」，处理记录多了一条，说明两步都成功了。

最后把状态从处理中改成已完成，这是合法流转，返回成功。到这里，新增、查询、详情、处理记录、状态流转都演示到了。

### 场景二 · 参数校验失败（4:10—4:50）

再试一个错误的请求：姓名空着、手机号只写 123、地点也空着。接口返回统一的格式，`code` 是 400，`message` 里写明哪些字段没通过校验，HTTP 状态码还是 200，业务状态都放在 `code` 里。分页参数传 0 也一样会被拒绝。

### 场景三 · 业务校验失败（4:50—5:40）

刚才那张单已经「已完成」了。如果再把它改回「待处理」，后端会拒绝，提示不允许从已完成变更为待处理。再重复新增一个同名分类，同样返回 400，提示分类名称已存在。最后再用非法状态给已完成的单加处理记录，也被拒绝；重新查详情，状态和记录数都没变，说明校验在写入之前就拦住了，不会产生脏数据。

### 测试与证据（5:40—6:30）

测试方面，我们用 JUnit 5 加 MockMvc 写了 21 条接口测试，覆盖课程清单的 10 条用例，分成正常、参数错误、业务冲突三类，全部通过。测试的 surefire 报告、启动日志和接口返回原文都放在 `docs/evidence`。接口文档导出了 `openapi.json`。协作方面，代码通过 5 个 PR 合入 main，每个 PR 都有说明和验证记录。

### AI Skill（6:30—7:20）

AI Skill 这块，我们做了一个项目专用的冒烟技能 `repair-api-smoke`：一次发 10 条请求，大约 30 秒，覆盖 8 个接口，再加上参数错误、非法枚举和非法状态流转，跑完数据还能保持在分类 5、工单 6、记录 3。两次使用记录里如实写了人工修正：首次 3 处，比如请求体写法和 404 与空请求体的区分；第二次 1 处，是辅助脚本把汇总计数写进了函数局部变量，改为 `$script:results` 后重跑。这些是 AI 第一版没写对、我们改过来的地方。

### 收尾（7:20—7:40）

演示新增的数据，我们最后用 `init.sql` 还原，库回到分类 5、工单 6、记录 3。提交物六项：源码、`init.sql`、README、OpenAPI、测试结果和这段演示，都齐了。我们的演示到这里，谢谢老师。

---

## 五、演示前后检查清单

**录前**

- [ ] 本地 MySQL `campus_repair` 执行 `init.sql`，确认 分类 5 / 工单 6 / 记录 3
- [ ] `mvn test` → 21 条全绿（Tests run: 21, Failures: 0, Errors: 0）
- [ ] 应用已启动（8080），`GET /api/categories?page=1&size=10` 返回 5 条
- [ ] Swagger UI 能打开，8 个操作都在
- [ ] 接口工具里按 §三 建好 A1—A9、B1—B2、C1—C4 请求（或导入 `docs/openapi.json`）
- [ ] 录屏分辨率、字体、麦克风试录
- [ ] 如需重跑彩排：`init.sql` 还原后按 §三 顺序执行，跑完再 `init.sql` 还原

**录后**

- [ ] 再执行 `init.sql` 还原，确认回到 5/6/3
- [ ] 视频时长 5—8 分钟；8 个接口、业务校验失败、事务成功、AI Skill 都出镜
- [ ] 视频文件归档到仓库 `docs/evidence/` 下的演示目录（文件名带日期），并在 README 或 `docs/` 留链接
- [ ] 本脚本已入库 `docs/demo-script.md`；如需改动，先改脚本再录

---

## 六、彩排实测记录（2026-12-17 23:03—23:05）

| 项 | 结果 |
|---|---|
| 仓库 | `D:\Tu_ Ling_lab\campus-repair`，`main` @ `224614a`，工作区干净 |
| `mvn test` | Tests run: 20, Failures: 0, Errors: 0, BUILD SUCCESS（9.237 s） |
| `mvn -DskipTests package` | BUILD SUCCESS（1.885 s），jar 34,383,250 字节 |
| 启动 | `Started CampusRepairApplication in 2.395 seconds`，端口 8080 |
| 接口文档 | `GET /v3/api-docs` HTTP 200，6 条路径 / 8 个操作 |
| A1—A9 正常链路 | 全过：新增分类 id=6、改名为「空调维修（演示）」、新工单 id=7 / `BX202612170001`、分页 total=1、详情 records 0→1 且状态 PENDING→PROCESSING→DONE |
| B1 / B2 参数校验 | 全过：`code=400`，`message` 列出字段 / `page.page: page 不能小于 1` |
| C1—C4 业务校验 | 全过：非法流转与重名均 `code=400`；失败后详情仍 DONE、records=1 |
| 数据还原 | 彩排后 分类 6 / 工单 7 / 记录 4 → 执行 `init.sql` → 分类 5 / 工单 6 / 记录 3，状态分布 PENDING 2 / PROCESSING 2 / DONE 1 / CANCELLED 1 |

原始请求/响应全文：`docs/evidence/rehearsal-20261217.log`；整理版：`docs/evidence/rehearsal-20261217.md`。

**第 5 周复演（2026-12-27，未录屏）**：同一脚本 A1—A9 / B1—B2 / C1—C4 再次全过，D1 仍为 6 路径 / 8 操作；`mvn test` 21 条全绿（8.498 s），启动 2.579 s；A2 新增分类已返回 `createdAt` / `updatedAt` / `deleted`。复演后数据从 6/7/4 执行 `init.sql` 还原到 5/6/3。原始日志：`docs/evidence/week5/rehearsal-20261227.log`；整理：`docs/evidence/week5/rehearsal-20261227.md`。

---

## 七、备注

- 目前能演示的是「业务校验失败」+「写记录/改状态同事务成功」；没有「写入后失败的回滚」场景，答辩如果被问到，照实说事务边界与当前校验顺序。
- 录屏里出现「组员 / 分工 / 每人」字样时按老师要求可省略；本稿口播不带这些词。
- 字段名、成功码、返回结构以 `docs/evidence/rehearsal-20261217.log` 为准；改代码需重新彩排并更新本脚本。
