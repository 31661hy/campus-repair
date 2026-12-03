## 做了什么

<!-- 对应《提交物清单》§3 的哪几个接口，例如：接口 1（POST /api/repairs）、接口 2（GET /api/repairs） -->
<!-- 改了哪些文件，按目录列：entity / dto / vo / mapper / service / controller -->

-

## 怎么测的

<!-- MockMvc 用例名，或 Apifox 请求截图路径；贴关键返回码，例如 {"code":200,"message":"新增成功"} -->

- 测试用例：
- 实测请求与返回：

## 影响范围

<!-- 是否改动公共类：Result、GlobalExceptionHandler、BusinessException、表结构、application.yml -->
<!-- 是否影响他人模块：分类 / 报修单 / 处理记录 之间的依赖 -->

- 公共类改动：无 / 有（说明）
- 表结构改动：无 / 有（必须同步 init.sql）
- 对他人模块影响：无 / 有（说明）

## 自查

- [ ] 参数校验已覆盖（必填、长度、手机号格式、分页边界）
- [ ] 异常路径已覆盖（400 参数错 / 404 不存在 / 业务冲突）
- [ ] 统一响应结构未被破坏（`{code, message, data, timestamp}`）
- [ ] 状态流转只放行合法流转，非法流转返回业务异常
- [ ] `mvn test` 通过（Tests run: N, Failures: 0, Errors: 0）
- [ ] 数据库演示数据未被测试污染（跑完后仍为 分类 5 / 工单 6 / 记录 3）
