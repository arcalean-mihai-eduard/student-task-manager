package com.example.taskmanager.controller;

import com.example.taskmanager.entity.User;
import com.example.taskmanager.repository.UserRepository;
import com.example.taskmanager.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc; // simulates HTTP requests

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
        userRepository.deleteAll();

        userRepository.save(new User("user1", passwordEncoder.encode("pass1"), "ROLE_USER"));

        userRepository.save(new User("admin1", passwordEncoder.encode("adminpass"), "ROLE_ADMIN"));
    }

    @Test
    void accessProtectedEndpoint_withoutAuth_shouldReturn401() throws Exception {
        mockMvc.perform(get("/tasks/my"))
                .andExpect(status().isUnauthorized()); // 401
    }

    @Test
    void userAccessingAdminEndpoint_shouldReturn403() throws Exception {
        mockMvc.perform(get("/tasks")
                        .with(httpBasic("user1", "pass1"))) // log in as regular user
                .andExpect(status().isForbidden()); // 403
    }

    @Test
    void register_withValidData_shouldReturn201() throws Exception {
        String requestBody = """
                {
                    "username": "newuser",
                    "password": "newpass"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated()); // 201
    }

    @Test
    void user_canCreateAndViewOwnTasks() throws Exception {
        String taskJson = """
                {
                    "title": "My Task",
                    "description": "Do the homework"
                }
                """;

        mockMvc.perform(post("/tasks")
                        .with(httpBasic("user1", "pass1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskJson))
                .andExpect(status().isCreated()); // 201

        mockMvc.perform(get("/tasks/my")
                        .with(httpBasic("user1", "pass1")))
                .andExpect(status().isOk()) // 200
                .andExpect(jsonPath("$[0].title").value("My Task"));
    }

    @Test
    void admin_canViewAllTasks() throws Exception {
        mockMvc.perform(get("/tasks")
                        .with(httpBasic("admin1", "adminpass")))
                .andExpect(status().isOk()); // 200
    }

    @Test
    void admin_canCreateNewUser() throws Exception {
        String newUserJson = """
                {
                    "username": "newadmin",
                    "password": "secure123",
                    "role": "ROLE_ADMIN"
                }
                """;

        mockMvc.perform(post("/admin/users")
                        .with(httpBasic("admin1", "adminpass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newUserJson))
                .andExpect(status().isCreated()); // 201
    }

    @Test
    void user_cannotAccessAdminUsersEndpoint_shouldReturn403() throws Exception {
        String newUserJson = """
                {
                    "username": "hacker",
                    "password": "pass",
                    "role": "ROLE_ADMIN"
                }
                """;

        mockMvc.perform(post("/admin/users")
                        .with(httpBasic("user1", "pass1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newUserJson))
                .andExpect(status().isForbidden()); // 403
    }

    @Test
    void admin_canDeleteTask() throws Exception {
        String taskJson = """
                {
                    "title": "Task to delete",
                    "description": "Will be deleted"
                }
                """;

        String response = mockMvc.perform(post("/tasks")
                        .with(httpBasic("user1", "pass1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskJson))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long taskId = taskRepository.findAll().get(0).getId();

        mockMvc.perform(delete("/tasks/" + taskId)
                        .with(httpBasic("admin1", "adminpass")))
                .andExpect(status().isOk());
    }
}
