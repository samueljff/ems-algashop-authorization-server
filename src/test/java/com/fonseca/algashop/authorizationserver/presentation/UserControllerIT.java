package com.fonseca.algashop.authorizationserver.presentation;

import com.fonseca.algashop.authorizationserver.domain.model.user.AuthUser;
import com.fonseca.algashop.authorizationserver.domain.model.user.AuthUserRepository;
import com.fonseca.algashop.authorizationserver.domain.model.user.AuthUserTestDataBuilder;
import com.fonseca.algashop.authorizationserver.domain.model.user.AuthUserType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserControllerIT extends AbstractPresentationIT {

    private static final UUID validUserId = UUID.fromString("f6a7b8c9-d0e1-f2a3-b4c5-d6e7f8a9b0c1");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthUserRepository authUserRepository;

    @Test
    void shouldCreateUserOnAdminRoute() throws Exception {
        String json = """
        {
          "name": "New Customer",
          "email": "new.customer@email.com",
          "type": "CUSTOMER"
        }
    """;

        mockMvc.perform(post("/api/v1/users")
                .with(authenticatedAsMachine(
                    "algashop-web-app",
                    SCOPE_USERS_WRITE
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isCreated())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.name").value("New Customer"))
            .andExpect(jsonPath("$.email").value("new.customer@email.com"));
    }

    @Test
    void shouldUpdateUserWhenManagerOnAdminRoute() throws Exception {
        AuthUser manager = createUser(AuthUserType.MANAGER);
        AuthUser targetUser = createUser(AuthUserType.OPERATOR);

        String json = """
        {
          "name": "John Updated",
          "type": "OPERATOR",
          "enabled": true
        }
    """;

        mockMvc.perform(put("/api/v1/users/{userId}", targetUser.getId())
                .with(authenticatedAs(
                    manager.getId(),
                    ROLE_MANAGER,
                    SCOPE_USERS_WRITE
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(targetUser.getId().toString()))
            .andExpect(jsonPath("$.name").value("John Updated"))
            .andExpect(jsonPath("$.type").value("OPERATOR"))
            .andExpect(jsonPath("$.enabled").value(true));
    }

    @Test
    void shouldDeleteUserOnAdminRoute() throws Exception {
        AuthUser manager = createUser(AuthUserType.MANAGER);
        AuthUser targetUser = createUser(AuthUserType.CUSTOMER);

        mockMvc.perform(delete("/api/v1/users/{userId}", targetUser.getId())
                .with(authenticatedAs(
                    manager.getId(),
                    ROLE_MANAGER,
                    SCOPE_USERS_WRITE
                )))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldFindAllUsersOnAdminRoute() throws Exception {
        AuthUser operator = createUser(AuthUserType.OPERATOR);
        createUser(AuthUserType.CUSTOMER);

        mockMvc.perform(get("/api/v1/users")
                .with(authenticatedAs(
                    operator.getId(),
                    ROLE_OPERATOR,
                    SCOPE_USERS_READ
                )))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void shouldFindUserByIdOnAdminRoute() throws Exception {
        AuthUser operator = createUser(AuthUserType.OPERATOR);
        AuthUser targetUser = createUser(AuthUserType.CUSTOMER);

        mockMvc.perform(get("/api/v1/users/{userId}", targetUser.getId())
                .with(authenticatedAs(
                    operator.getId(),
                    ROLE_OPERATOR,
                    SCOPE_USERS_READ
                )))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(targetUser.getId().toString()))
            .andExpect(jsonPath("$.name").value(targetUser.getName()))
            .andExpect(jsonPath("$.email").value(targetUser.getEmail()));
    }

    @Test
    void shouldReturnForbiddenWhenCustomerTriesToCreateUserOnAdminRoute() throws Exception {
        AuthUser user = createUser(AuthUserType.CUSTOMER);

        String json = """
        {
          "name": "New Customer",
          "email": "new.customer@email.com",
          "type": "CUSTOMER"
        }
    """;

        mockMvc.perform(post("/api/v1/users")
                .with(authenticatedAs(
                    user.getId(),
                    ROLE_CUSTOMER
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerTriesToUpdateUserOnAdminRoute() throws Exception {

        AuthUser user = createUser(AuthUserType.CUSTOMER);

        String json = """
            {
               "name": "John Updated",
              "type": "CUSTOMER",
              "enabled": true
            }
        """;

        mockMvc.perform(put("/api/v1/users/f6a7b8c9-d0e1-f2a3-b4c5-d6e7f8a9b0c1")
                .with(authenticatedAs(
                    user.getId(),
                    ROLE_CUSTOMER
                ))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerTriesToDeleteUserOnAdminRoute() throws Exception {
        AuthUser user = createUser(AuthUserType.CUSTOMER);
        mockMvc.perform(delete("/api/v1/users/{userId}", validUserId)
                .with(authenticatedAs(
                    user.getId(),
                    ROLE_CUSTOMER
                )))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerTriesToFindAllUsersOnAdminRoute() throws Exception {
        AuthUser user = createUser(AuthUserType.CUSTOMER);
        mockMvc.perform(get("/api/v1/users")
                .with(authenticatedAs(
                    user.getId(),
                    ROLE_CUSTOMER
                )))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerTriesToFindUserByIdOnAdminRoute() throws Exception {
        AuthUser user = createUser(AuthUserType.CUSTOMER);
        mockMvc.perform(get("/api/v1/users/{userId}", validUserId)
                .with(authenticatedAs(
                    user.getId(),
                    ROLE_CUSTOMER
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