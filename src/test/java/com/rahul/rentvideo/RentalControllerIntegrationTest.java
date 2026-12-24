package com.rahul.rentvideo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rahul.rentvideo.dto.LoginRequest;
import com.rahul.rentvideo.dto.RegisterRequest;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RentalControllerIntegrationTest {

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
    private String cust1Token;
    private String cust2Token;
    private Video video1;
    private Video video2;
    private Video video3;

    @BeforeEach
    void setUp() throws Exception {
        rentalRepository.deleteAll();
        videoRepository.deleteAll();
        userRepository.deleteAll();

        registerUser("admin@example.com", "admin123", Role.ADMIN);
        registerUser("cust1@example.com", "cust123", Role.CUSTOMER);
        registerUser("cust2@example.com", "cust123", Role.CUSTOMER);
        adminToken = loginAndGetToken("admin@example.com", "admin123");
        cust1Token = loginAndGetToken("cust1@example.com", "cust123");
        cust2Token = loginAndGetToken("cust2@example.com", "cust123");

        video1 = videoRepository.save(new Video("3 Idiots", "Rajkumar Hirani", "Comedy-Drama", true));
        video2 = videoRepository.save(new Video("Lagaan", "Ashutosh Gowariker", "Sports Drama", true));
        video3 = videoRepository.save(new Video("Drishyam", "Nishikant Kamat", "Suspense", true));
    }

    @Test
    void fullRentAndReturnLifecycle() throws Exception {
        // Customer 1 rents video 1
        mockMvc.perform(post("/api/videos/{id}/rent", video1.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust1Token)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.videoId").value(video1.getId()))
                .andExpect(jsonPath("$.userEmail").value("cust1@example.com"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.returnedAt").doesNotExist());

        // Video 1 is no longer listed as available
        mockMvc.perform(get("/api/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust2Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Customer 2 cannot rent already rented video 1
        mockMvc.perform(post("/api/videos/{id}/rent", video1.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust2Token)))
                .andExpect(status().isConflict());

        // Customer 2 cannot return Customer 1's rental
        mockMvc.perform(post("/api/videos/{id}/return", video1.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust2Token)))
                .andExpect(status().isForbidden());

        // Admin cannot delete video with rental history
        mockMvc.perform(delete("/api/videos/{id}", video1.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isConflict());

        // Customer 1 returns video 1
        mockMvc.perform(post("/api/videos/{id}/return", video1.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust1Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.returnedAt").exists());

        // Returning again fails with conflict
        mockMvc.perform(post("/api/videos/{id}/return", video1.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust1Token)))
                .andExpect(status().isConflict());

        // All 3 videos are available again
        mockMvc.perform(get("/api/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust2Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void userCannotExceedTwoActiveRentalsUntilReturningOne() throws Exception {
        mockMvc.perform(post("/api/videos/{id}/rent", video1.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust1Token)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/videos/{id}/rent", video2.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust1Token)))
                .andExpect(status().isCreated());

        // 3rd active rental must be rejected
        mockMvc.perform(post("/api/videos/{id}/rent", video3.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust1Token)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("at most 2 active rentals")));

        // After returning video 1, renting video 3 succeeds
        mockMvc.perform(post("/api/videos/{id}/return", video1.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust1Token)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/videos/{id}/rent", video3.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust1Token)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.videoId").value(video3.getId()))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void adminCanReturnCustomerRentalAndViewAllRentals() throws Exception {
        mockMvc.perform(post("/api/videos/{id}/rent", video1.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust1Token)))
                .andExpect(status().isCreated());

        // Customer 1 sees own rental; Customer 2 sees none
        mockMvc.perform(get("/api/rentals/my")
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust1Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/rentals/my")
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust2Token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Customer cannot list all rentals
        mockMvc.perform(get("/api/rentals")
                        .header(HttpHeaders.AUTHORIZATION, bearer(cust1Token)))
                .andExpect(status().isForbidden());

        // Admin sees all rentals and can return on behalf of customer
        mockMvc.perform(get("/api/rentals")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(post("/api/videos/{id}/return", video1.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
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
