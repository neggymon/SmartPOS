package com.smartpos.common.security;

import org.springframework.beans.factory.annotation.Value;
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
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(
            PasswordEncoder encoder,
            @Value("${smartpos.bootstrap.reader-password}") String readerPassword,
            @Value("${smartpos.bootstrap.admin-password}") String adminPassword) {
        UserDetails reader = User.withUsername("tenant-reader")
                .password(encoder.encode(readerPassword))
                .roles("TENANT_READ")
                .build();
        UserDetails admin = User.withUsername("tenant-admin")
                .password(encoder.encode(adminPassword))
                .roles("TENANT_ADMIN", "ADMIN")
                .build();
        return new InMemoryUserDetailsManager(reader, admin);
    }
}
