package com.tempertime.tempertime_api.security.jwt;

import com.tempertime.tempertime_api.common.error.model.ErrorCode;
import com.tempertime.tempertime_api.security.core.CustomUserDetails;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class JwtAuthenticationFilterTest {

    @Mock
    private AccessTokenService accessTokenService;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private static final String ERROR_ATTRIBUTE = SecurityRequestAttributes.SECURITY_ERROR_CODE.name();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private MockHttpServletRequest requestWithBearer(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    @Nested
    class DoFilterTests {

        @Test
        void shouldAuthenticate_whenTokenIsValid() throws Exception {

            Claims claims = Jwts.claims()
                    .subject("john.doe@example.com")
                    .add("id", 1L)
                    .add("role", "USER")
                    .build();

            when(accessTokenService.validateAccessToken("valid")).thenReturn(claims);

            MockHttpServletRequest request = requestWithBearer("valid");
            MockFilterChain filterChain = new MockFilterChain();

            jwtAuthenticationFilter.doFilter(request, new MockHttpServletResponse(), filterChain);

            CustomUserDetails principal = (CustomUserDetails)
                    SecurityContextHolder.getContext().getAuthentication().getPrincipal();

            assertThat(principal.getUsername()).isEqualTo("john.doe@example.com");
            assertThat(request.getAttribute(ERROR_ATTRIBUTE)).isNull();
            assertThat(filterChain.getRequest()).isSameAs(request);
        }

        @Test
        void shouldContinueUnauthenticated_whenAuthorizationHeaderIsMissing() throws Exception {

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockFilterChain filterChain = new MockFilterChain();

            jwtAuthenticationFilter.doFilter(request, new MockHttpServletResponse(), filterChain);

            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
            assertThat(request.getAttribute(ERROR_ATTRIBUTE)).isNull();
            assertThat(filterChain.getRequest()).isSameAs(request);
            verifyNoInteractions(accessTokenService);
        }

        @Test
        void shouldContinueUnauthenticatedAndMarkExpired_whenTokenIsExpired() throws Exception {

            when(accessTokenService.validateAccessToken("expired"))
                    .thenThrow(new ExpiredJwtException(null, null, "expired"));

            MockHttpServletRequest request = requestWithBearer("expired");
            MockFilterChain filterChain = new MockFilterChain();

            jwtAuthenticationFilter.doFilter(request, new MockHttpServletResponse(), filterChain);

            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
            assertThat(request.getAttribute(ERROR_ATTRIBUTE)).isEqualTo(ErrorCode.ACCESS_TOKEN_EXPIRED);
            assertThat(filterChain.getRequest()).isSameAs(request);
        }

        @Test
        void shouldContinueUnauthenticatedAndMarkInvalid_whenTokenIsMalformed() throws Exception {

            when(accessTokenService.validateAccessToken("malformed"))
                    .thenThrow(new MalformedJwtException("malformed"));

            MockHttpServletRequest request = requestWithBearer("malformed");
            MockFilterChain filterChain = new MockFilterChain();

            jwtAuthenticationFilter.doFilter(request, new MockHttpServletResponse(), filterChain);

            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
            assertThat(request.getAttribute(ERROR_ATTRIBUTE)).isEqualTo(ErrorCode.ACCESS_TOKEN_INVALID);
            assertThat(filterChain.getRequest()).isSameAs(request);
        }

        @Test
        void shouldContinueUnauthenticatedAndMarkInvalid_whenRequiredClaimsAreMissing() throws Exception {

            Claims claims = Jwts.claims().subject("john.doe@example.com").build();

            when(accessTokenService.validateAccessToken("no-claims")).thenReturn(claims);

            MockHttpServletRequest request = requestWithBearer("no-claims");
            MockFilterChain filterChain = new MockFilterChain();

            jwtAuthenticationFilter.doFilter(request, new MockHttpServletResponse(), filterChain);

            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
            assertThat(request.getAttribute(ERROR_ATTRIBUTE)).isEqualTo(ErrorCode.ACCESS_TOKEN_INVALID);
            assertThat(filterChain.getRequest()).isSameAs(request);
        }
    }
}
