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

import static org.assertj.core.api.Assertions.assertThat;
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
class DefaultAdminIntegrationTests {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private DefaultAdminInitializer initializer;

    @BeforeEach
    void startWithoutUsers() {
        userRepository.deleteAll();
    }

    @Test
    void createsAdminThatCanLogIn() throws Exception {
        initializer.run(null);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "boss@example.com", "password": "Test*Admin*1"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"));
    }

    @Test
    void restartKeepsTheExistingAccountUnchanged() {
        initializer.run(null);
        User admin = userRepository.findByEmail("boss@example.com").orElseThrow();
        admin.setPasswordHash("changed");
        userRepository.save(admin);

        initializer.run(null);

        assertThat(userRepository.findAll()).singleElement().satisfies(user -> {
            assertThat(user.getPasswordHash()).isEqualTo("changed");
            assertThat(user.getRole()).isEqualTo(Role.ADMIN);
        });
    }
}
