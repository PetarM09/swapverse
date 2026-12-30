package rs.swapverse.core.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.servlet.HandlerExceptionResolver;
import rs.swapverse.core.auth.security.AccountSessions;
import rs.swapverse.core.common.exception.ApiException;

@Configuration
class SecurityConfig {
    /** What is not listed here needs an account. */
    @Bean
    SecurityFilterChain security(HttpSecurity http, AccountSessions sessions, CsrfTokenRepository csrfTokens,
                                 @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) {
        return http
                .authorizeHttpRequests(rules -> rules
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/sign-up", "/api/auth/sign-in", "/api/auth/sign-out").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/places", "/api/categories", "/api/categories/*",
                                "/api/listings", "/api/listings/*", "/api/photos/*").permitAll()
                        // not for the public: the web server in front passes on only /api
                        .requestMatchers("/internal/**", "/actuator/health/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.spa().csrfTokenRepository(csrfTokens).ignoringRequestMatchers("/internal/**"))
                .securityContext(context -> context.securityContextRepository(sessions))
                .exceptionHandling(refused -> refused
                        .authenticationEntryPoint((request, response, e) -> errors.resolveException(request, response, null,
                                new ApiException(HttpStatus.UNAUTHORIZED, "NOT_SIGNED_IN", "Prijavi se da nastaviš")))
                        .accessDeniedHandler((request, response, e) -> errors.resolveException(request, response, null,
                                e instanceof CsrfException
                                        ? new ApiException(HttpStatus.FORBIDDEN, "CSRF", "Osveži stranu, pa pokušaj ponovo")
                                        : new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Nemaš pravo na ovo"))))
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .build();
    }

    /** The web app reads the token from the cookie and sends it back in the X-XSRF-TOKEN header. */
    @Bean
    CsrfTokenRepository csrfTokens(@Value("${server.servlet.session.cookie.secure}") boolean secure) {
        CookieCsrfTokenRepository tokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
        tokens.setCookieCustomizer(cookie -> cookie.secure(secure).sameSite("Lax"));
        return tokens;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
