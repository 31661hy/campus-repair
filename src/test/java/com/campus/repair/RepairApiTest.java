package com.campus.repair;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 报修单接口测试（MockMvc，不启动真实 Tomcat）。
 * <p>
 * 测试依赖 init.sql 的 6 条演示工单（1 待处理 / 2 处理中 / 3 已完成 / 4 待处理 / 5 已取消 / 6 处理中）；
 * 类级 @Transactional 让每个用例结束后回滚。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RepairApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("新增报修单成功：单号生成、状态默认 PENDING")
    void createSuccess() throws Exception {
        mockMvc.perform(post("/api/repairs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding("UTF-8")
                        .content("{\"reporterName\":\"测试同学\",\"reporterPhone\":\"13900000001\","
                                + "\"categoryId\":1,\"location\":\"测试楼101\",\"description\":\"测试报修\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.repairNo").exists())
                .andExpect(jsonPath("$.data.repairNo").value(org.hamcrest.Matchers.startsWith("BX")))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    @DisplayName("新增报修单：分类不存在返回 400")
    void createBadCategory() throws Exception {
        mockMvc.perform(post("/api/repairs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding("UTF-8")
                        .content("{\"reporterName\":\"测试同学\",\"reporterPhone\":\"13900000001\","
                                + "\"categoryId\":99,\"location\":\"测试楼101\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("分类不存在：99"));
    }

    @Test
    @DisplayName("新增报修单：手机号格式错误返回 400")
    void createBadPhone() throws Exception {
        mockMvc.perform(post("/api/repairs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding("UTF-8")
                        .content("{\"reporterName\":\"测试同学\",\"reporterPhone\":\"123\","
                                + "\"categoryId\":1,\"location\":\"测试楼101\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("分页查询：status=PENDING 只返回待处理工单")
    void pageByStatus() throws Exception {
        mockMvc.perform(get("/api/repairs").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].status").value("PENDING"));
    }

    @Test
    @DisplayName("详情成功：返回分类名与处理记录")
    void detailSuccess() throws Exception {
        mockMvc.perform(get("/api/repairs/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.categoryName").value("网络故障"))
                .andExpect(jsonPath("$.data.records.length()").value(2));
    }

    @Test
    @DisplayName("详情不存在返回 404")
    void detailNotFound() throws Exception {
        mockMvc.perform(get("/api/repairs/999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("报修单不存在：999"));
    }

    @Test
    @DisplayName("状态流转：PENDING→PROCESSING 成功")
    void patchStatusSuccess() throws Exception {
        mockMvc.perform(patch("/api/repairs/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding("UTF-8")
                        .content("{\"status\":\"PROCESSING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value("PROCESSING"));
    }

    @Test
    @DisplayName("状态流转：DONE→PENDING 非法返回 400")
    void patchStatusIllegal() throws Exception {
        mockMvc.perform(patch("/api/repairs/3/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding("UTF-8")
                        .content("{\"status\":\"PENDING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("不允许从 DONE 变更为 PENDING"));
    }

    @Test
    @DisplayName("处理记录：写记录并同事务更新状态")
    void addRecordSuccess() throws Exception {
        mockMvc.perform(post("/api/repairs/2/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding("UTF-8")
                        .content("{\"handlerName\":\"赵师傅\",\"content\":\"测试处理记录\",\"status\":\"DONE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content").value("测试处理记录"));

        // 同一事务内验证：状态已变为 DONE，处理记录从 2 条变 3 条
        mockMvc.perform(get("/api/repairs/2"))
                .andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.records.length()").value(3));
    }

    @Test
    @DisplayName("处理记录：非法状态流转返回 400")
    void addRecordIllegal() throws Exception {
        mockMvc.perform(post("/api/repairs/3/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding("UTF-8")
                        .content("{\"handlerName\":\"赵师傅\",\"content\":\"非法变更\",\"status\":\"PROCESSING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("新增报修单：必填字段缺失返回 400")
    void createMissingField() throws Exception {
        mockMvc.perform(post("/api/repairs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding("UTF-8")
                        .content("{\"reporterPhone\":\"13900000001\","
                                + "\"categoryId\":1,\"location\":\"测试楼101\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("报修人姓名不能为空")));
    }

    @Test
    @DisplayName("分页查询：按分类过滤")
    void pageByCategory() throws Exception {
        mockMvc.perform(get("/api/repairs").param("categoryId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].categoryId").value(1));
    }

    @Test
    @DisplayName("分页查询：按关键字过滤")
    void pageByKeyword() throws Exception {
        mockMvc.perform(get("/api/repairs").param("keyword", "图书馆"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].repairNo").value("BX202611260005"));
    }
}
