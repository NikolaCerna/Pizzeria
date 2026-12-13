package sk.ukf.pizzeria.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import sk.ukf.pizzeria.security.PizzaReturnTarget;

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
        http
                .requestCache(cache -> cache.disable())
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
                            requestCache.removeRequest(request, response);
                            String target = "/";
                            if (authentication.getAuthorities().stream()
                                    .anyMatch(a -> "ROLE_COURIER".equals(a.getAuthority()))) {
                                target = "/courier/orders";
                            } else if (authentication.getAuthorities().stream()
                                    .anyMatch(a -> "ROLE_CHEF".equals(a.getAuthority()))) {
                                target = "/chef/orders";
                            } else if (authentication.getAuthorities().stream()
                                    .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()))) {
                                String slug = PizzaReturnTarget.validSlug(request.getParameter("pizza"));
                                if (slug != null) {
                                    target = "/menu/" + slug;
                                }
                            }
                            new SimpleUrlAuthenticationSuccessHandler(target)
                                    .onAuthenticationSuccess(request, response, authentication);
                        })
                        .failureHandler((request, response, exception) -> {
                            String slug = PizzaReturnTarget.validSlug(request.getParameter("pizza"));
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

}