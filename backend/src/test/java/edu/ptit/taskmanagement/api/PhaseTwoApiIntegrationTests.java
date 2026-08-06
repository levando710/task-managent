package edu.ptit.taskmanagement.api;

import edu.ptit.taskmanagement.attachment.application.storage.ObjectStorage;
import edu.ptit.taskmanagement.attachment.application.storage.StoredObject;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PhaseTwoApiIntegrationTests {
    private static final Pattern NUMBER_FIELD = Pattern.compile("\"%s\":(\\d+)");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private ObjectStorage objectStorage;

    @Test
    void memberAssignmentWatcherAndAttachmentFlowWorksAcrossHttpBoundary() throws Exception {
        User owner = createUser("phase2-http-owner@example.com");
        User editor = createUser("phase2-http-editor@example.com");
        User outsider = createUser("phase2-http-outsider@example.com");
        String ownerAuthorization = authorization(owner);
        String editorAuthorization = authorization(editor);

        MvcResult projectResult = mockMvc.perform(post("/api/v1/projects")
                        .header(HttpHeaders.AUTHORIZATION, ownerAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Phase 2 HTTP\",\"description\":\"Collaboration boundary\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long projectId = numberField(projectResult, "id");

        mockMvc.perform(post("/api/v1/projects/{projectId}/members", projectId)
                        .header(HttpHeaders.AUTHORIZATION, ownerAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"phase2-http-editor@example.com","role":"EDITOR"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(editor.getId()))
                .andExpect(jsonPath("$.role").value("EDITOR"));

        MvcResult taskResult = mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .header(HttpHeaders.AUTHORIZATION, ownerAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Collaborative task","description":"Attach the brief","priority":"HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long taskId = numberField(taskResult, "id");
        long version = numberField(taskResult, "version");

        mockMvc.perform(patch("/api/v1/tasks/{taskId}/assignee", taskId)
                        .header(HttpHeaders.AUTHORIZATION, ownerAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assigneeId\":%d,\"version\":%d}".formatted(editor.getId(), version)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(editor.getId()))
                .andExpect(jsonPath("$.assigneeEmail").value(editor.getEmail()));

        mockMvc.perform(post("/api/v1/tasks/{taskId}/watch", taskId)
                        .header(HttpHeaders.AUTHORIZATION, editorAuthorization))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/tasks/{taskId}", taskId)
                        .header(HttpHeaders.AUTHORIZATION, editorAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.watchedByCurrentUser").value(true))
                .andExpect(jsonPath("$.watcherCount").value(1));

        byte[] fileContent = "%PDF-1.7 phase 2".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file", "brief.pdf", "application/pdf", fileContent
        );
        MvcResult attachmentResult = mockMvc.perform(multipart("/api/v1/tasks/{taskId}/attachments", taskId)
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, editorAuthorization))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalFilename").value("brief.pdf"))
                .andReturn();
        long attachmentId = numberField(attachmentResult, "id");

        mockMvc.perform(get("/api/v1/tasks/{taskId}/attachments", taskId)
                        .header(HttpHeaders.AUTHORIZATION, authorization(outsider)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROJECT_NOT_FOUND"));

        when(objectStorage.load(anyString())).thenReturn(new StoredObject(fileContent));
        mockMvc.perform(get("/api/v1/attachments/{attachmentId}/download", attachmentId)
                        .header(HttpHeaders.AUTHORIZATION, editorAuthorization))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("brief.pdf")))
                .andExpect(content().bytes(fileContent));

        mockMvc.perform(delete("/api/v1/attachments/{attachmentId}", attachmentId)
                        .header(HttpHeaders.AUTHORIZATION, editorAuthorization))
                .andExpect(status().isNoContent());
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
