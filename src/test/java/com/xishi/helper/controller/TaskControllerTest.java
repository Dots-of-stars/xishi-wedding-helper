package com.xishi.helper.controller;

import com.xishi.helper.TestMemberFactory;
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
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        TaskControllerTest.JwtTestConfiguration.class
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
