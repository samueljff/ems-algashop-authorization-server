package com.fonseca.algashop.authorizationserver.presentation;

import com.fonseca.algashop.authorizationserver.application.user.query.AuthUserOutput;
import com.fonseca.algashop.authorizationserver.application.user.query.AuthUserQueryService;
import com.fonseca.algashop.authorizationserver.domain.model.user.AuthUser;
import com.fonseca.algashop.authorizationserver.domain.model.user.AuthUserRepository;
import com.fonseca.algashop.authorizationserver.domain.model.user.AuthUserTestDataBuilder;
import com.fonseca.algashop.authorizationserver.domain.model.user.AuthUserType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MyUserControllerIT extends AbstractPresentationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthUserRepository authUserRepository;

    @Autowired
    private AuthUserQueryService queryService;

    @Test
    void shouldFindAuthenticatedUser() throws Exception {
        AuthUser user = createUser(AuthUserType.CUSTOMER);

        mockMvc.perform(get("/api/v1/users/me")
                .with(authenticatedAs(
                    user.getId(),
                    ROLE_CUSTOMER,
                    SCOPE_USERS_READ
                )))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(user.getId().toString()))
            .andExpect(jsonPath("$.name").value(user.getName()))
            .andExpect(jsonPath("$.email").value(user.getEmail()));
    }

    @Test
    void shouldUpdateAuthenticatedUser() throws Exception {
        AuthUser user = createUser(AuthUserType.CUSTOMER);

        String json = """
            {
                "name": "John Updated"
            }
            """;

        mockMvc.perform(put("/api/v1/users/me")
                .with(authenticatedAs(
                    user.getId(),
                    ROLE_CUSTOMER
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(user.getId().toString()))
            .andExpect(jsonPath("$.name").value("John Updated"));

        AuthUserOutput updatedUser = queryService.findById(user.getId());

        assertThat(updatedUser.getName()).isEqualTo("John Updated");

        assertThat(updatedUser.getType()).isEqualTo(AuthUserType.CUSTOMER);
    }

    @Test
    void shouldReturnUnauthorizedWhenUserIsNotAuthenticated() throws Exception {

        String json = """
        {
            "name": "John Updated"
        }
        """;

        mockMvc.perform(put("/api/v1/users/me")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingAuthenticatedUserWithInvalidData() throws Exception {
        AuthUser user = createUser(AuthUserType.CUSTOMER);

        String json = """
            {
                "name": ""
            }
            """;

        mockMvc.perform(put("/api/v1/users/me")
                .with(authenticatedAs(
                    user.getId(),
                    ROLE_CUSTOMER
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest());

        AuthUserOutput unchangedUser = queryService.findById(user.getId());

        assertThat(unchangedUser.getName()).isEqualTo(user.getName());
    }

    @Test
    void shouldDeleteAuthenticatedCustomerProfile() throws Exception {
        AuthUser user = createUser(AuthUserType.CUSTOMER);

        mockMvc.perform(delete("/api/v1/users/me")
                .with(authenticatedAs(
                    user.getId(),
                    ROLE_CUSTOMER,
                    SCOPE_USERS_WRITE
                )))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        AuthUserOutput deletedUser = queryService.findById(user.getId());

        assertThat(deletedUser.getName()).isEqualTo("Anonymized User");
        assertThat(deletedUser.getEmail())
            .isEqualTo("anonymized-" + user.getId() + "@deleted.local");

        assertThat(deletedUser.isEnabled()).isFalse();

        // Verifica que não houve exclusão física.
        assertThat(authUserRepository.existsById(user.getId())).isTrue();
    }

    @Test
    void shouldReturnForbiddenWhenNonCustomerTriesToDeleteOwnProfile() throws Exception {
        AuthUser user = createUser(AuthUserType.MANAGER);

        mockMvc.perform(delete("/api/v1/users/me")
                .with(authenticatedAs(
                    user.getId(),
                    ROLE_MANAGER
                )))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnForbiddenWhenMachineTriesToAccessOwnProfile() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")
                .with(authenticatedAsMachine(
                    "algashop-web-app",
                    SCOPE_USERS_READ
                )))
            .andExpect(status().isForbidden());
    }

    private AuthUser createUser(AuthUserType type) {
        UUID userId = UUID.randomUUID();
        AuthUser user = AuthUserTestDataBuilder.aUser()
            .email("john-" + userId + "@email.com")
            .type(type)
            .build();

        return authUserRepository.save(user);
    }
}