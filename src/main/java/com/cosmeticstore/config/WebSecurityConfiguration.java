package com.cosmeticstore.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;

/** Phân quyền URL trong khi tiếp tục dùng UserDetailsService do Salespoint cung cấp. */
@Configuration
public class WebSecurityConfiguration {

    @Bean
    SecurityFilterChain applicationSecurityFilterChain(
            HttpSecurity http, UserDetailsService userDetailsService) throws Exception {
        return http
                // Salespoint đăng ký UserDetailsService và BCryptPasswordEncoder cho UserAccount.
                .userDetailsService(userDetailsService)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers("/", "/home", "/css/**", "/js/**", "/images/**").permitAll()
                        .requestMatchers("/login").permitAll()
                        .requestMatchers("/manager/**").hasRole("MANAGER")
                        .requestMatchers("/staff/inventory/expired-reports").hasRole("STAFF")
                        .requestMatchers("/staff/**").hasAnyRole("MANAGER", "STAFF")
                        .anyRequest().authenticated())
                // H2 Console chỉ bật trong profile dev; console cần POST không CSRF và iframe cùng nguồn.
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()))
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/home", true)
                        .failureUrl("/login?error")
                        .permitAll())
                // CSRF vẫn bật mặc định; form logout Thymeleaf sẽ gửi token POST.
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll())
                .build();
    }
}
