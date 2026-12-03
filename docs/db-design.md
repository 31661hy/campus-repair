# 表设计评审 · 校园报修管理系统

> 对应课程计划"第 2 周第 2 天：表设计评审（ER 图 + init.sql 初版 + 每个索引写一句理由）"
> 依据：`init.sql`（3 表版，已实测）；提交物清单 §D3
> 用途：组内评审用；答辩时"这张表为什么这么拆""为什么加这个索引"的答案都在这里
> 日期：2026-12-03

## 一、评审结论（先给结论）

- 三张表定稿：`repair_category`（分类）→ `repair_order`（报修单）→ `repair_record`（处理记录）。
- 演示数据：分类 5 条 / 工单 6 条 / 记录 3 条，工单覆盖 PENDING、PROCESSING、DONE、CANCELLED 四种状态（清单要求 3/6/3，分类多 2 条属正常覆盖）。
- 结论：**表结构与索引可定稿**，无需返工。遗留 3 条待组内确认事项见第七节。

## 二、ER 关系（文字版）

```
repair_category  1 ──── N  repair_order  1 ──── N  repair_record
   (分类)                      (报修单)                  (处理记录)

- 一个分类下可以有多张报修单        （category_id 外键）
- 一张报修单可以有多条处理记录      （repair_id 外键）
- 报修单是主表：状态、地点、报修人都在它上面
- 处理记录是追加型明细：只写不改，值得按时间顺序全量展示
```

## 三、逐字段说明（回答"这个字段为什么存在"）

### 3.1 `repair_category`（报修分类）

| 字段 | 类型 / 约束 | 为什么存在 |
|---|---|---|
| `id` | BIGINT UNSIGNED PK AUTO_INCREMENT | 主键，被 `repair_order.category_id` 引用；无符号防止负数 id |
| `name` | VARCHAR(50) NOT NULL | 分类名称（水电维修、网络故障…），报修时下拉选择；业务唯一由服务层保证 |
| `sort` | INT NOT NULL DEFAULT 0 | 列表排序值，越小越靠前；运营侧可调 |
| `enabled` | TINYINT(1) NOT NULL DEFAULT 1 | 业务开关：停用的分类不再出现在选择列表，但历史工单仍能显示其名称 |
| `deleted` | TINYINT NOT NULL DEFAULT 0 | 逻辑删除位：物理删除会让历史工单的 `category_id` 悬空 |
| `created_at` | DATETIME DEFAULT CURRENT_TIMESTAMP | 审计：知道分类何时建立 |
| `updated_at` | DATETIME … ON UPDATE CURRENT_TIMESTAMP | 审计：改过名/改过排序能看出来，不靠应用层手动写 |

### 3.2 `repair_order`（报修单）

| 字段 | 类型 / 约束 | 为什么存在 |
|---|---|---|
| `id` | BIGINT UNSIGNED PK AUTO_INCREMENT | 主键，被 `repair_record.repair_id` 引用；接口路径用 id |
| `repair_no` | VARCHAR(32) NOT NULL，唯一索引 | 对外单号（`BX202612030001`）：可打印、可口头报修、可贴设备上；独立于 id 是因为它要能对用户讲 |
| `reporter_name` | VARCHAR(50) NOT NULL | 报修人姓名，现场找人用 |
| `reporter_phone` | VARCHAR(20) NOT NULL | 报修人电话；用 VARCHAR 不用 BIGINT：电话有前导 0、不参与运算、要支持格式校验 |
| `category_id` | BIGINT UNSIGNED NOT NULL，外键 | 分类归属；外键保证不会指向不存在的分类 |
| `location` | VARCHAR(200) NOT NULL | 报修地点（3号教学楼302），维修师傅上门的第一信息 |
| `description` | TEXT NULL | 问题详细描述；可空：只填基础信息也能提交，不强制写长文 |
| `status` | VARCHAR(20) NOT NULL DEFAULT 'PENDING' | 状态：PENDING / PROCESSING / DONE / CANCELLED；存枚举名而不是数字，演示和排查直接可读 |
| `deleted` | TINYINT NOT NULL DEFAULT 0 | 逻辑删除：被处理记录外键引用，物理删除会连带破坏历史 |
| `created_at` | DATETIME DEFAULT CURRENT_TIMESTAMP | 列表默认按时间倒序；也是"多久没人处理"的依据 |
| `updated_at` | DATETIME … ON UPDATE CURRENT_TIMESTAMP | 状态流转、改分类时自动刷新，列表能看出最后动过的时间 |

### 3.3 `repair_record`（处理记录）

| 字段 | 类型 / 约束 | 为什么存在 |
|---|---|---|
| `id` | BIGINT UNSIGNED PK AUTO_INCREMENT | 主键 |
| `repair_id` | BIGINT UNSIGNED NOT NULL，外键 | 归属哪张报修单；详情页按它一次查全部记录 |
| `handler_name` | VARCHAR(50) NOT NULL | 处理人姓名（赵师傅…），责任可追溯 |
| `content` | VARCHAR(500) NOT NULL | 处理说明（"更换网线并重置交换机端口"）；500 字足够一次处理描述 |
| `deleted` | TINYINT NOT NULL DEFAULT 0 | 与另外两表一致的逻辑删除口径 |
| `created_at` | DATETIME DEFAULT CURRENT_TIMESTAMP | 处理时间线排序 |

