package com.fonseca.algashop.authorizationserver.presentation;

import com.fonseca.algashop.authorizationserver.config.TestAuthorizationServerConfig;
import com.fonseca.algashop.authorizationserver.config.TestcontainerPostgreSQLConfig;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@Transactional
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@Import({
    TestcontainerPostgreSQLConfig.class,
    TestAuthorizationServerConfig.class
})
public abstract class AbstractPresentationIT {

    protected static final String ROLE_CUSTOMER = "ROLE_CUSTOMER";
    protected static final String ROLE_MANAGER  = "ROLE_MANAGER";
    protected static final String ROLE_OPERATOR = "ROLE_OPERATOR";

    protected static final String SCOPE_USERS_READ = "SCOPE_users:read";
    protected static final String SCOPE_USERS_WRITE = "SCOPE_users:write";

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JavaMailSender javaMailSender;

    protected RequestPostProcessor authenticatedAs(UUID userId, String... authorities) {
        return jwt()
            .jwt(token -> token
                .subject(userId.toString())
                .claim("aud", List.of("algashop-web-app"))
            )
            .authorities(
                Arrays.stream(authorities)
                    .map(SimpleGrantedAuthority::new)
                    .map(authority -> (GrantedAuthority) authority)
                    .toList()
            );
    }

    protected RequestPostProcessor authenticatedAsMachine(String clientId, String... authorities) {
        return jwt()
            .jwt(token -> token
                .subject(clientId)
                .claim("aud", List.of("algashop-web-app"))
            )
            .authorities(
                Arrays.stream(authorities)
                    .map(SimpleGrantedAuthority::new)
                    .map(authority -> (GrantedAuthority) authority)
                    .toList()
            );
    }

}
