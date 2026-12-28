package com.trustage.company;

import com.jayway.jsonpath.JsonPath;
import com.trustage.company.client.UserClient;
import com.trustage.company.client.UserInfo;
import com.trustage.company.repository.CompanyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class CompanyIntegrationTests {
    private static final String URL = "/api/v1/companies";
    private static final String INVITATIONS = URL + "/invitations";
    private static final long ADMIN = 1;
    private static final long OWNER = 5;
    private static final long MANAGER = 6;
    private static final long WORKER = 7;
    private static final long STRANGER = 9;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CompanyRepository companyRepository;
    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;
    @MockitoBean
    private UserClient userClient;

    @BeforeEach
    void cleanDatabase() {
        companyRepository.deleteAll();
        for (long userId : List.of(OWNER, MANAGER, WORKER, 20L, 21L)) {
            when(userClient.findByEmail(email(userId)))
                    .thenReturn(Optional.of(new UserInfo(userId, "Иван", "Петров")));
        }
    }

    @Test
    void onlyHealthIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    void roleFromTokenBecomesAuthority() {
        Jwt token = Jwt.withTokenValue("token").header("alg", "none").subject("1").claim("role", "ADMIN").build();

        assertThat(jwtAuthenticationConverter.convert(token).getAuthorities())
                .extracting(GrantedAuthority::getAuthority).contains("ROLE_ADMIN");
    }

    @Test
    void adminCannotCreateCompany() throws Exception {
        asAdmin(body(post(URL), """
                {"companyName":"Ремонти","EIK":"123456789","serviceType":"PLUMBING","phoneNumber":"0888123456","city":"София"}
                """)).andExpect(status().isForbidden());

        assertThat(companyRepository.count()).isZero();
    }

    @Test
    void creatorBecomesOwnerOfPendingCompany() throws Exception {
        create(OWNER, "Ремонти ЕООД", "123456789", "PLUMBING")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.EIK").value("123456789"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        long id = companyRepository.findAll().getFirst().getId();
        asUser(OWNER, get(URL + "/" + id + "/members"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].userId").value(OWNER))
                .andExpect(jsonPath("$[0].role").value("OWNER"));
    }

    @Test
    void rejectsDuplicateEikAndInvalidData() throws Exception {
        create(OWNER, "Първа", "123456789", "PLUMBING").andExpect(status().isCreated());

        create(STRANGER, "Втора", "123456789", "PLUMBING").andExpect(status().isConflict());
        create(OWNER, "Трета", "123", "PLUMBING").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.EIK").exists());
        create(OWNER, "Четвърта", "987654321", "UNKNOWN").andExpect(status().isBadRequest());
    }

    @Test
    void pendingCompanyIsVisibleOnlyToItsMembers() throws Exception {
        long id = createCompany("Ремонти", "123456789", "PLUMBING");

        asUser(OWNER, get(URL + "/" + id)).andExpect(status().isOk());
        asUser(OWNER, get(URL + "/my")).andExpect(jsonPath("$.length()").value(1));
        asUser(STRANGER, get(URL + "/" + id)).andExpect(status().isNotFound());
        asUser(STRANGER, get(URL + "/my")).andExpect(jsonPath("$.length()").value(0));

        approve(id);
        asUser(STRANGER, get(URL + "/" + id)).andExpect(status().isOk());
    }

    @Test
    void searchFiltersApprovedCompanies() throws Exception {
        approve(createCompany("Ремонти Иванов", "111111111", "PLUMBING"));
        approve(createCompany("Авторемонт Петров", "222222222", "CAR_SERVICE"));
        createCompany("Ремонти чакаща", "333333333", "PLUMBING");

        search(null, null).andExpect(jsonPath("$.length()").value(2));
        search("РЕМОНТ", null).andExpect(jsonPath("$.length()").value(2));
        search("иванов", null).andExpect(jsonPath("$.length()").value(1));
        search(null, "CAR_SERVICE").andExpect(jsonPath("$[0].companyName").value("Авторемонт Петров"));
        search("иванов", "CAR_SERVICE").andExpect(jsonPath("$.length()").value(0));
        search(null, "UNKNOWN").andExpect(status().isBadRequest());
    }

    @Test
    void onlyOwnerUpdatesCompany() throws Exception {
        long id = approvedCompanyWithTeam();
        String json = """
                {"serviceType":"PAINTING","description":"Ново","phoneNumber":"0899123456","city":"Варна"}
                """;

        asUser(MANAGER, body(put(URL + "/" + id), json)).andExpect(status().isForbidden());
        asUser(OWNER, body(put(URL + "/" + id), json)).andExpect(status().isOk());

        asUser(STRANGER, get(URL + "/" + id))
                .andExpect(jsonPath("$.city").value("Варна"))
                .andExpect(jsonPath("$.serviceType").value("PAINTING"));
    }

    @Test
    void onlyAdminReviewsCompanies() throws Exception {
        long id = createCompany("Ремонти", "123456789", "PLUMBING");

        asUser(OWNER, get(URL + "/pending")).andExpect(status().isForbidden());
        asUser(OWNER, post(URL + "/" + id + "/approve")).andExpect(status().isForbidden());

        asAdmin(get(URL + "/pending")).andExpect(jsonPath("$.length()").value(1));
        asAdmin(post(URL + "/" + id + "/approve")).andExpect(jsonPath("$.status").value("APPROVED"));
        asAdmin(post(URL + "/" + id + "/approve")).andExpect(status().isConflict());
        asAdmin(post(URL + "/999999/approve")).andExpect(status().isNotFound());
        assertThat(companyRepository.findById(id).orElseThrow().getReviewedBy()).isEqualTo(ADMIN);
    }

    @Test
    void rejectionNeedsReasonThatOwnerCanSee() throws Exception {
        long id = createCompany("Ремонти", "123456789", "PLUMBING");

        asAdmin(body(post(URL + "/" + id + "/reject"), "{\"reason\":\"\"}")).andExpect(status().isBadRequest());
        asAdmin(body(post(URL + "/" + id + "/reject"), "{\"reason\":\"Грешен ЕИК\"}")).andExpect(status().isOk());

        asUser(OWNER, get(URL + "/" + id))
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Грешен ЕИК"));
    }

    @Test
    void rolesDecideWhoCanInvite() throws Exception {
        long id = approvedCompanyWithTeam();

        invite(MANAGER, id, 20, "WORKER").andExpect(status().isCreated());
        invite(MANAGER, id, 21, "MANAGER").andExpect(status().isForbidden());
        invite(WORKER, id, 21, "WORKER").andExpect(status().isForbidden());
        invite(STRANGER, id, 21, "WORKER").andExpect(status().isForbidden());
        invite(OWNER, id, 21, "OWNER").andExpect(status().isForbidden());
        invite(OWNER, id, WORKER, "MANAGER").andExpect(status().isConflict());
    }

    @Test
    void unknownEmailCannotBeInvited() throws Exception {
        long id = approvedCompanyWithTeam();

        invite(OWNER, id, 404, "WORKER").andExpect(status().isNotFound());
        asUser(OWNER, body(post(URL + "/" + id + "/invitations"), "{\"email\":\"wrong\",\"role\":\"WORKER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void pendingCompanyCannotInvite() throws Exception {
        long id = createCompany("Ремонти", "123456789", "PLUMBING");

        invite(OWNER, id, WORKER, "WORKER").andExpect(status().isConflict());
    }

    @Test
    void membersAreVisibleOnlyInsideCompany() throws Exception {
        long id = approvedCompanyWithTeam();

        asUser(MANAGER, get(URL + "/" + id + "/members/" + WORKER))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("WORKER"));
        asUser(MANAGER, get(URL + "/" + id + "/members/" + STRANGER)).andExpect(status().isNotFound());
        asUser(STRANGER, get(URL + "/" + id + "/members")).andExpect(status().isForbidden());
        asUser(STRANGER, get(URL + "/" + id + "/members/" + WORKER)).andExpect(status().isForbidden());
    }

    @Test
    void rolesDecideWhoCanRemoveMembers() throws Exception {
        long id = approvedCompanyWithTeam();
        String members = URL + "/" + id + "/members/";

        asUser(WORKER, delete(members + MANAGER)).andExpect(status().isForbidden());
        asUser(MANAGER, delete(members + OWNER)).andExpect(status().isForbidden());
        asUser(OWNER, delete(members + OWNER)).andExpect(status().isForbidden());
        asUser(MANAGER, delete(members + WORKER)).andExpect(status().isNoContent());
        asUser(OWNER, delete(members + WORKER)).andExpect(status().isNotFound());
        asUser(OWNER, delete(members + MANAGER)).andExpect(status().isNoContent());
    }

    @Test
    void clientsSeeWorkersOfApprovedCompanies() throws Exception {
        long id = approvedCompanyWithTeam();
        long pending = createCompany("Чакаща", "987654321", "PLUMBING");
        approve(createCompany("Без майстори", "111111111", "PLUMBING"));

        asUser(STRANGER, get(URL + "/" + id + "/workers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workers.length()").value(1))
                .andExpect(jsonPath("$.workers[0].userId").value(WORKER))
                .andExpect(jsonPath("$.workers[0].displayName").value("Иван Петров"));
        asUser(STRANGER, get(URL + "/" + pending + "/workers")).andExpect(status().isNotFound());

        asUser(STRANGER, get(URL + "/workers").param("serviceType", "PLUMBING").param("city", "софия"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].companyId").value(id));
        asUser(STRANGER, get(URL + "/workers").param("serviceType", "PLUMBING").param("city", "Варна"))
                .andExpect(jsonPath("$.length()").value(0));
        asUser(STRANGER, get(URL + "/workers").param("serviceType", "PAINTING"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void invitedPersonJoinsOnlyAfterAccepting() throws Exception {
        long companyId = approvedCompanyWithTeam();
        long invitationId = id(invite(OWNER, companyId, 20, "WORKER").andExpect(status().isCreated())
                .andExpect(jsonPath("$.displayName").value("Иван Петров")));
        String invitation = INVITATIONS + "/" + invitationId;

        invite(OWNER, companyId, 20, "WORKER").andExpect(status().isConflict());
        asUser(20, get(URL + "/my")).andExpect(jsonPath("$.length()").value(0));
        asUser(20, get(URL + "/" + companyId + "/members")).andExpect(status().isForbidden());
        asUser(STRANGER, get(URL + "/" + companyId + "/workers")).andExpect(jsonPath("$.workers.length()").value(1));
        asUser(20, get(INVITATIONS + "/my"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].companyName").value("Ремонти"))
                .andExpect(jsonPath("$[0].role").value("WORKER"));

        asUser(STRANGER, post(invitation + "/accept")).andExpect(status().isNotFound());
        asUser(OWNER, post(invitation + "/accept")).andExpect(status().isNotFound());
        asUser(20, post(invitation + "/accept")).andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(20))
                .andExpect(jsonPath("$.role").value("WORKER"));
        asUser(20, post(invitation + "/accept")).andExpect(status().isNotFound());

        asUser(20, get(INVITATIONS + "/my")).andExpect(jsonPath("$.length()").value(0));
        asUser(20, get(URL + "/my")).andExpect(jsonPath("$.length()").value(1));
        asUser(STRANGER, get(URL + "/" + companyId + "/workers")).andExpect(jsonPath("$.workers.length()").value(2));
    }

    @Test
    void declinedInvitationAddsNobodyAndCanBeSentAgain() throws Exception {
        long companyId = approvedCompanyWithTeam();
        String invitation = INVITATIONS + "/" + id(invite(OWNER, companyId, 20, "WORKER"));

        asUser(STRANGER, post(invitation + "/decline")).andExpect(status().isNotFound());
        asUser(20, post(invitation + "/decline")).andExpect(status().isNoContent());

        asUser(20, post(invitation + "/accept")).andExpect(status().isNotFound());
        asUser(20, get(URL + "/my")).andExpect(jsonPath("$.length()").value(0));
        invite(OWNER, companyId, 20, "WORKER").andExpect(status().isCreated());
    }

    @Test
    void invitationsAreManagedByRole() throws Exception {
        long companyId = approvedCompanyWithTeam();
        String invitations = URL + "/" + companyId + "/invitations";
        long manager = id(invite(OWNER, companyId, 20, "MANAGER"));
        long worker = id(invite(OWNER, companyId, 21, "WORKER"));

        asUser(WORKER, get(invitations)).andExpect(status().isForbidden());
        asUser(STRANGER, get(invitations)).andExpect(status().isForbidden());
        asUser(MANAGER, get(invitations)).andExpect(jsonPath("$.length()").value(2));

        asUser(WORKER, delete(invitations + "/" + worker)).andExpect(status().isForbidden());
        asUser(MANAGER, delete(invitations + "/" + manager)).andExpect(status().isForbidden());
        asUser(MANAGER, delete(invitations + "/" + worker)).andExpect(status().isNoContent());
        asUser(OWNER, delete(invitations + "/" + manager)).andExpect(status().isNoContent());
        asUser(21, post(INVITATIONS + "/" + worker + "/accept")).andExpect(status().isNotFound());
    }

    private long approvedCompanyWithTeam() throws Exception {
        long id = createCompany("Ремонти", "123456789", "PLUMBING");
        approve(id);
        addMember(OWNER, id, MANAGER, "MANAGER");
        addMember(OWNER, id, WORKER, "WORKER");
        return id;
    }

    private long createCompany(String name, String EIK, String serviceType) throws Exception {
        String response = create(OWNER, name, EIK, serviceType).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private ResultActions create(long userId, String name, String EIK, String serviceType) throws Exception {
        return asUser(userId, body(post(URL), """
                {"companyName":"%s","EIK":"%s","serviceType":"%s","phoneNumber":"0888123456","city":"София"}
                """.formatted(name, EIK, serviceType)));
    }

    private void approve(long id) throws Exception {
        asAdmin(post(URL + "/" + id + "/approve")).andExpect(status().isOk());
    }

    private void addMember(long actor, long companyId, long userId, String role) throws Exception {
        long invitationId = id(invite(actor, companyId, userId, role).andExpect(status().isCreated()));
        asUser(userId, post(INVITATIONS + "/" + invitationId + "/accept")).andExpect(status().isOk());
    }

    private long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private ResultActions invite(long actor, long companyId, long userId, String role) throws Exception {
        return asUser(actor, body(post(URL + "/" + companyId + "/invitations"),
                "{\"email\":\"%s\",\"role\":\"%s\"}".formatted(email(userId), role)));
    }

    private static String email(long userId) {
        return "user" + userId + "@example.com";
    }

    private ResultActions search(String name, String serviceType) throws Exception {
        MockHttpServletRequestBuilder request = get(URL);
        if (name != null) {
            request.param("name", name);
        }
        if (serviceType != null) {
            request.param("serviceType", serviceType);
        }
        return asUser(STRANGER, request);
    }

    private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, String json) {
        return request.contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private ResultActions asUser(long userId, MockHttpServletRequestBuilder request) throws Exception {
        return as(userId, "ROLE_USER", request);
    }

    private ResultActions asAdmin(MockHttpServletRequestBuilder request) throws Exception {
        return as(ADMIN, "ROLE_ADMIN", request);
    }

    private ResultActions as(long userId, String authority, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(jwt()
                .jwt(token -> token.subject(String.valueOf(userId)))
                .authorities(new SimpleGrantedAuthority(authority))));
    }
}
