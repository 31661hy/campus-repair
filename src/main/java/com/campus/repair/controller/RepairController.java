package com.campus.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.repair.common.Result;
import com.campus.repair.dto.RepairCreateDTO;
import com.campus.repair.dto.RepairRecordCreateDTO;
import com.campus.repair.dto.RepairStatusUpdateDTO;
import com.campus.repair.entity.RepairOrder;
import com.campus.repair.entity.RepairRecord;
import com.campus.repair.service.RepairService;
import com.campus.repair.vo.RepairDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 报修单接口。
 */
@Tag(name = "报修单", description = "报修单：新增、分页查询、详情、状态流转、处理记录")
@Validated
@RestController
@RequestMapping("/api/repairs")
public class RepairController {

    private final RepairService repairService;

    public RepairController(RepairService repairService) {
        this.repairService = repairService;
    }

    /**
     * POST /api/repairs
     * 新增报修单。请求体示例：
     * <pre>{"reporterName":"张小明","reporterPhone":"13800000001","categoryId":1,
     *       "location":"3号教学楼302","description":"空调不制冷"}</pre>
     */
    @Operation(summary = "新增报修单", description = "校验必填字段、手机号格式与分类是否存在，生成报修单号")
    @PostMapping
    public Result<RepairOrder> create(@Validated @RequestBody RepairCreateDTO dto) {
        return Result.ok("新增成功", repairService.create(dto));
    }

    /**
     * GET /api/repairs?page=1&size=10&status=PENDING&categoryId=1&keyword=空调
     * 分页 + 条件查询。
     */
    @Operation(summary = "分页条件查询报修单", description = "支持按状态、分类、关键字过滤，page/size 有边界校验")
    @GetMapping
    public Result<Page<RepairOrder>> page(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "page 不能小于 1") long page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "size 不能小于 1")
            @Max(value = 100, message = "size 不能大于 100") long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword) {
        return Result.ok("查询成功", repairService.pageQuery(page, size, status, categoryId, keyword));
    }

    /**
     * GET /api/repairs/{id}
     * 详情：报修单字段 + 分类名称 + 处理记录列表。
     */
    @Operation(summary = "查询报修单详情", description = "返回报修单字段、分类名称与全部处理记录；不存在返回 404 业务码")
    @GetMapping("/{id}")
    public Result<RepairDetailVO> detail(@PathVariable Long id) {
        return Result.ok("查询成功", repairService.getDetail(id));
    }

    /**
     * PATCH /api/repairs/{id}/status
     * 修改状态。合法流转：
     * PENDING→PROCESSING、PROCESSING→DONE、PENDING→CANCELLED；其余拒绝。
     */
    @Operation(summary = "修改报修状态", description = "只放行 PENDING→PROCESSING、PROCESSING→DONE、PENDING→CANCELLED，其余流转抛业务异常")
    @PatchMapping("/{id}/status")
    public Result<RepairOrder> updateStatus(@PathVariable Long id,
                                            @Validated @RequestBody RepairStatusUpdateDTO dto) {
        return Result.ok("状态更新成功", repairService.updateStatus(id, dto.getStatus()));
    }

    /**
     * POST /api/repairs/{id}/records
     * 新增处理记录，并同事务把报修单状态改成新状态。
     */
    @Operation(summary = "新增处理记录", description = "写处理记录与更新报修单状态在同一个事务里，任一步失败整体回滚")
    @PostMapping("/{id}/records")
    public Result<RepairRecord> addRecord(@PathVariable Long id,
                                          @Validated @RequestBody RepairRecordCreateDTO dto) {
        return Result.ok("处理记录已保存", repairService.addRecord(id, dto));
    }
}
