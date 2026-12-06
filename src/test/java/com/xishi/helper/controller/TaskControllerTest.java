package com.xishi.helper.controller;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.dto.TaskPageResponse;
import com.xishi.helper.dto.UpdateTaskRequest;
import com.xishi.helper.entity.Member;
import com.xishi.helper.entity.Task;
import com.xishi.helper.repository.MemberRepository;
import com.xishi.helper.security.JwtAuthenticationFilter;
import com.xishi.helper.security.JwtService;
import com.xishi.helper.security.SecurityConfig;
import com.xishi.helper.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        TaskControllerTest.JwtTestConfiguration.class
})
@TestPropertySource(properties = {
        "app.cors.allowed-origin-patterns=https://*.cpolar.top,http://localhost:*"
})
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private MemberRepository memberRepository;

    @Test
    void getTasksWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("请先登录"));
    }

    @Test
    void corsAllowsTrustedCpolarOrigin() throws Exception {
        String origin = "https://demo-example.r19.cpolar.top";

        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,accept"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", origin));
    }

    @Test
    void corsRejectsUntrustedOrigin() throws Exception {
        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "https://attacker.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getTasksWithValidJwtReturnsCurrentUsersTasks() throws Exception {
        Task task = new Task();
        task.setId(1L);
        task.setTitle("买喜糖");
        task.setOwnerMemberId(1L);
        task.setOwnerName("新郎");
        task.setStatus("TODO");

        Member groom = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(groom));
        when(taskService.getTasks(1L, null)).thenReturn(List.of(task));
        String token = jwtService.generateAccessToken(groom);

        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].title").value("买喜糖"))
                .andExpect(jsonPath("$.data[0].ownerName").value("新郎"));
    }
    @Test
    void getTaskCountWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/tasks/count"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("请先登录"));
    }
    @Test
    void getTaskCountWithValidJwtReturnsCurrentMembersCount() throws Exception {
        Member groom = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");

        when(memberRepository.findById(1L))
                .thenReturn(java.util.Optional.of(groom));

        when(taskService.countTasks(1L))
                .thenReturn(2L);

        String token = jwtService.generateAccessToken(groom);

        mockMvc.perform(get("/api/tasks/count")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.count").value(2));
    }

    @Test
    void createTaskWithBlankTitleReturnsUnifiedBadRequest() throws Exception {
        Member groom = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(groom));
        String token = jwtService.generateAccessToken(groom);

        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "   ",
                                  "dueTime": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("任务标题不能为空"));
    }

    @Test
    void createTaskWithTooLongTitleReturnsBadRequest() throws Exception {
        Member groom = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(groom));
        String token = jwtService.generateAccessToken(groom);
        String body = """
                {
                  "title": "%s",
                  "dueTime": null
                }
                """.formatted("x".repeat(256));

        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("任务标题不能超过 255 个字符"));
    }

    @Test
    void updateTaskWithInvalidStatusReturnsUnifiedBadRequest() throws Exception {
        Member groom = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(groom));
        String token = jwtService.generateAccessToken(groom);

        mockMvc.perform(patch("/api/tasks/1/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "INVALID"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message")
                        .value("任务状态必须为 TODO、DOING 或 DONE"));
    }

    @Test
    void getTasksWithPaginationReturnsCompatiblePageEnvelope() throws Exception {
        Member groom = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        Task task = new Task();
        task.setId(8L);
        task.setTitle("确认主桌名单");
        task.setOwnerMemberId(1L);
        task.setOwnerName("新郎");
        task.setStatus("TODO");
        TaskPageResponse page = new TaskPageResponse(
                List.of(task),
                1,
                0,
                10,
                1,
                false);

        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(groom));
        when(taskService.getTasksPage(1L, null, 0, 10)).thenReturn(page);
        String token = jwtService.generateAccessToken(groom);

        mockMvc.perform(get("/api/tasks")
                        .param("page", "0")
                        .param("size", "10")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(8))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(10))
                .andExpect(jsonPath("$.data.hasNext").value(false));
    }

    @Test
    void getTasksWithNonNumericPageReturnsUnifiedBadRequest() throws Exception {
        Member groom = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(groom));
        String token = jwtService.generateAccessToken(groom);

        mockMvc.perform(get("/api/tasks")
                        .param("page", "not-a-number")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("请求参数格式不正确：page"));
    }

    @Test
    void putTaskUpdatesOnlyTheCurrentMembersTask() throws Exception {
        Member groom = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        Task updated = new Task();
        updated.setId(8L);
        updated.setTitle("确认主桌名单和座位");
        updated.setOwnerMemberId(1L);
        updated.setOwnerName("新郎");
        updated.setStatus("TODO");
        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(groom));
        when(taskService.updateTask(eq(8L), eq(1L), any(UpdateTaskRequest.class)))
                .thenReturn(updated);
        String token = jwtService.generateAccessToken(groom);

        mockMvc.perform(put("/api/tasks/8")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "确认主桌名单和座位",
                                  "dueTime": "2026-12-01T18:30:00"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(8))
                .andExpect(jsonPath("$.data.title").value("确认主桌名单和座位"));
    }

    @Test
    void deleteTaskUsesCurrentMemberAndReturnsNoContent() throws Exception {
        Member groom = TestMemberFactory.member(1L, "groom", "GROOM", "新郎");
        when(memberRepository.findById(1L)).thenReturn(java.util.Optional.of(groom));
        String token = jwtService.generateAccessToken(groom);

        mockMvc.perform(delete("/api/tasks/8")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        verify(taskService).deleteTask(8L, 1L);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class JwtTestConfiguration {
        @Bean
        JwtService jwtService() {
            return new JwtService(
                    "controller-test-secret-with-at-least-thirty-two-bytes-2026",
                    60_000,
                    120_000);
        }
    }
}
