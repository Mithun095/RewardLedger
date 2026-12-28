package com.rewardledger.config;

import com.rewardledger.customer.CustomerRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // CSRF protects cookie-based logins. This API has no cookies or sessions.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/customers").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/vouchers/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("STAFF")
                        .anyRequest().hasRole("CUSTOMER"))
                .httpBasic(Customizer.withDefaults())
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Tells Spring Security where users live: one staff account from config, customers from MySQL. */
    @Bean
    UserDetailsService userDetailsService(CustomerRepository customers, PasswordEncoder encoder,
            @Value("${app.admin.username}") String adminUsername,
            @Value("${app.admin.password}") String adminPassword) {
        String adminHash = encoder.encode(adminPassword);
        return username -> {
            if (username.equals(adminUsername)) {
                return User.withUsername(adminUsername).password(adminHash).roles("STAFF").build();
            }
            return customers.findByEmail(username)
                    .map(c -> User.withUsername(c.getEmail()).password(c.getPasswordHash()).roles("CUSTOMER").build())
                    .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
        };
    }
}
