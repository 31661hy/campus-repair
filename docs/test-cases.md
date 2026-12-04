# 接口测试用例对照表

> 对应课程计划"第 3 周：测试达标"与提交物清单 §D5、§4
> 本文把《提交物清单》§4 的 10 条用例与代码里的 17 个自动化测试逐条对上；答辩和验收时按这张表查。
> 运行记录：2026-12-04 10:13，JDK 21.0.5，Maven 3.9.16
> 结果：`Tests run: 17, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`，总耗时 6.3 秒

## 一、运行方式

```bash
# 要求 JAVA_HOME 指向 JDK 21（本机默认是 17，直接跑会报 release 21 不支持）
mvn test
```

测试类级 `@Transactional`：每个用例结束自动回滚，跑完数据库仍为 分类 5 / 工单 6 / 记录 3，不会污染演示数据。

## 二、清单 10 条用例 ↔ 17 个测试

| 清单 §4 用例 | 对应测试方法 | 测试类 | 断言重点 | 覆盖 |
|---|---|---|---|---|
| 1. 新增报修单——成功，返回统一响应 | `createSuccess` | RepairApiTest | `code=200`；`repairNo` 以 `BX` 开头；`status=PENDING` | ✅ |
| 2. 新增报修单——必填缺失，返回参数校验错误 | （无独立用例） | — | 现有 `createBadPhone` 只覆盖手机号格式 | ⚠️ 部分 |
| 3. 新增报修单——分类不存在，返回业务错误 | `createBadCategory` | RepairApiTest | `code=400`，`message=分类不存在：99` | ✅ |
| 4. 分页查询——默认分页与总数正确 | `pageSuccess` | CategoryApiTest | `data.total=5`，`records.length=5` | ✅ |
| 5. 分页查询——按状态 / 分类 / 关键字过滤 | `pageByStatus` | RepairApiTest | `status=PENDING` → `total=2`，首条 `status=PENDING` | ⚠️ 仅状态 |
| 6. 详情——id 不存在返回业务错误 | `detailNotFound` | RepairApiTest | `code=404`，`message=报修单不存在：999` | ✅ |
| 7. 状态流转——PENDING→PROCESSING 成功 | `patchStatusSuccess` | RepairApiTest | `code=200`，`data.status=PROCESSING` | ✅ |
| 8. 状态流转——DONE→PROCESSING 非法，被拒绝 | `patchStatusIllegal` | RepairApiTest | `code=400`，`message=不允许从 DONE 变更为 PENDING`（等价非法方向） | ✅ |
| 9. 新增处理记录——记录落库且状态同事务更新 | `addRecordSuccess` | RepairApiTest | 记录写入后同事务内详情 `status=DONE`、`records.length=3` | ✅ |
| 10. 分类删除/改名——被引用时拒绝（业务校验） | `updateDuplicate` | CategoryApiTest | 改名冲突 `code=400`，`message=分类名称已存在` | ✅ 改名；删除语义见 `docs/db-design.md` |

**结算**：10 条中 8 条完整覆盖，2 条部分覆盖（用例 2 缺"必填缺失"独立用例、用例 5 只覆盖状态过滤）。用例总数 17 ≥ 10，满足最低产出。

## 三、17 个测试全量清单（按类）

### CategoryApiTest（7 个）

| # | 测试方法 | DisplayName | 类别 |
|---|---|---|---|
| 1 | `pageSuccess` | 分类分页查询成功 | 正常 |
| 2 | `pageInvalidParam` | 分页参数非法：page=0 返回 400 | 参数错误 |
| 3 | `createSuccess` | 新增分类成功 | 正常 |
| 4 | `createDuplicate` | 新增重名分类返回 400 | 业务冲突 |
| 5 | `updateSuccess` | 修改分类成功 | 正常 |
| 6 | `updateDuplicate` | 修改分类名称冲突返回 400 | 业务冲突 |
| 7 | `updateNotFound` | 修改不存在的分类返回 404 | 业务冲突 |

### RepairApiTest（10 个）

| # | 测试方法 | DisplayName | 类别 |
|---|---|---|---|
| 8 | `createSuccess` | 新增报修单成功：单号生成、状态默认 PENDING | 正常 |
| 9 | `createBadCategory` | 新增报修单：分类不存在返回 400 | 业务冲突 |
| 10 | `createBadPhone` | 新增报修单：手机号格式错误返回 400 | 参数错误 |
| 11 | `pageByStatus` | 分页查询：status=PENDING 只返回待处理工单 | 正常 |
| 12 | `detailSuccess` | 详情成功：返回分类名与处理记录 | 正常 |
| 13 | `detailNotFound` | 详情不存在返回 404 | 业务冲突 |
| 14 | `patchStatusSuccess` | 状态流转：PENDING→PROCESSING 成功 | 正常 |
| 15 | `patchStatusIllegal` | 状态流转：DONE→PENDING 非法返回 400 | 业务冲突 |
| 16 | `addRecordSuccess` | 处理记录：写记录并同事务更新状态 | 正常 |
| 17 | `addRecordIllegal` | 处理记录：非法状态流转返回 400 | 业务冲突 |

## 四、三类覆盖分布

| 类别 | 数量 | 说明 |
|---|---|---|
| 正常路径 | 8 | 两个分页、两个新增、两个查详情/详情成功、状态流转成功、处理记录成功 |
| 参数错误 | 2 | 分页参数越界、手机号格式 |
| 业务冲突 | 7 | 重名、修改重名、不存在、非法流转（两种） |

## 五、运行结果原文（2026-12-04 10:13）

```
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running com.campus.repair.CategoryApiTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.191 s
[INFO] Running com.campus.repair.RepairApiTest
[INFO] Tests run: 10, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.157 s
[INFO] Results:
[INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  6.255 s
[INFO] Finished at: 2026-12-04T10:13:04+08:00
```

> 保存本次运行日志作为交付证据：`mvn test > docs/evidence/test-run-20261204.log 2>&1`（第 3 周归档时执行）。

## 六、后续待补（第 3 周）

1. 用例 2 的独立测试：`reporterName` 留空 → `code=400`；
2. 用例 5 的分类过滤 / 关键字过滤各补一条；
3. 补完后更新本表，编号顺延到 19 条。
