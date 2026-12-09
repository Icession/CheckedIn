package edu.cit.checkedin.common;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.endpoint.DefaultAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

import edu.cit.checkedin.auth.GitHubLoginHandler;
import edu.cit.checkedin.auth.GitHubUserService;
import edu.cit.checkedin.auth.Role;
import edu.cit.checkedin.auth.RoleService;
import edu.cit.checkedin.integration.ExternalHttpSettings;

/**
 * Who may call which URL, and how signed-in sessions work.
 * Covers FR-008 (professor pages only for professors, student pages only for students, otherwise
 * HTTP 403), NFR-008 (GitHub sign-in on the server), NFR-009 (session cookie) and the base of
 * NFR-010 (every endpoint needs a signed-in user unless it is listed as public below).
 */
@Configuration
@EnableWebSecurity
// The time limits for GitHub's sign-in calls; named here too so web tests that load only this class have them
@EnableConfigurationProperties(ExternalHttpSettings.class)
// These rules are for web requests only. Without this line the test-email command (which starts
// the app without a web server, see README) would fail looking for GitHub's web sign-in setup.
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class SecurityConfig {

    // Endpoints anyone may call without being signed in (signing out twice is harmless)
    private static final String[] PUBLIC_URLS = {
        "/api/health", "/api/auth/code", "/api/auth/code/verify", "/api/auth/sign-out", "/error",
        // Increment 2 / SRS v1.4: password sign-in, and "Forgot password?" (asking for a link, using the link)
        "/api/auth/password/sign-in", "/api/auth/password/forgot", "/api/auth/password/reset"
    };

    private final ObjectMapper objectMapper;

    public SecurityConfig(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, GitHubUserService gitHubUserService,
                                                   GitHubLoginHandler gitHubLoginHandler,
                                                   RoleService roleService,
                                                   ExternalHttpSettings httpSettings) throws Exception {
        http
                // CSRF tokens are turned off on purpose: the session cookie is SameSite=Lax, so other
                // websites cannot send it with a POST, and our API accepts only JSON. If the frontend
                // and backend end up on different sites when deployed (Phase 12), revisit this.
                .csrf(AbstractHttpConfigurer::disable)
                // Browsers may call the API from our own frontend only (corsConfigurationSource below)
                .cors(Customizer.withDefaults())
                // We have our own sign-in, so turn off Spring's built-in login page and pop-up
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                // Spring's own sign-out is off too: we sign out with POST /api/auth/sign-out (AuthController)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(PUBLIC_URLS).permitAll()
                        // FR-008: professor pages only for professors, student pages only for students
                        .requestMatchers("/api/professor/**").access(hasRoleRightNow(roleService, Role.PROFESSOR))
                        .requestMatchers("/api/student/**").access(hasRoleRightNow(roleService, Role.STUDENT))
                        .anyRequest().authenticated())
                // "Sign in with GitHub" (FR-001, NFR-008). Spring Security handles the OAuth steps:
                //   /oauth2/authorization/github  -> sends the browser to GitHub with a random "state"
                //   /login/oauth2/code/github     -> checks the state, then swaps GitHub's one-time code
                //                                    for an access token on the server (secret stays here)
                .oauth2Login(oauth -> oauth
                        // Swapping the code for a token: with time limits, so a slow GitHub can't hang the sign-in
                        .tokenEndpoint(token -> token.accessTokenResponseClient(tokenClientWithTimeouts(httpSettings)))
                        // Our check: the account must have a verified @cit.edu email (FR-002)
                        .userInfoEndpoint(userInfo -> userInfo.userService(gitHubUserService))
                        // Keep GitHub's token in the session only; starting our session throws it away
                        .authorizedClientRepository(new HttpSessionOAuth2AuthorizedClientRepository())
                        .successHandler(gitHubLoginHandler)
                        .failureHandler(gitHubLoginHandler))
                .exceptionHandling(exceptions -> exceptions
                        // Nobody is signed in
                        .authenticationEntryPoint((request, response, exception) ->
                                writeJsonError(response, HttpStatus.UNAUTHORIZED, "Please sign in first."))
                        // Signed in, but with the other role (FR-008)
                        .accessDeniedHandler((request, response, exception) ->
                                writeJsonError(response, HttpStatus.FORBIDDEN, "Sorry, you can't open this page. "
                                        + "Professor pages are only for professors, and student pages only for students.")));
        return http.build();
    }

    // Spring Security's standard token client, with the converters and error handler it needs, plus our time limits
    private static DefaultAuthorizationCodeTokenResponseClient tokenClientWithTimeouts(ExternalHttpSettings httpSettings) {
        RestTemplate restTemplate = new RestTemplate(List.of(
                new FormHttpMessageConverter(), new OAuth2AccessTokenResponseHttpMessageConverter()));
        restTemplate.setErrorHandler(new OAuth2ErrorResponseErrorHandler());
        restTemplate.setRequestFactory(httpSettings.requestFactory());
        DefaultAuthorizationCodeTokenResponseClient tokenClient = new DefaultAuthorizationCodeTokenResponseClient();
        tokenClient.setRestOperations(restTemplate);
        return tokenClient;
    }

    /**
     * CORS: only the CheckedIn frontend (FRONTEND_URL, default http://localhost:5173) may call the API from a browser,
     * with its session cookie. Never "*": any other website gets no CORS headers, so the browser blocks it.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${checkedin.frontend-url}") String frontendUrl) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(frontendUrl));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        cors.setAllowedHeaders(List.of("Content-Type"));
        cors.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }

    /**
     * Allows the request only if someone is signed in AND the professor list says, right now, that
     * they have this role. Asked on every request (the list is in memory, so this is cheap), so a
     * change to the list takes effect at once instead of at the next sign-in.
     */
    private static AuthorizationManager<RequestAuthorizationContext> hasRoleRightNow(RoleService roleService, Role role) {
        return (authentication, requestContext) -> {
            Authentication signIn = authentication.get();
            boolean signedIn = signIn != null && signIn.isAuthenticated()
                    && !(signIn instanceof AnonymousAuthenticationToken);
            return new AuthorizationDecision(signedIn && roleService.roleFor(signIn.getName()) == role);
        };
    }

    // Spring Security stops a request before it reaches our controllers, so GlobalExceptionHandler
    // never sees these errors. This writes the same { "message": "..." } JSON by hand.
    private void writeJsonError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ErrorResponse(message));
    }
}
