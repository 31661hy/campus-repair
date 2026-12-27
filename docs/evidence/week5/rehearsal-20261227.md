# 第 5 周复演记录（2026-12-27）

> 对象：工作区副本（第 4 周代码包 `75bda7c` 快照 + 第 5 周分类回填修复）
> 目的：验证第 5 周改动后，演示脚本 A1—A9 / B1—B2 / C1—C4 仍全过；不是录屏。
> 原始返回：`docs/evidence/week5/rehearsal-20261227.log`

## 一、环境与构建

| 项 | 结果 |
|---|---|
| JDK | 21（`C:\Program Files\Java\jdk-21`） |
| Maven | 3.9.16（IDEA 内置） |
| 数据库 | 本地 MySQL 8.3，`campus_repair`，执行 `init.sql` 后 分类 5 / 工单 6 / 记录 3 |
| `mvn test` | `Tests run: 21, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`，8.498 s（见 `test-run-20261227.log`） |
| `mvn -DskipTests package` | `BUILD SUCCESS`，1.768 s，生成 `target/repair-0.0.1-SNAPSHOT.jar`（34,383,254 字节） |
| 启动 | `Started CampusRepairApplication in 2.579 seconds`，端口 8080（见 `app-startup-20261227.log`） |

## 二、15 步复演结果

| 步骤 | 场景 | 结果（原始返回摘要） |
|---|---|---|
| A1 | 分类列表 | code=200，total=5 |
| A2 | 新增分类 | code=200，newCategoryId=6；返回 `deleted=0`、`createdAt=2026-12-27T09:34:26`、`updatedAt=2026-12-27T09:34:26`（第 5 周回填修复生效） |
| A3 | 修改分类 | code=200，name=空调维修（演示） |
| A4 | 新增报修单 | code=200，newOrderId=7，repairNo=BX202612270001，status=PENDING |
| A5 | 分页条件查询 | code=200，total=1 |
| A6 | 详情 | code=200，categoryName=空调维修（演示），records=0，status=PENDING |
| A7 | 新增处理记录（事务成功） | code=200，recordId=4 |
| A8 | 详情再查 | code=200，status=PROCESSING，records=1 |
| A9 | 状态流转 PROCESSING→DONE | code=200，status=DONE |
| B1 | 参数校验失败 | code=400，message 列出 location / reporterPhone / reporterName 三个字段错误 |
| B2 | page=0 边界 | code=400，`page.page: page 不能小于 1` |
| C1 | 非法流转 DONE→PENDING | code=400，不允许从 DONE 变更为 PENDING |
| C2 | 重复分类名 | code=400，分类名称已存在：空调维修（演示） |
| C3 | 非法状态加记录 | code=400，不允许从 DONE 变更为 PENDING |
| C4 | 失败后详情核对 | code=200，status=DONE，records=1（无脏数据） |
| D1 | Swagger api-docs | paths=6，operations=8 |

## 三、数据还原

复演后库为 分类 6 / 工单 7 / 记录 4；执行 `init.sql` 后恢复 分类 5 / 工单 6 / 记录 3，状态分布 PENDING 2 / PROCESSING 2 / DONE 1 / CANCELLED 1（同 `db-restore-20261227.txt` 的核对方式）。应用已停止。

## 四、与 2026-12-17 首次彩排对比

- 两次都按同一脚本跑 15 步全过；本次 A2 返回的 `createdAt` / `updatedAt` / `deleted` 已不再为 null（第 5 周修复）；
- 测试 20 → 21 条，全绿；启动 2.395 s → 2.579 s（不同次运行，属正常波动）；
- 本次只复演接口，不涉及录制；演示视频仍未录。
- 本次在工作区副本的本地 git 仓库操作，未访问工作区外目录、未操作 GitHub 远程仓库。
