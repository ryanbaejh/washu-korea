package com.washukorean.community;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/api/users/csrf").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/uploads/*", "/js/rich-editor.js", "/js/vendor/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/boards/*/posts", "/api/posts/*",
                        "/board.html", "/post.html", "/js/board.js", "/js/post.js", "/js/forum-api.js").permitAll()
                .requestMatchers(HttpMethod.GET,
                        "/api/boards", "/forum.html", "/css/forum.css", "/js/forum.js").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/users/register", "/api/users/registration-profile", "/api/users/email-verification/code").permitAll()
                .requestMatchers(HttpMethod.GET,
                        "/register.html", "/css/register.css", "/js/register.js",
                        "/signup-profile.html", "/js/signup-profile.js", "/js/signup-api.js").permitAll()
                .requestMatchers(HttpMethod.GET,
                        "/login.html", "/css/login.css", "/js/login.js").permitAll()
                .requestMatchers(HttpMethod.GET,
                        "/", "/index.html", "/css/home.css", "/js/home.js", "/js/i18n.js").permitAll()
                .anyRequest().authenticated()
        ).exceptionHandling(errors -> errors
                .defaultAuthenticationEntryPointFor((request, response, error) -> response.setStatus(401),
                        request -> request.getServletPath().startsWith("/api/posts/")
                                || request.getServletPath().startsWith("/api/uploads")
                                || request.getServletPath().matches("/api/boards/[^/]+/posts"))
                .defaultAuthenticationEntryPointFor(
                        new org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint("/login.html"),
                        request -> true)
        ).formLogin(login -> login
                .loginPage("/login.html")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login.html?error")
                .permitAll()
        ).logout(logout -> logout.logoutSuccessUrl("/"));

        return http.build();
    }
}
