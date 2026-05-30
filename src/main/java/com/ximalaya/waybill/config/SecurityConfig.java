package com.ximalaya.waybill.config;

import com.ximalaya.waybill.security.AdminUserDetailsService;
import com.ximalaya.waybill.security.CaptchaAuthenticationFilter;
import com.ximalaya.waybill.service.CaptchaService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final AdminUserDetailsService adminUserDetailsService;
    private final CaptchaService captchaService;

    public SecurityConfig(AdminUserDetailsService adminUserDetailsService,
                          CaptchaService captchaService) {
        this.adminUserDetailsService = adminUserDetailsService;
        this.captchaService = captchaService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/track", "/css/**", "/js/**", "/captcha", "/captcha/**").permitAll()
                        .requestMatchers("/admin/login").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/admin/login")
                        .loginProcessingUrl("/admin/login")
                        .defaultSuccessUrl("/admin/waybills", true)
                        .failureUrl("/admin/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/admin/logout")
                        .logoutSuccessUrl("/admin/login?logout")
                        .permitAll()
                )
                .userDetailsService(adminUserDetailsService)
                .addFilterBefore(new CaptchaAuthenticationFilter(captchaService),
                        UsernamePasswordAuthenticationFilter.class)
                .csrf(csrf -> csrf.ignoringRequestMatchers("/captcha"))
                .headers(headers -> headers.frameOptions(frame -> frame.deny()));

        return http.build();
    }
}
