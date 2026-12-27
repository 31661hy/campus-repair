# 校园报修管理系统

> 第 1 组 · 后端项目（3 人组）
> Java 21 / Spring Boot 3.2.5 / MyBatis-Plus 3.5.8 / MySQL 8
> 只做后端 + HTTP 接口，不做 JWT / RBAC / 前端 / 部署。

## 一、项目是干什么的

校园里报修（水管、网络、桌椅、空调）走一个简单闭环：

```
报修单新增 → 分类选择 → 状态流转 → 分页查询 → 处理记录
```

四类状态：`PENDING`（待处理）→ `PROCESSING`（处理中）→ `DONE`（已完成），`PENDING` 也可以直接 `CANCELLED`（已取消）；其余流转后端一律拒绝。

## 二、目录结构

```
campus-repair/
├─ init.sql                     # 建库 + 三张表 + 索引 + 演示数据（单文件，可重复执行）
├─ pom.xml
├─ docs/
│  ├─ db-design.md              # 表设计评审：每个字段/索引为什么存在
│  ├─ test-cases.md             # 10 条课程用例 ↔ 21 个测试对照表
│  ├─ demo-script.md            # 5—8 分钟演示脚本（时间轴 + 8 接口请求 + 口播稿）
│  ├─ openapi.json              # 导出的 OpenAPI 3.0 文档（8 个接口）
│  ├─ ai-skill/                 # 项目专用 AI Skill（8 接口冒烟自测）+ 两次使用记录
│  └─ evidence/                 # 测试报告、启动日志、Swagger 截图、彩排记录等证据
├─ .github/PULL_REQUEST_TEMPLATE.md
├─ CONTRIBUTORS.md
└─ src/
   ├─ main/java/com/campus/repair/
   │  ├─ CampusRepairApplication.java
   │  ├─ common/      Result（统一响应）
   │  ├─ exception/   BusinessException + GlobalExceptionHandler
   │  ├─ config/      MybatisPlusConfig（分页插件）
   │  ├─ entity/      Category / RepairOrder / RepairRecord
   │  ├─ dto/ vo/     RepairCreateDTO / RepairStatusUpdateDTO / RepairRecordCreateDTO / RepairDetailVO
   │  ├─ mapper/      MyBatis-Plus Mapper
   │  ├─ service/     接口 + impl（事务在 RepairServiceImpl）
   │  ├─ controller/  CategoryController / RepairController
   │  └─ enums/       RepairStatus（状态机）
   ├─ main/resources/application.yml
   └─ test/java/com/campus/repair/   CategoryApiTest / RepairApiTest（21 个用例）
```

## 三、环境要求

| 组件 | 版本 | 说明 |
|---|---|---|
| JDK | 21 | `JAVA_HOME` 必须指向 JDK 21；本机默认 JAVA_HOME 是 17，直接 `mvn test` 会报 `release 21 not supported` |
| Maven | 3.9.x | 可用 IDE 内置 Maven：`C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd` |
| MySQL | 8.0+ | 本地 3306，库名 `campus_repair`，字符集 utf8mb4 |

## 四、从零跑起来（四步）

### 1. 建库建表

```bash
# ⚠️ init.sql 会 DROP DATABASE campus_repair，只在本地开发库执行
mysql -u root -p < init.sql
```

脚本末尾有自检 SELECT，应输出：

```
repair_category  5
repair_order     6
repair_record    3
```

演示数据覆盖四种状态（PENDING 2 / PROCESSING 2 / DONE 1 / CANCELLED 1），答辩现场直接有数据可演示。

### 2. 改数据库密码

`src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/campus_repair?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: 【改成你本机 MySQL 的密码】
```

### 3. 启动

```bash
mvn spring-boot:run
# 或先打包：mvn clean package -DskipTests，再 java -jar target/repair-0.0.1-SNAPSHOT.jar
```

启动后端口 8080，可用浏览器直接访问 `http://localhost:8080/api/categories` 验证。

### 4. 跑测试

```bash
# 同样需要 JAVA_HOME 指向 JDK 21
mvn test
```

期望结果：`Tests run: 21, Failures: 0, Errors: 0`，`BUILD SUCCESS`。测试带 `@Transactional` 回滚，不会污染演示数据。

## 五、8 个接口

| # | 方法 | 路径 | 说明 |
|---|---|---|---|
| 1 | POST | `/api/repairs` | 新增报修单（姓名/电话/位置必填，分类必须存在） |
| 2 | GET | `/api/repairs` | 分页 + 条件查询（`status` / `categoryId` / `keyword`，`page=1&size=10`） |
| 3 | GET | `/api/repairs/{id}` | 详情（含分类名、全部处理记录） |
| 4 | PATCH | `/api/repairs/{id}/status` | 状态流转（只放行合法流转） |
| 5 | GET | `/api/categories` | 分类列表（分页，只查未删除） |
| 6 | POST | `/api/categories` | 新增分类（名称查重） |
| 7 | PUT | `/api/categories/{id}` | 修改分类（存在性校验 + 名称查重） |
| 8 | POST | `/api/repairs/{id}/records` | 新增处理记录（写记录 + 更新状态，同一事务） |

### Swagger UI 接口文档

启动后用浏览器打开：

- Swagger UI：`http://localhost:8080/swagger-ui.html`（会跳到 `/swagger-ui/index.html`）
- OpenAPI JSON：`http://localhost:8080/v3/api-docs`（仓库内已导出 `docs/openapi.json`，可直接导入 Postman / Apifox）

页面按「报修分类 / 报修单」两个分组展示，8 个接口每个都有中文说明，可展开点 **Try it out** 直接调接口。

## 六、统一响应与错误码

所有接口 HTTP 状态码统一 200，业务结果放在 `code` 字段：

```json
{ "code": 200, "message": "操作成功", "data": { ... }, "timestamp": 1762912345678 }
```

| code | 含义 |
|---|---|
| 200 | 成功 |
| 400 | 参数校验失败 / 业务规则不满足（重名、非法流转、分类不存在） |
| 404 | 资源不存在 |
| 500 | 服务端异常（兜底，不返回堆栈） |

> 口径说明：课程计划原文写"`code = 0` 成功"，当前实现沿用 HTTP 风格 `200`；两者只差成功码，错误码一致。第 1 周周报已记录此分歧，最终以组内定稿为准。

## 七、两个演示要点

完整 5—8 分钟演示流程、逐条请求与口播稿见 `docs/demo-script.md`，彩排实测见 `docs/evidence/rehearsal-20261217.md`。

1. **业务校验失败**：`PATCH /api/repairs/3/status` 传 `{"status":"PENDING"}`（DONE→PENDING 非法）→ 返回 `{"code":400,"message":"不允许从 DONE 变更为 PENDING"}`。
2. **事务成功**：`POST /api/repairs/2/records` 写处理记录的同时把状态改成 `DONE`，随后 `GET /api/repairs/2` 能看到记录数 2→3 且状态已变；中途异常则记录与状态一起回滚。

## 八、已知说明

- **分类不提供物理删除**：删除语义用 `enabled=false` 停用；逻辑删除位 `deleted` 由 MyBatis-Plus 全局过滤（对应清单 §4 第 10 条的"删除被引用拒绝"，实际以"改名冲突被拒"用例覆盖）。
- 新增分类接口返回数据库回填的 `createdAt` / `updatedAt` / `deleted`（2026-12-27 修复，并新增 1 条测试覆盖）；演示数据在 `init.sql` 末尾，`data.sql` 拆分为后续交付项。
