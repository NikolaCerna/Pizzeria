package sk.ukf.pizzeria.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        HttpSessionRequestCache requestCache = new HttpSessionRequestCache();
        SavedRequestAwareAuthenticationSuccessHandler defaultLoginSuccess =
                new SavedRequestAwareAuthenticationSuccessHandler();
        defaultLoginSuccess.setDefaultTargetUrl("/");
        defaultLoginSuccess.setRequestCache(requestCache);

        http
                .requestCache(cache -> cache.requestCache(requestCache))
                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                        .requestMatchers(
                                "/",
                                "/menu",
                                "/menu/**",
                                "/login",
                                "/register",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/uploads/**",
                                "/favicon.ico",
                                "/error"
                        ).permitAll()

                        .requestMatchers("/profile", "/profile/**")
                        .authenticated()

                        .requestMatchers("/customer/**")
                        .hasRole("CUSTOMER")

                        .requestMatchers("/chef/**")
                        .hasRole("CHEF")

                        .requestMatchers("/courier/**")
                        .hasRole("COURIER")

                        .anyRequest().denyAll()
                )

                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler((request, response, authentication) -> {
                            if (authentication.getAuthorities().stream()
                                    .anyMatch(a -> "ROLE_COURIER".equals(a.getAuthority()))) {
                                requestCache.removeRequest(request, response);
                                new SimpleUrlAuthenticationSuccessHandler("/courier/orders")
                                        .onAuthenticationSuccess(request, response, authentication);
                                return;
                            }
                            if (authentication.getAuthorities().stream()
                                    .anyMatch(a -> "ROLE_CHEF".equals(a.getAuthority()))) {
                                requestCache.removeRequest(request, response);
                                new SimpleUrlAuthenticationSuccessHandler("/chef/orders")
                                        .onAuthenticationSuccess(request, response, authentication);
                                return;
                            }
                            String slug = validPizzaSlug(request.getParameter("pizza"));
                            if (slug == null) {
                                defaultLoginSuccess.onAuthenticationSuccess(request, response, authentication);
                                return;
                            }

                            // Accept only a local pizza slug, never an arbitrary redirect URL.
                            requestCache.removeRequest(request, response);
                            new SimpleUrlAuthenticationSuccessHandler("/menu/" + slug)
                                    .onAuthenticationSuccess(request, response, authentication);
                        })
                        .failureHandler((request, response, exception) -> {
                            String slug = validPizzaSlug(request.getParameter("pizza"));
                            String failureUrl = "/login?error";
                            if (slug != null) {
                                failureUrl += "&pizza=" + slug;
                            }
                            new SimpleUrlAuthenticationFailureHandler(failureUrl)
                                    .onAuthenticationFailure(request, response, exception);
                        })
                        .permitAll()
                )

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                );

        return http.build();
    }

    private static String validPizzaSlug(String slug) {
        return slug != null && slug.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,99}")
                ? slug : null;
    }
}