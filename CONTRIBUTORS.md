# 成员贡献说明（CONTRIBUTORS）

> 课程要求：最终提交仓库地址、成员贡献说明、分支/PR 截图或记录，以及 `v1.0.0` 标签。
> 当前状态：**由 1 人独立完成**，后续按模块拆分时在此更新（拆分计划见文末）。
> 最后更新：2026-12-03

## 一、参与成员

| 成员 | 仓库标识 | 角色 | 状态 |
|---|---|---|---|
| 【姓名待填】 | `31661hy` | 组长 / 全部模块（当前单人阶段） | 已提交 |
| 【组员姓名待填】 | 【待填】 | 待拆分模块（见文末） | 未开始 |
| 【组员姓名待填】 | 【待填】 | 待拆分模块（见文末） | 未开始 |

## 二、贡献明细（按模块）

| 模块 | 表 | 接口 | 测试 | PR 编号 |
|---|---|---|---|---|
| 报修单主模块 | `repair_order` | 1. POST `/api/repairs`<br>2. GET `/api/repairs`<br>3. GET `/api/repairs/{id}` | `RepairApiTest` 前半部分 | PR #1（`ce5b626`） |
| 状态流转与处理记录 | `repair_order`、`repair_record` | 4. PATCH `/api/repairs/{id}/status`<br>8. POST `/api/repairs/{id}/records` | `RepairApiTest` 后半部分 | PR #2（`d8d03b8`） |
| 分类模块 | `repair_category` | 5. GET `/api/categories`<br>6. POST `/api/categories`<br>7. PUT `/api/categories/{id}` | `CategoryApiTest` 7 个用例 | PR #1 / #2 |
| 数据库 | 三表 + 索引 + 演示数据 | — | — | `1cdfdab`（`init.sql`） |
| 接口测试 | — | 17 个 JUnit5 + MockMvc 用例 | `CategoryApiTest` + `RepairApiTest` | 待合并（`feature/hy-tests`，`41dce44`） |

## 三、提交记录（有效提交，可追溯）

| commit | 说明 | 归属 |
|---|---|---|
| `1cdfdab` | fix: 修复业务异常响应并重建三表 init.sql | 组长 |
| `ca38155` | feat: 完成报修单模块三个接口（新增/分页查询/详情） | 组长 |
| `6f4993b` | feat: 完成状态流转与处理记录接口（含事务），分类支持修改 | 组长 |
| `41dce44` | test: 新增 17 个 JUnit5 + MockMvc 接口测试 | 组长 |
| `ce5b626` / `d8d03b8` | Merge PR #1 / #2 | 组长 |

## 四、后续拆分计划（单人 → 三人）

按课程计划"纵向模块"原则拆分，拆分时每人都要满足：≥1 个被合并 PR、≥2 条有内容审查评论、≥3 个接口。

| 拟拆分给 | 模块 | 接手范围 |
|---|---|---|
| 组员 A | 分类模块 | `Category` / `CategoryMapper` / `CategoryService` / `CategoryController` + `CategoryApiTest` |
| 组员 B | 报修单查询与详情 | `GET /api/repairs`、`GET /api/repairs/{id}` + 对应测试 |
| 组长（保留） | 状态流转、处理记录、事务、文档与收尾 | `PATCH status`、`POST records`、README、OpenAPI、演示 |

> 拆分以"每人有独立 feature 分支 + PR"为前提；拆分前先建分支，再迁代码，最后交叉审查。
