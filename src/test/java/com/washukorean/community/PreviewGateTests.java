package com.washukorean.community;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PreviewGateTests {
    private static final String PASSWORD = "test-only-preview-password";

    @Configuration
    @EnableWebSecurity
    @EnableWebMvc
    static class WebConfig {
        @Bean InMemoryUserDetailsManager users() {
            return new InMemoryUserDetailsManager(User.withUsername("tester")
                    .password("{noop}test-only-member-password").roles("MEMBER").build());
        }
        @Bean Endpoints endpoints() { return new Endpoints(); }
    }

    @RestController
    static class Endpoints {
        @GetMapping({"/", "/api/boards", "/api/uploads/example", "/login.html"})
        String content() { return "site content"; }
    }

    private static class Site implements AutoCloseable {
        final AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
        final MockMvc mvc;
        Site(boolean preview) {
            context.setServletContext(new MockServletContext());
            context.register(WebConfig.class, SecurityConfig.class);
            if (preview) {
                PreviewSettings settings = new PreviewSettings();
                settings.setPassword(PASSWORD);
                context.addBeanFactoryPostProcessor(factory -> factory.registerSingleton("previewSettings", settings));
            }
            context.refresh();
            mvc = MockMvcBuilders.webAppContextSetup(context)
                    .addFilters(context.getBean(FilterChainProxy.class)).build();
        }
        public void close() { context.close(); }
        MvcResult form() throws Exception {
            return mvc.perform(get("/preview").servletPath("/preview").secure(true))
                    .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                    .andReturn();
        }
    }

    private String token(MvcResult form) throws Exception {
        var match = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"")
                .matcher(form.getResponse().getContentAsString());
        assertThat(match.find()).isTrue();
        return match.group(1);
    }

    @Test void gatesPagesApisAndAttachmentsAndRequiresCsrf() throws Exception {
        try (Site site = new Site(true)) {
            site.mvc.perform(get("/"))
                    .andExpect(status().isSeeOther()).andExpect(header().string("Location", "/preview"));
            for (String path : new String[]{"/api/boards", "/api/uploads/example"}) {
                site.mvc.perform(get(path).servletPath(path)).andExpect(status().isForbidden());
            }
            site.mvc.perform(post("/preview").servletPath("/preview").param("password", PASSWORD))
                    .andExpect(status().isForbidden());
        }
    }

    @Test void acceptsPasswordRotatesSessionAndPreservesAccessThroughMemberLogin() throws Exception {
        try (Site site = new Site(true)) {
            var form = site.form();
            var session = (MockHttpSession) form.getRequest().getSession(false);
            String oldId = session.getId();
            String csrf = token(form);
            site.mvc.perform(post("/preview").servletPath("/preview").session(session)
                            .param("_csrf", csrf).param("password", PASSWORD))
                    .andExpect(status().isSeeOther()).andExpect(header().string("Location", "/"));
            assertThat(session.getId()).isNotEqualTo(oldId);
            for (String path : new String[]{"/", "/api/boards", "/api/uploads/example"}) {
                site.mvc.perform(get(path).servletPath(path.equals("/") ? "" : path).session(session))
                        .andExpect(status().isOk()).andExpect(content().string("site content"));
            }
            site.mvc.perform(post("/login").servletPath("/login").session(session)
                            .param("_csrf", csrf).param("username", "tester")
                            .param("password", "test-only-member-password"))
                    .andExpect(status().isFound()).andExpect(redirectedUrl("/"));
            site.mvc.perform(get("/").session(session))
                    .andExpect(status().isOk());
            site.mvc.perform(get("/"))
                    .andExpect(status().isSeeOther());
        }
    }

    @Test void rejectsWrongPasswordsAndThrottlesAcrossSessions() throws Exception {
        try (Site site = new Site(true)) {
            var form = site.form();
            var session = (MockHttpSession) form.getRequest().getSession(false);
            String csrf = token(form);
            for (int i = 0; i < 30; i++) {
                site.mvc.perform(post("/preview").servletPath("/preview").session(session)
                                .param("_csrf", csrf).param("password", "wrong"))
                        .andExpect(status().isForbidden());
            }
            site.mvc.perform(get("/api/boards").servletPath("/api/boards").session(session))
                    .andExpect(status().isForbidden());
            var other = site.form();
            site.mvc.perform(post("/preview").servletPath("/preview")
                            .session((MockHttpSession) other.getRequest().getSession(false))
                            .param("_csrf", token(other)).param("password", PASSWORD))
                    .andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "60"));
        }
    }

    @Test void normalLocalConfigurationDoesNotEnableTheGate() throws Exception {
        try (Site site = new Site(false)) {
            site.mvc.perform(get("/")).andExpect(status().isOk());
        }
    }
}
