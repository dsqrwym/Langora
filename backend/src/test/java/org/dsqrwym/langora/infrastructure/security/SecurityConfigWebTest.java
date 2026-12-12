package org.dsqrwym.langora.infrastructure.security;

import org.dsqrwym.langora.auth.UserTypes;
import org.dsqrwym.langora.auth.admin.service.AuthAdminService;
import org.dsqrwym.langora.auth.jwt.JwtTokenService;
import org.dsqrwym.langora.auth.jwt.UserJwtPayload;
import org.dsqrwym.langora.infrastructure.bootstrap.SuperAdminBootstrapRunner;
import org.dsqrwym.langora.site.dto.SiteContactDto;
import org.dsqrwym.langora.site.dto.SiteDto;
import org.dsqrwym.langora.site.dto.SiteLocation;
import org.dsqrwym.langora.site.service.SiteService;
import org.junit.jupiter.api.Test;
import org.jooq.DSLContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.jooq.autoconfigure.JooqAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Exercises the real SecurityFilterChain and JWT decoder without a database. */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@EnableAutoConfiguration(exclude = {
        DataSourceAutoConfiguration.class,
        DataSourceTransactionManagerAutoConfiguration.class,
        FlywayAutoConfiguration.class,
        JooqAutoConfiguration.class
})
class SecurityConfigWebTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private DSLContext dslContext;
    @MockitoBean
    private PlatformTransactionManager transactionManager;
    @MockitoBean
    private SuperAdminBootstrapRunner superAdminBootstrapRunner;
    @MockitoBean
    private AuthAdminService authAdminService;
    @MockitoBean
    private SiteService siteService;

    @Test
    void anonymousProtectedEndpointReturnsUnifiedAccessTokenError() throws Exception {
        mockMvc.perform(post("/auth/admin/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("AUTH_ACCESS_TOKEN_INVALID"));
    }

    @Test
    void captchaConfigEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/auth/captcha/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.enabled").isBoolean());
    }

    @Test
    void publicSiteEndpointIsAccessibleWithoutToken() throws Exception {
        final SiteDto dto = new SiteDto(
                "朗语社周末中文学校",
                true,
                null,
                null,
                null,
                null,
                new SiteContactDto(
                        "hello@demo-school.example.org",
                        "+34 000 000 000",
                        "Calle de la Brisa 18",
                        null,
                        "Madrid",
                        null,
                        "28000",
                        "ES",
                        "Europe/Madrid"
                ),
                new SiteLocation(null, null, null),
                List.of()
        );
        given(siteService.getSiteData("zh")).willReturn(dto);

        mockMvc.perform(get("/public/site").param("lang", "zh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.schoolName").value("朗语社周末中文学校"));
    }

    @Test
    void postPublicSiteRemainsProtected() throws Exception {
        mockMvc.perform(post("/public/site"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_ACCESS_TOKEN_INVALID"));
    }

    @Test
    void unknownPublicEndpointRemainsProtected() throws Exception {
        mockMvc.perform(get("/public/unknown"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_ACCESS_TOKEN_INVALID"));
    }

    @Test
    void validAccessTokenAuthenticatesLogoutRequest() throws Exception {
        UUID sessionId = UUID.randomUUID();
        String accessToken = jwtTokenService.generateAccessToken(
                new UserJwtPayload(7L, "Admin", "admin@langora.com", UserTypes.ADMIN,
                        List.of("ADMIN"), sessionId),
                Instant.now()
        );

        mockMvc.perform(post("/auth/admin/logout")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"));

        then(authAdminService).should().logout(
                org.mockito.ArgumentMatchers.eq(sessionId), org.mockito.ArgumentMatchers.eq(7L),
                org.mockito.ArgumentMatchers.eq("Admin"), any(), any());
    }
}