**为什么这张表没有 `updated_at`**：处理记录是"事实追加"，写进去就不改；改记录等于改历史，不设这个字段本身就是在约束行为。

## 四、索引与约束：每个索引一句理由

| 索引 / 约束 | 所在表 | 一句话理由 |
|---|---|---|
| `uk_repair_no`（唯一） | repair_order | 单号必须唯一；按单号查询一次命中；同时兜住并发生成重复单号 |
| `idx_order_status_created`（联合） | repair_order | 列表默认"按状态筛、按创建时间倒序"，联合索引前缀直接可用，不用回表扫全表 |
| `idx_order_category` | repair_order | 按分类筛选；外键校验时也能加速定位 |
| `idx_record_repair` | repair_record | 详情页一次查某张单的全部处理记录 |
| `idx_category_name`（普通，非唯一） | repair_category | 服务层查重前先走索引；**故意不建唯一索引**：逻辑删除后同名分类要能重建，唯一索引会卡住 |
| `idx_category_sort` | repair_category | 分类列表按 `sort` 排序，避免每次 filesort |
| `fk_order_category`（RESTRICT） | repair_order | 分类被工单引用时禁止物理删除，杜绝孤儿数据 |
| `fk_record_order`（RESTRICT） | repair_record | 报修单被记录引用时禁止物理删除 |
| `ON UPDATE CASCADE` | 两处外键 | id 实际不会变，保留级联仅作兜底 |

## 五、几个会被追问的设计决策

1. **为什么不用物理删除**：三张表互相引用，物理删除会制造悬空外键；统一用 `deleted` 逻辑删除，MyBatis-Plus 全局过滤，代码里"查不到"就等于不存在。
2. **`enabled` 和 `deleted` 为什么不合并**：`enabled` 是业务开关（暂时不接这类报修），`deleted` 是数据撤除（录错了要撤）。两件事分开，停用的分类历史工单还能正常显示。
3. **`status` 为什么不用 TINYINT 或数据库 CHECK 约束**：四种状态由 Java 枚举 `RepairStatus` + 状态机校验保证，库层只存字符串；两处维护枚举值容易不一致，所以不另加 CHECK。
4. **为什么用外键**：单机演示环境里可能有人直接拿 SQL 工具改库，外键是最后一道兜底；代价是插入顺序必须"分类 → 工单 → 记录"。
5. **`utf8mb4` + `+08:00`**：中文姓名地点要 utf8mb4；时间统一东八区，避免展示时差 8 小时。

## 六、与提交物清单 §D3 对照

| 清单要求 | 现状 | 判定 |
|---|---|---|
| 3 张表（表名与字段要点） | 三表齐全，字段与清单一致，另加 `deleted` 逻辑删除位 | ✅ 覆盖 |
| `repair_order` 索引：`repair_no` 唯一、`(status, created_at)`、`(category_id)` | 全部已建 | ✅ 覆盖 |
| `repair_record(repair_id)` 索引 | 已建 | ✅ 覆盖 |
| 字符集 `utf8mb4`、时区 `+08:00`、主键 `BIGINT AUTO_INCREMENT` | 已落实（JDBC 连接串带 `serverTimezone=Asia/Shanghai`） | ✅ 覆盖 |
| 演示数据：3 分类 + 6 工单 + 3 记录 | 5 分类 + 6 工单 + 3 记录 | ✅ 超出（多 2 个分类） |
| `init.sql` 单文件、可重复执行 | 单文件，含 DROP + 自检 SELECT，已实测 | ✅ 覆盖 |

## 七、待组内确认（3 条）

1. **成功码口径**：课程计划 §八写 `code = 0` 成功，当前代码 `200`。建议统一到代码侧（200），文档改一句；待确认。
2. **分类"删除"语义**：当前不提供 DELETE 接口，删除用 `enabled=false` 停用（清单 §4 第 10 条测试写"删除被引用时拒绝"，与接口清单第 7 条"PUT 修改"措辞不一致，需在 README 说明）。
3. **`data.sql` 是否拆分**：课程计划第 4 周第 3 天要求 `data.sql` 演示数据一键还原；当前演示数据在 `init.sql` 末尾，第 4 周再拆。

## 八、评审通过标准（自查）

- [x] 每张表的每个字段都有一句"为什么存在"
- [x] 每个索引都有一句理由，能回答"为什么不建另一个"
- [x] ER 关系能口述：分类 → 工单 → 记录，一对多
- [x] 演示数据覆盖四种状态，答辩现场有数据可演示
- [x] 与 `init.sql` 实际文件逐字对齐（本文件所有字段/索引均来自 `init.sql`）
