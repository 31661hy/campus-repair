# Skill：校园报修 8 接口冒烟自测（repair-api-smoke）

> 项目专用 AI Skill · 第 1 组 · 校园报修管理系统
> 用途：服务启动后，用 10 条请求在 30 秒内确认 8 个接口可调、错误校验生效、演示数据未被污染。

## 一、什么时候用

- 改完 Controller / Service / DTO，提交前想快速确认没把接口改坏；
- 答辩或演示前，确认服务能起来、8 个接口都能返回；
- 不想跑 `mvn test`（要连库、耗时更长）时的轻量回归。

## 二、前置条件

- 服务已启动，端口 8080（`java -jar target/repair-0.0.1-SNAPSHOT.jar`）；
- 演示库处于 `init.sql` 初始状态（分类 5 条 / 工单 6 条 / 处理记录 3 条）；
- PowerShell 7（本机验证环境）；用 curl 时注意 Windows 下 JSON 引号转义。

## 三、执行步骤（10 条请求）

| # | 请求 | 期望结果 |
|---|---|---|
| 1 | `GET /api/categories?page=1&size=10` | `code=200`，`data.total=5` |
| 2 | `POST /api/categories`，body `{"name":""}` | `code=400`，message 含「分类名称不能为空」 |
| 3 | `PUT /api/categories/9999`，body `{"name":"不存在分类"}` | `code=404`，message 含「分类不存在：9999」 |
| 4 | `GET /api/repairs?page=1&size=10` | `code=200`，`data.total=6` |
| 5 | `POST /api/repairs`，缺 `reporterName` | `code=400`，message 含「报修人姓名不能为空」 |
| 6 | `GET /api/repairs/2` | `code=200`，`categoryName=网络故障`，`records` 2 条 |
| 7 | `PATCH /api/repairs/3/status`，body `{"status":"PENDING"}` | `code=400`，message 含「不允许从 DONE 变更为 PENDING」 |
| 8 | `POST /api/repairs/2/records`，缺 `content` | `code=400`，message 含「处理说明不能为空」 |
| 9 | `PUT /api/categories/9999`，空 body | `code=400`，message 含「请求体格式错误」 |
| 10 | `PATCH /api/repairs/3/status`，body `{"status":"XXX"}` | `code=400`，message 含「状态参数不合法」 |

### PowerShell 执行写法（本机已实测）

```powershell
$base = 'http://localhost:8080'
function TryReq($label, $method, $url, $json) {
    $h = @{ Uri = ($base + $url); Method = $method; UseBasicParsing = $true; SkipHttpErrorCheck = $true }
    if ($json) { $h['Body'] = $json; $h['ContentType'] = 'application/json' }
    $r = Invoke-WebRequest @h
    "$label | HTTP=$($r.StatusCode) | $($r.Content)"
}
```

> 注意：`Invoke-WebRequest` 的参数要用**哈希表 splatting**（`@h`），不要用数组 splatting，否则会报「找不到接受自变量的位置参数」。

## 四、检查点（硬规则）

1. **看 `code` 不看 HTTP**：本项目 HTTP 状态一律 200，业务结果在 `code` 字段；
2. **不写库**：8 个接口里的写接口只用非法请求覆盖，绝不发会成功的写请求，避免污染演示数据（合法写路径交给 `mvn test`）；
3. **每轮结束复查**：`GET /api/categories` 仍 `total=5`、`GET /api/repairs` 仍 `total=6`，否则说明有请求落了脏数据，必须先查清；
4. 任何一条 message 与期望不符，贴返回原文，不猜测、不跳过。

## 五、输出格式

| # | 接口 | 期望 code | 实际 code | 实际 message | 结论 |
|---|---|---|---|---|---|

最后一行给结论：`PASS（10/10）` 或 `FAIL（列出不符项编号与原文）`。

## 六、失败处置

- 连接被拒：先确认 java 进程在跑、端口 8080 已监听，再重试；
- 某条 500：把启动日志尾部贴出来，按异常栈定位，不要用「环境问题」含糊过去；
- 数据被改：立刻重跑 `init.sql` 恢复 5/6/3，并在记录里写明是哪条请求造成的。
