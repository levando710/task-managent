package edu.ptit.taskmanagement.api;

import edu.ptit.taskmanagement.common.security.JwtService;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PhaseOneApiIntegrationTests {
    private static final Pattern NUMBER_FIELD = Pattern.compile("\"%s\":(\\d+)");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Test
    void registerNormalizesEmailAndIssuesHttpOnlyRefreshCookie() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"  HTTP.User@Example.COM  ","password":"password123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refreshToken=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/api/v1/auth")))
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"http.user@example.com","password":"password123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void protectedEndpointsReturnConsistentUnauthorizedError() throws Exception {
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/v1/projects"));
    }

    @Test
    void openApiDescribesPhaseOneEndpointsAndBearerAuthentication() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Task Management API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths").isMap())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/projects/{projectId}/tasks']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/tasks/{taskId}/comments']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/projects/{projectId}/members']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/tasks/{taskId}/assignee']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/tasks/{taskId}/watch']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/tasks/{taskId}/attachments']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/attachments/{attachmentId}/download']").exists());
    }

    @Test
    void projectTaskAndTwoLevelCommentFlowWorksAcrossHttpBoundary() throws Exception {
        User owner = createUser("http-owner@example.com");
        User outsider = createUser("http-outsider@example.com");
        String ownerAuthorization = authorization(owner);

        MvcResult projectResult = mockMvc.perform(post("/api/v1/projects")
                        .header(HttpHeaders.AUTHORIZATION, ownerAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"HTTP delivery","description":"Full boundary test"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andReturn();
        long projectId = numberField(projectResult, "id");

        MvcResult taskResult = mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .header(HttpHeaders.AUTHORIZATION, ownerAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Ship HTTP slice","description":"Searchable release notes","priority":"HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("TODO"))
                .andReturn();
        long taskId = numberField(taskResult, "id");

        MvcResult rootResult = mockMvc.perform(post("/api/v1/tasks/{taskId}/comments", taskId)
                        .header(HttpHeaders.AUTHORIZATION, ownerAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Root decision\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long rootCommentId = numberField(rootResult, "id");

        mockMvc.perform(post("/api/v1/comments/{commentId}/replies", rootCommentId)
                        .header(HttpHeaders.AUTHORIZATION, ownerAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"One nested reply\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/tasks/{taskId}/comments", taskId)
                        .header(HttpHeaders.AUTHORIZATION, ownerAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("Root decision"))
                .andExpect(jsonPath("$[0].replies[0].content").value("One nested reply"));

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks", projectId)
                        .header(HttpHeaders.AUTHORIZATION, ownerAuthorization)
                        .param("keyword", "release")
                        .param("status", "TODO")
                        .param("priority", "HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(taskId));

        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId)
                        .header(HttpHeaders.AUTHORIZATION, authorization(outsider)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROJECT_NOT_FOUND"));
    }

    private User createUser(String email) {
        return userRepository.save(new User(email, passwordEncoder.encode("password123")));
    }

    private String authorization(User user) {
        return "Bearer " + jwtService.generateAccessToken(user.getId());
    }

    private long numberField(MvcResult result, String field) throws Exception {
        Matcher matcher = Pattern.compile(NUMBER_FIELD.pattern().formatted(field))
                .matcher(result.getResponse().getContentAsString());
        if (!matcher.find()) {
            throw new AssertionError("Missing numeric field: " + field);
        }
        return Long.parseLong(matcher.group(1));
    }
}
