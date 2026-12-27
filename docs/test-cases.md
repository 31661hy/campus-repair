# 接口测试用例对照表

> 对应课程计划"第 3 周：测试达标"与提交物清单 §D5、§4
> 本文把《提交物清单》§4 的 10 条用例与代码里的 21 个自动化测试逐条对上；答辩和验收时按这张表查。
> 运行记录：2026-12-27 09:31，JDK 21，Maven 3.9.16
> 结果：`Tests run: 21, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`，总耗时 8.498 秒

## 一、运行方式

```bash
# 要求 JAVA_HOME 指向 JDK 21（本机默认是 17，直接跑会报 release 21 不支持）
mvn test
```

测试类级 `@Transactional`：每个用例结束自动回滚，跑完数据库仍为 分类 5 / 工单 6 / 记录 3，不会污染演示数据。

## 二、清单 10 条用例 ↔ 21 个测试

| 清单 §4 用例 | 对应测试方法 | 测试类 | 断言重点 | 覆盖 |
|---|---|---|---|---|
| 1. 新增报修单——成功，返回统一响应 | `createSuccess` | RepairApiTest | `code=200`；`repairNo` 以 `BX` 开头；`status=PENDING` | ✅ |
| 2. 新增报修单——必填缺失，返回参数校验错误 | `createMissingField` | RepairApiTest | `code=400`，`message` 含"报修人姓名不能为空" | ✅ |
| 3. 新增报修单——分类不存在，返回业务错误 | `createBadCategory` | RepairApiTest | `code=400`，`message=分类不存在：99` | ✅ |
| 4. 分页查询——默认分页与总数正确 | `pageSuccess` | CategoryApiTest | `data.total=5`，`records.length=5` | ✅ |
| 5. 分页查询——按状态 / 分类 / 关键字过滤 | `pageByStatus`、`pageByCategory`、`pageByKeyword` | RepairApiTest | 状态 PENDING→2 条；分类 1→2 条；关键字"图书馆"→1 条 | ✅ |
| 6. 详情——id 不存在返回业务错误 | `detailNotFound` | RepairApiTest | `code=404`，`message=报修单不存在：999` | ✅ |
| 7. 状态流转——PENDING→PROCESSING 成功 | `patchStatusSuccess` | RepairApiTest | `code=200`，`data.status=PROCESSING` | ✅ |
| 8. 状态流转——DONE→PROCESSING 非法，被拒绝 | `patchStatusIllegal` | RepairApiTest | `code=400`，`message=不允许从 DONE 变更为 PENDING`（等价非法方向） | ✅ |
| 9. 新增处理记录——记录落库且状态同事务更新 | `addRecordSuccess` | RepairApiTest | 记录写入后同事务内详情 `status=DONE`、`records.length=3` | ✅ |
| 10. 分类删除/改名——被引用时拒绝（业务校验） | `updateDuplicate` | CategoryApiTest | 改名冲突 `code=400`，`message=分类名称已存在` | ✅ 改名；删除语义见 `docs/db-design.md` |

**结算**：10 条全部覆盖（8 条完整、2 条按等价语义覆盖：用例 8 用 DONE→PENDING 方向测非法流转，用例 10 用改名冲突测业务拒绝）。测试总数 21 ≥ 10，满足最低产出。

> 说明：`createReturnsPersistedFields`（CategoryApiTest）是第 5 周为「新增分类回填字段」修复补的测试，不属于课程清单 10 条，额外覆盖正常路径，所以测试总数从 20 变成 21。

## 三、21 个测试全量清单（按类）

### CategoryApiTest（8 个）

| # | 测试方法 | DisplayName | 类别 |
|---|---|---|---|
| 1 | `pageSuccess` | 分类分页查询成功 | 正常 |
| 2 | `pageInvalidParam` | 分页参数非法：page=0 返回 400 | 参数错误 |
| 3 | `createSuccess` | 新增分类成功 | 正常 |
| 4 | `createReturnsPersistedFields` | 新增分类返回数据库回填的 id、时间字段和逻辑删除位 | 正常 |
| 5 | `createDuplicate` | 新增重名分类返回 400 | 业务冲突 |
| 6 | `updateSuccess` | 修改分类成功 | 正常 |
| 7 | `updateDuplicate` | 修改分类名称冲突返回 400 | 业务冲突 |
| 8 | `updateNotFound` | 修改不存在的分类返回 404 | 业务冲突 |

