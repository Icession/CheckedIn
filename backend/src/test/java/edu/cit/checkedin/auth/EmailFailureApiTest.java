package edu.cit.checkedin.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import edu.cit.checkedin.common.ClockConfig;
import edu.cit.checkedin.common.PasswordEncoderConfig;
import edu.cit.checkedin.common.SecurityConfig;
import edu.cit.checkedin.integration.EmailSendingException;
import edu.cit.checkedin.integration.EmailService;

/**
 * Project Hardening: when Brevo is down, asking for a sign-in code is a 503 with a friendly message (never a 500),
 * and the unsent code is deleted. Runs the real LoginCodeService; only Brevo (EmailService) and the database are faked.
 */
@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, SessionService.class, GitHubLoginHandler.class, LoginCodeService.class,
        EmailAddressChecker.class, PasswordEncoderConfig.class, ClockConfig.class, EmailFailureApiTest.Settings.class})
class EmailFailureApiTest {

    @TestConfiguration
    @EnableConfigurationProperties(LoginCodeSettings.class)
    static class Settings {
    }

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailService emailService;
    @MockBean
    private LoginCodeRepository loginCodeRepository;
    @MockBean
    private AuthService authService;
    @MockBean
    private GitHubUserService gitHubUserService;
    @MockBean
    private RoleService roleService;

    @Test
    void requestCode_brevoDown_returns503WithFriendlyMessage() throws Exception {
        when(loginCodeRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(emailService.send(anyString(), any(), anyMap())).thenThrow(new EmailSendingException("Could not reach Brevo."));

        mockMvc.perform(post("/api/auth/code").contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"juan@cit.edu\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("We couldn't send the email right now. Please try again in a few minutes."));
        // Nothing half-saved: the code that was never emailed is deleted again
        verify(loginCodeRepository).delete(any(LoginCode.class));
    }

    @Test
    void requestCode_notACitEmail_returns400WithJsonError() throws Exception {
        mockMvc.perform(post("/api/auth/code").contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"juan@gmail.com\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }
}
