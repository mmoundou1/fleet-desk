package com.moundou.fleetdesk.web;

import com.moundou.fleetdesk.identity.EmployeeSignIn;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

/**
 * The outer wall: every address needs a signed-in employee unless it is listed here
 * (Auth.Login-1). Which role may do what is checked in the services (CON-1).
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, EmployeeSignIn employeeSignIn) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/healthz", "/login", "/error", "/css/**").permitAll()
                .anyRequest().authenticated())
            .oauth2Login(login -> login
                .loginPage("/login")
                .userInfoEndpoint(userInfo -> userInfo.oidcUserService(employeeSignIn))
                .failureHandler(explainOnSignInPage()))
            .logout(logout -> logout.logoutSuccessUrl("/login?signedOut"));
        return http.build();   // CSRF protection stays on, Spring Security's default
    }

    /** Sends a failed sign-in back to the sign-in page with a reason, and logs it. */
    private static AuthenticationFailureHandler explainOnSignInPage() {
        return (request, response, exception) -> {
            String code = exception instanceof OAuth2AuthenticationException oauth
                    ? oauth.getError().getErrorCode() : "";
            String target = "/login?failed";
            if (code.startsWith(EmployeeSignIn.REFUSAL_PREFIX)) {
                String reason = code.substring(EmployeeSignIn.REFUSAL_PREFIX.length());
                target = "/login?refused=" + reason;
                log.info("Sign-in refused: {}", reason);
            } else {
                log.warn("Sign-in failed: {}", exception.getMessage());
            }
            response.sendRedirect(request.getContextPath() + target);
        };
    }
}
