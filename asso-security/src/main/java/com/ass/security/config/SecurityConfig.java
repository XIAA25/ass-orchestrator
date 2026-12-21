package com.ass.security.config;

import com.ass.security.ProblemDetailAccessDeniedHandler;
import com.ass.security.ProblemDetailAuthenticationEntryPoint;
import com.ass.security.TokenAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private TokenAuthenticationFilter tokenAuthenticationFilter;

    @Autowired
    private ProblemDetailAuthenticationEntryPoint problemDetailAuthenticationEntryPoint;

    @Autowired
    private ProblemDetailAccessDeniedHandler problemDetailAccessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CSRF tokens are off: cookies are SameSite=Lax, so cross-site POST/PUT/DELETE requests
                // carry no credentials. This relies on never exposing a state-changing GET (ADR-006).
                .csrf(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Authorization is declared on every endpoint with @PreAuthorize (Java contract, section 10),
                // and EndpointSecurityIntegrationTest fails when an endpoint forgets it.
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(problemDetailAuthenticationEntryPoint)
                        .accessDeniedHandler(problemDetailAccessDeniedHandler))
                .addFilterBefore(tokenAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    // The filter is a bean, so Spring Boot would also register it as a plain servlet filter and run it
    // outside the security chain. It must only run inside the chain configured above.
    @Bean
    public FilterRegistrationBean<TokenAuthenticationFilter> tokenAuthenticationFilterRegistration() {
        FilterRegistrationBean<TokenAuthenticationFilter> registration =
                new FilterRegistrationBean<>(tokenAuthenticationFilter);
        registration.setEnabled(false);
        return registration;
    }
}
