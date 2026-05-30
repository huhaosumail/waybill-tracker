package com.ximalaya.waybill.security;

import com.ximalaya.waybill.service.CaptchaService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class CaptchaAuthenticationFilter extends OncePerRequestFilter {

    private final CaptchaService captchaService;
    private final AntPathRequestMatcher loginMatcher =
            new AntPathRequestMatcher("/admin/login", "POST");

    public CaptchaAuthenticationFilter(CaptchaService captchaService) {
        this.captchaService = captchaService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (loginMatcher.matches(request)) {
            String token = request.getParameter("captchaToken");
            String code = request.getParameter("captcha");
            if (!captchaService.verify(token, code)) {
                response.sendRedirect(request.getContextPath() + "/admin/login?error=captcha");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
