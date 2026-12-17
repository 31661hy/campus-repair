# 演示脚本彩排记录（2026-12-17）

> 目的：第 4 周演示脚本定稿前的实跑核对——构建、测试、启动、按脚本逐条调接口、数据还原。
> 环境：Windows，JDK 21.0.5，Maven 3.9.16（IDEA 内置），MySQL 8.3（本地 3306，库 `campus_repair`）
> 仓库：`D:\Tu_ Ling_lab\campus-repair`，`main` @ `224614a`，彩排前工作区干净
> 时间：2026-12-17 23:03—23:05
> 原始请求/响应全文：`docs/evidence/rehearsal-20261217.log`

---

## 一、构建与测试

| 项 | 命令 | 结果 |
|---|---|---|
| 单元/接口测试 | `mvn test`（`JAVA_HOME` 指向 JDK 21） | `Tests run: 20, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`，9.237 s |
| 打包 | `mvn -DskipTests package` | `BUILD SUCCESS`，1.885 s，`target/repair-0.0.1-SNAPSHOT.jar` 34,383,250 字节 |
| 启动 | `java -jar target/repair-0.0.1-SNAPSHOT.jar` | `Started CampusRepairApplication in 2.395 seconds`，Tomcat 8080 |
| 接口文档 | `GET /v3/api-docs` | HTTP 200，6 条路径 / 8 个操作，两组标签「报修分类 / 报修单」 |

测试前先执行了一次 `init.sql`，确认演示数据为 分类 5 / 工单 6 / 处理记录 3；测试带事务回滚，跑完数据未变。

---

## 二、按演示脚本逐条实跑

初始数据：分类 1—5，工单 1—6（PENDING 2 / PROCESSING 2 / DONE 1 / CANCELLED 1），记录 3 条。

### 场景一 · 正常链路（接口 5、6、7、1、2、3、8、4）

| 步 | 接口 | 结果（关键字段） | 结论 |
|---|---|---|---|
| A1 | `GET /api/categories?page=1&size=10` | `code=200`，`data.total=5` | 通过 |
| A2 | `POST /api/categories` `{"name":"空调维修","sort":99,"enabled":true}` | `code=200`，`data.id=6`，`name=空调维修`；`createdAt/updatedAt/deleted` 为 `null`（已知小缺口） | 通过 |
| A3 | `PUT /api/categories/6` 改名「空调维修（演示）」 | `code=200`，`name=空调维修（演示）`，`createdAt=2026-12-17T23:04:03`、`updatedAt=2026-12-17T23:04:04` 已回填 | 通过 |
| A4 | `POST /api/repairs`（分类 6，姓名 演示同学，电话 13800000001，地点 3号教学楼302） | `code=200`，`data.id=7`，`repairNo=BX202612170001`，`status=PENDING` | 通过 |
| A5 | `GET /api/repairs?page=1&size=10&status=PENDING&categoryId=6&keyword=空调` | `code=200`，`data.total=1`，records 为首条新工单 | 通过 |
| A6 | `GET /api/repairs/7` | `code=200`，`categoryName=空调维修（演示）`，`records=[]` | 通过 |
| A7 | `POST /api/repairs/7/records` `{"handlerName":"维修员李师傅","content":"已排期，准备上门检查","status":"PROCESSING"}` | `code=200`，`message=处理记录已保存`，记录 `id=4` | 通过 |
| A8 | `GET /api/repairs/7` | `status=PROCESSING`，`records` 1 条（id=4）——同事务写记录 + 改状态的证据 | 通过 |
| A9 | `PATCH /api/repairs/7/status` `{"status":"DONE"}` | `code=200`，`status=DONE`（合法流转 PROCESSING→DONE） | 通过 |

### 场景二 · 参数校验失败

| 步 | 接口 | 结果 | 结论 |
|---|---|---|---|
| B1 | `POST /api/repairs` `{"reporterName":"","reporterPhone":"123","categoryId":1,"location":""}` | HTTP 200，`code=400`，`message="reporterPhone: 报修人电话格式不正确; reporterName: 报修人姓名不能为空; location: 报修地点不能为空"` | 通过 |
| B2 | `GET /api/repairs?page=0` | HTTP 200，`code=400`，`message="page.page: page 不能小于 1"` | 通过 |

### 场景三 · 业务校验失败

| 步 | 接口 | 结果 | 结论 |
|---|---|---|---|
| C1 | `PATCH /api/repairs/7/status` `{"status":"PENDING"}`（DONE→PENDING） | `code=400`，`message="不允许从 DONE 变更为 PENDING"` | 通过 |
| C2 | `POST /api/categories` `{"name":"空调维修（演示）","sort":1,"enabled":true}` | `code=400`，`message="分类名称已存在：空调维修（演示）"` | 通过 |
| C3 | `POST /api/repairs/7/records` `{"handlerName":"演示","content":"非法流转测试","status":"PENDING"}` | `code=400`，`message="不允许从 DONE 变更为 PENDING"` | 通过 |
| C4 | `GET /api/repairs/7`（核对失败后数据） | `status=DONE`，`records` 仍 1 条 | 通过（无脏数据） |

### 接口文档

| 步 | 接口 | 结果 | 结论 |
|---|---|---|---|
| D1 | `GET /v3/api-docs` | HTTP 200，`paths=6`、`operations=8`，分组「报修分类」「报修单」 | 通过 |

---

## 三、数据还原

| 时点 | 分类 | 工单 | 处理记录 |
|---|---|---|---|
| 彩排开始（执行 `init.sql` 后） | 5 | 6 | 3 |
| 彩排结束（新增分类 + 新工单 + 新记录） | 6 | 7 | 4 |
| 再执行 `init.sql` 后 | 5 | 6 | 3 |

还原后状态分布核对：PENDING 2 / PROCESSING 2 / DONE 1 / CANCELLED 1。彩排结束后已停止本地应用进程（8080 释放）。

---

## 四、发现与备注

1. **新增分类返回时间字段为 null**：`POST /api/categories` 返回的 `createdAt` / `updatedAt` / `deleted` 为 `null`（数据库有默认值，只是返回对象未回填）；PUT 更新后已回填。属台账 G-03 已登记的小缺口，彩排未改代码；演示脚本已注明照实说明。
2. **校验文案前缀**：参数校验 `message` 带字段名前缀（如 `page.page: page 不能小于 1`），是框架输出原样；脚本按实际记录，不当作错误。
3. **响应多出 `success` 字段**：由 `Result#isSuccess()` 被序列化产生；脚本已注明演示不必专门讲。
4. **事务口径**：当前 `addRecord` 是「先校验流转 → 写记录 + 改状态同事务」；能真实演示的是业务校验失败与事务成功，没有「写入后失败的回滚」场景，脚本备注已写明，不扩大表述。
5. **日期与 id**：`repairNo` 按当天日期生成（彩排日为 `BX202612170001`）；新工单/新分类 id 取决于执行 `init.sql` 后的自增值，录制时以实际返回为准。

---

## 五、结论

演示脚本 `docs/demo-script.md` 定稿 v2 与真实代码、真实返回一致；A1—A9、B1—B2、C1—C4 共 15 步实跑全过；测试 20 条全绿；数据可一键还原到 5/6/3。下一步：按脚本录制 5—8 分钟演示视频（第 4 周周五—周六）。
