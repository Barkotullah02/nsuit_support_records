package com.example.itsupport.config;

import com.example.itsupport.model.AppUser;
import com.example.itsupport.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;

/**
 * Spring Security configuration.
 *
 * Route protection matrix:
 *  /records/**                 -> VIEWER, CREATOR, SUPER_ADMIN
 *  /records/create             -> CREATOR, SUPER_ADMIN
 *  /records/{id}/edit          -> SUPER_ADMIN
 *  /records/{id}/notes         -> VIEWER, CREATOR, SUPER_ADMIN
 *  /records/{id}/delete        -> SUPER_ADMIN
 *  /admin/backup/**            -> VIEWER, CREATOR, SUPER_ADMIN
 *  /admin/**                   -> SUPER_ADMIN
 *
 * Roles are prefixed with ROLE_ by Spring Security convention, so the
 * enum values VIEWER, CREATOR, SUPER_ADMIN become ROLE_VIEWER, etc.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final UserService userService;

    public SecurityConfig(UserService userService) {
        this.userService = userService;
    }

    // ── UserDetailsService backed by in-memory UserService ───────────────────

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            AppUser user = userService.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

            if (!user.isEnabled()) {
                throw new UsernameNotFoundException("Account disabled: " + username);
            }

            return new User(
                    user.getUsername(),
                    user.getPassword(),
                    user.isEnabled(),
                    true, true, true,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
            );
        };
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService());
        provider.setPasswordEncoder(userService.getPasswordEncoder());
        return provider;
    }

    // ── Security filter chain ─────────────────────────────────────────────────

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authenticationProvider(authenticationProvider())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/css/**", "/js/**", "/images/**").permitAll()
                .requestMatchers("/admin/backup/**").hasAnyRole("VIEWER", "CREATOR", "SUPER_ADMIN")
                .requestMatchers("/admin/**").hasRole("SUPER_ADMIN")
                .requestMatchers("/reports/**").hasAnyRole("VIEWER", "CREATOR", "SUPER_ADMIN")
                .requestMatchers("/records/create", "/records/save").hasAnyRole("CREATOR", "SUPER_ADMIN")
                .requestMatchers("/records/*/status").hasAnyRole("CREATOR", "SUPER_ADMIN")
                .requestMatchers("/records/*/notes").hasAnyRole("VIEWER", "CREATOR", "SUPER_ADMIN")
                .requestMatchers("/records/*/attachment", "/records/*/attachment/remove").hasAnyRole("VIEWER", "CREATOR", "SUPER_ADMIN")
                .requestMatchers("/records/*/edit", "/records/*/update").hasRole("SUPER_ADMIN")
                .requestMatchers("/records/*/delete").hasRole("SUPER_ADMIN")
                .requestMatchers("/records/**", "/dashboard").hasAnyRole("VIEWER", "CREATOR", "SUPER_ADMIN")
                .requestMatchers("/team-members", "/team-members/**").hasAnyRole("VIEWER", "CREATOR", "SUPER_ADMIN")
                .requestMatchers("/login", "/error", "/access-denied").permitAll()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/dashboard", true)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/access-denied")
            );

        return http.build();
    }
}
