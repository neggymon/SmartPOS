package com.smartpos.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/tenants", "/api/tenants/**")
                            .hasAnyRole("TENANT_READ", "TENANT_ADMIN", "ADMIN")
                        .requestMatchers("/api/tenants", "/api/tenants/**")
                            .hasAnyRole("TENANT_ADMIN", "ADMIN")
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    UserDetailsService userDetailsService() {
        UserDetails reader = User.withUsername("tenant-reader")
                .password("{noop}reader-password")
                .roles("TENANT_READ")
                .build();
        UserDetails admin = User.withUsername("tenant-admin")
                .password("{noop}admin-password")
                .roles("TENANT_ADMIN", "ADMIN")
                .build();
        return new InMemoryUserDetailsManager(reader, admin);
    }
}
