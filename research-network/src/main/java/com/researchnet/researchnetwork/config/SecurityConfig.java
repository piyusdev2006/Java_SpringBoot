package com.researchnet.researchnetwork.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(SecurityUsersProperties.class)
public class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurityFilterChain(
            HttpSecurity http,
            @Value("${research-network.security.rate-limit.max-submissions-per-window:10}")
            int maximumSubmissions,
            @Value("${research-network.security.rate-limit.window-seconds:60}")
            long windowSeconds)
            throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/health").permitAll()
                        .requestMatchers("/api/**").hasRole("RESEARCH_USER")
                        .anyRequest().permitAll())
                .httpBasic(Customizer.withDefaults())
                .addFilterAfter(
                        new TorrentSubmissionRateLimitFilter(
                                maximumSubmissions,
                                windowSeconds),
                        BasicAuthenticationFilter.class)
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(
            SecurityUsersProperties securityUsersProperties,
            PasswordEncoder passwordEncoder) {
        Map<String, String> users = new LinkedHashMap<>(
                securityUsersProperties.getUsers());
        String primaryUsername = securityUsersProperties.getUsername();
        String primaryPassword = securityUsersProperties.getPassword();
                if (primaryUsername.isBlank() || primaryPassword.isBlank()) {
                        throw new IllegalStateException(
                                        "Set RESEARCH_NETWORK_USERNAME and RESEARCH_NETWORK_PASSWORD "
                                                        + "for the primary research account"
                        );
        }
                users.putIfAbsent(primaryUsername, primaryPassword);

        if (users.isEmpty() || users.entrySet().stream().anyMatch(
                entry -> entry.getKey().isBlank() || entry.getValue().isBlank())) {
            throw new IllegalStateException(
                    "Configure at least one non-empty research-network.security "
                            + "user and password"
            );
        }

        ArrayList<UserDetails> userDetails = new ArrayList<>();
        users.forEach((username, password) -> userDetails.add(
                User.withUsername(username)
                        .password(passwordEncoder.encode(password))
                        .roles("RESEARCH_USER")
                        .build()));

        return new InMemoryUserDetailsManager(userDetails);
    }
}