package com.trustage.auth;

import com.trustage.auth.config.DefaultAdminInitializer;
import com.trustage.auth.entity.User;
import com.trustage.auth.entity.enums.Role;
import com.trustage.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
        "app.admin.email=Boss@Example.com",
        "app.admin.password=Test*Admin*1",
        "app.admin.phone-number=0000000000"
})
@AutoConfigureMockMvc
class AdminIntegrationTests {
    private static final String URL = "/api/v1/auth/admins";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private DefaultAdminInitializer initializer;

    private long systemAdmin;
    private long user;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        initializer.run(null);
        systemAdmin = userRepository.findByEmail("boss@example.com").orElseThrow().getId();
        user = save("ivan@example.com", "+359888000001", true);
    }

    @Test
    void systemAdminAddsAndRemovesAdmins() throws Exception {
        add(systemAdmin, "Ivan@Example.com").andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ivan@example.com"))
                .andExpect(jsonPath("$.systemAdmin").value(false));
        assertThat(roleOf(user)).isEqualTo(Role.ADMIN);
        add(systemAdmin, "ivan@example.com").andExpect(status().isConflict());

        as(systemAdmin, get(URL))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].systemAdmin").value(true));

        as(systemAdmin, delete(URL + "/" + user)).andExpect(status().isNoContent());
        assertThat(roleOf(user)).isEqualTo(Role.USER);
        as(systemAdmin, delete(URL + "/" + user)).andExpect(status().isNotFound());
    }

    @Test
    void otherAdminsAndUsersCannotManageAdmins() throws Exception {
        long other = save("maria@example.com", "+359888000002", true);
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        add(user, "maria@example.com").andExpect(status().isForbidden());

        add(systemAdmin, "ivan@example.com").andExpect(status().isCreated());

        as(user, get(URL)).andExpect(status().isForbidden());
        add(user, "maria@example.com").andExpect(status().isForbidden());
        as(user, delete(URL + "/" + systemAdmin)).andExpect(status().isForbidden());
        assertThat(roleOf(other)).isEqualTo(Role.USER);
    }

    @Test
    void onlyVerifiedAccountsBecomeAdmins() throws Exception {
        long unverified = save("new@example.com", "+359888000003", false);

        add(systemAdmin, "new@example.com").andExpect(status().isNotFound());
        add(systemAdmin, "nobody@example.com").andExpect(status().isNotFound());
        add(systemAdmin, "wrong").andExpect(status().isBadRequest());
        assertThat(roleOf(unverified)).isEqualTo(Role.USER);
    }

    @Test
    void systemAdminCannotBeRemoved() throws Exception {
        as(systemAdmin, delete(URL + "/" + systemAdmin)).andExpect(status().isForbidden());
        assertThat(roleOf(systemAdmin)).isEqualTo(Role.ADMIN);
    }

    @Test
    void profileShowsWhoIsSystemAdmin() throws Exception {
        add(systemAdmin, "ivan@example.com").andExpect(status().isCreated());

        as(systemAdmin, get("/api/v1/auth/me")).andExpect(jsonPath("$.systemAdmin").value(true));
        as(user, get("/api/v1/auth/me"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.systemAdmin").value(false));
    }

    private long save(String email, String phoneNumber, boolean verified) {
        User account = new User();
        account.setFirstName("Иван");
        account.setLastName("Петров");
        account.setEmail(email);
        account.setPhoneNumber(phoneNumber);
        account.setPasswordHash("hash");
        account.setEmailVerified(verified);
        return userRepository.save(account).getId();
    }

    private Role roleOf(long userId) {
        return userRepository.findById(userId).orElseThrow().getRole();
    }

    private ResultActions add(long actor, String email) throws Exception {
        return as(actor, post(URL).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\"}".formatted(email)));
    }

    private ResultActions as(long userId, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(jwt().jwt(token -> token.subject(String.valueOf(userId)))));
    }
}