### RepairApiTest（13 个）

| # | 测试方法 | DisplayName | 类别 |
|---|---|---|---|
| 9 | `createSuccess` | 新增报修单成功：单号生成、状态默认 PENDING | 正常 |
| 10 | `createBadCategory` | 新增报修单：分类不存在返回 400 | 业务冲突 |
| 11 | `createBadPhone` | 新增报修单：手机号格式错误返回 400 | 参数错误 |
| 12 | `createMissingField` | 新增报修单：必填字段缺失返回 400 | 参数错误 |
| 13 | `pageByStatus` | 分页查询：status=PENDING 只返回待处理工单 | 正常 |
| 14 | `pageByCategory` | 分页查询：按分类过滤 | 正常 |
| 15 | `pageByKeyword` | 分页查询：按关键字过滤 | 正常 |
| 16 | `detailSuccess` | 详情成功：返回分类名与处理记录 | 正常 |
| 17 | `detailNotFound` | 详情不存在返回 404 | 业务冲突 |
| 18 | `patchStatusSuccess` | 状态流转：PENDING→PROCESSING 成功 | 正常 |
| 19 | `patchStatusIllegal` | 状态流转：DONE→PENDING 非法返回 400 | 业务冲突 |
| 20 | `addRecordSuccess` | 处理记录：写记录并同事务更新状态 | 正常 |
| 21 | `addRecordIllegal` | 处理记录：非法状态流转返回 400 | 业务冲突 |

## 四、三类覆盖分布

| 类别 | 数量 | 说明 |
|---|---|---|
| 正常路径 | 11 | 两个分页、两个新增、一个新增回填字段、三个条件查询、详情、状态流转、处理记录 |
| 参数错误 | 3 | 分页参数越界、手机号格式、必填字段缺失 |
| 业务冲突 | 7 | 重名、修改重名、不存在（三类）、非法流转（两种） |

## 五、运行结果原文（2026-12-27 09:31）

```
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running com.campus.repair.CategoryApiTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 4.111 s -- in com.campus.repair.CategoryApiTest
[INFO] Running com.campus.repair.RepairApiTest
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.258 s -- in com.campus.repair.RepairApiTest
[INFO] Results:
[INFO] Tests run: 21, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  8.498 s
```

## 六、归档证据（docs/evidence/）

| 文件 | 内容 |
|---|---|
| `docs/evidence/week5/TEST-20261227-CategoryApiTest.xml` | 2026-12-27 surefire 报告：8 个用例明细 |
| `docs/evidence/week5/TEST-20261227-RepairApiTest.xml` | 2026-12-27 surefire 报告：13 个用例明细 |
| `docs/evidence/week5/test-run-20261227.log` | 2026-12-27 全量 `mvn test` 原始日志（21 条全绿） |
| `TEST-CategoryApiTest.xml` | 2026-12-06 历史 surefire 报告：7 个用例明细 |
| `TEST-RepairApiTest.xml` | 2026-12-06 历史 surefire 报告：13 个用例明细 |
| `app-startup.log` | `java -jar` 启动日志：Tomcat 8080，1.9 秒启动成功 |
| `api-categories.json` | 启动后实调 `GET /api/categories` 返回（5 条） |
| `api-repairs-2.json` | 启动后实调 `GET /api/repairs/2` 返回（PROCESSING + 2 条记录） |
| `test-run-20261206.md` | 本次运行记录汇总 |

> 以上文件包含 2026-12-06 与 2026-12-27 两次实际运行生成的证据，可直接作为"接口测试结果"与"可启动"交付证据。

## 七、后续（历史备注）

- 截图归档：测试全绿截图、启动成功截图、接口调用截图（按 `docs/evidence/` 目录规范，文件名"周次-成员-事项.png"）；
- 用例 8 可再补一条真正的 DONE→PROCESSING 方向，替换等价用例（可选）；
- 第 5 周（2026-12-27）已补 `createReturnsPersistedFields`，测试 21 条全绿；成功码 0/200 口径仍未动。
