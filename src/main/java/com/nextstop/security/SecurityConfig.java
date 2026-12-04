package com.nextstop.security;

import org.springframework.context.annotation.*;
import org.springframework.security.authentication.*;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.csrf.*;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
    @Bean AuthenticationManager authenticationManager(AuthenticationConfiguration c)throws Exception{return c.getAuthenticationManager();}
    @Bean SecurityFilterChain security(HttpSecurity http)throws Exception{
        CookieCsrfTokenRepository csrf=CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrf.setCookiePath("/");
        http.csrf(c->c.csrfTokenRepository(csrf).csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()));
        http.cors(c->c.disable());
        http.authorizeHttpRequests(a->a
          .requestMatchers("/","/index.html","/customer.html","/admin.html","/account.html","/settings.html","/verify-email.html","/reset-password.html","/account.css","/account.js","/admin.css","/admin.js","/customer.js","/api.js","/portal.css","/landing.css","/css/**","/js/**","/assets/**","/favicon.svg","/api/auth/csrf","/api/auth/register","/api/auth/login","/api/auth/verify-email","/api/auth/verify-phone","/api/auth/resend-verification","/api/auth/resend-phone-verification","/api/auth/forgot-password","/api/auth/reset-password","/api/trains/**","/api/public/**","/actuator/health/**").permitAll()
          .requestMatchers("/api/admin/**").hasAnyRole("ADMIN","SUPER_ADMIN")
          .requestMatchers("/api/superadmin/**").hasRole("SUPER_ADMIN")
          .requestMatchers("/api/customer/**","/api/bookings/**","/api/auth/me","/api/auth/profile","/api/auth/password","/api/auth/logout").authenticated()
          .anyRequest().denyAll());
        http.exceptionHandling(e->e.authenticationEntryPoint((request,response,exception)->response.sendError(401)));
        http.sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED).sessionFixation(f->f.changeSessionId()).maximumSessions(5));
        http.headers(h->h
          .contentTypeOptions(Customizer.withDefaults())
          .frameOptions(f->f.deny())
          .referrerPolicy(r->r.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
          .contentSecurityPolicy(c->c.policyDirectives("default-src 'self'; base-uri 'self'; object-src 'none'; frame-ancestors 'none'; form-action 'self'; img-src 'self' data:; font-src 'self' https://fonts.gstatic.com https://cdn.jsdelivr.net; style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net https://fonts.googleapis.com; script-src 'self' https://cdn.jsdelivr.net; connect-src 'self'")));
        http.formLogin(f->f.disable()).httpBasic(b->b.disable());
        return http.build();
    }
}
