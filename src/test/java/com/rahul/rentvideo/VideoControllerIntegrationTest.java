package com.rahul.rentvideo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rahul.rentvideo.dto.LoginRequest;
import com.rahul.rentvideo.dto.RegisterRequest;
import com.rahul.rentvideo.dto.VideoRequest;
import com.rahul.rentvideo.entity.Role;
import com.rahul.rentvideo.entity.Video;
import com.rahul.rentvideo.repository.RentalRepository;
import com.rahul.rentvideo.repository.UserRepository;
import com.rahul.rentvideo.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VideoControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RentalRepository rentalRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private UserRepository userRepository;

    private String adminToken;
    private String customerToken;
    private Video availableVideo;
    private Video unavailableVideo;

    @BeforeEach
    void setUp() throws Exception {
        rentalRepository.deleteAll();
        videoRepository.deleteAll();
        userRepository.deleteAll();

        registerUser("admin@example.com", "admin123", Role.ADMIN);
        registerUser("customer@example.com", "cust123", Role.CUSTOMER);
        adminToken = loginAndGetToken("admin@example.com", "admin123");
        customerToken = loginAndGetToken("customer@example.com", "cust123");

        availableVideo = videoRepository.save(new Video("3 Idiots", "Rajkumar Hirani", "Comedy-Drama", true));
        unavailableVideo = videoRepository.save(new Video("Andhadhun", "Sriram Raghavan", "Thriller", false));
    }

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/api/videos"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCanReadAvailableVideosAndByIdButCannotMutateOrListAll() throws Exception {
        mockMvc.perform(get("/api/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("3 Idiots"));

        mockMvc.perform(get("/api/videos/{id}", unavailableVideo.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Andhadhun"))
                .andExpect(jsonPath("$.availabilityStatus").value(false));

        mockMvc.perform(get("/api/videos/all")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isForbidden());

        VideoRequest newVideo = new VideoRequest("Lagaan", "Ashutosh Gowariker", "Sports Drama", true);

        mockMvc.perform(post("/api/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newVideo)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/videos/{id}", availableVideo.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newVideo)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/videos/{id}", availableVideo.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanPerformFullCrudOnVideos() throws Exception {
        mockMvc.perform(get("/api/videos/all")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        VideoRequest createRequest = new VideoRequest("Drishyam", "Nishikant Kamat", "Suspense", null);
        String responseJson = mockMvc.perform(post("/api/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Drishyam"))
                .andExpect(jsonPath("$.availabilityStatus").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long createdId = objectMapper.readTree(responseJson).get("id").asLong();

        VideoRequest updateRequest = new VideoRequest("Drishyam 2", "Abhishek Pathak", "Suspense", false);
        mockMvc.perform(put("/api/videos/{id}", createdId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Drishyam 2"))
                .andExpect(jsonPath("$.availabilityStatus").value(false));

        mockMvc.perform(delete("/api/videos/{id}", createdId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/videos/{id}", createdId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminValidationAndNotFoundErrors() throws Exception {
        VideoRequest invalid = new VideoRequest("", "", "", true);
        mockMvc.perform(post("/api/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.director").exists())
                .andExpect(jsonPath("$.fieldErrors.genre").exists());

        mockMvc.perform(delete("/api/videos/99999")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isNotFound());
    }

    private void registerUser(String email, String password, Role role) throws Exception {
        RegisterRequest request = new RegisterRequest(email, password, "Test", "User", role);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(body).get("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
