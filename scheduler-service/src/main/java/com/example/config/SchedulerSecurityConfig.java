package com.example.config;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SchedulerSecurityConfig {

    @Bean
    SecurityFilterChain schedulerFilterChain(HttpSecurity http)
            throws Exception {

        return http.csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/tasks/quartz/status", "/api/tasks/events", "/api/interservice/tasks/**").permitAll()
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/tasks/quartz/run/**").hasAuthority("ROLE_ADMIN")
                .anyRequest().denyAll())
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
                jwt.jwtAuthenticationConverter(schedulerJwtConverter())))
            .build();
    }

    @Bean
    JwtAuthenticationConverter schedulerJwtConverter() {
        JwtAuthenticationConverter converter =
            new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Set<String> roles = new HashSet<>();

            Object topLevel = jwt.getClaim("roles");
            if (topLevel instanceof Collection<?> values)
                values.forEach(role ->
                    roles.add(String.valueOf(role)));

            Object realmAccess = jwt.getClaim("realm_access");
            if (realmAccess instanceof Map<?, ?> map
                    && map.get("roles") instanceof Collection<?> values)
                values.forEach(role ->
                    roles.add(String.valueOf(role)));

            return roles.stream()
                .map(role -> role.startsWith("ROLE_")
                    ? role : "ROLE_" + role)
                .<GrantedAuthority>map(SimpleGrantedAuthority::new)
                .toList();
        });

        return converter;
    }
}
