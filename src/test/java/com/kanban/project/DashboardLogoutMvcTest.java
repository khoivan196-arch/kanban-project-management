package com.kanban.project;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kanban.project.controller.AuthController;
import com.kanban.project.security.DatabaseUserDetailsService;
import com.kanban.project.security.SecurityConfig;
import com.kanban.project.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AuthController.class)
@Import(SecurityConfig.class)
class DashboardLogoutMvcTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @MockBean UserService users;
    @MockBean DatabaseUserDetailsService details;

    private MockHttpSession session(String role) {
        MockHttpSession session = new MockHttpSession();
        var authentication = new UsernamePasswordAuthenticationToken("test@gmail.com", "unused",
            AuthorityUtils.createAuthorityList("ROLE_" + role));
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, new SecurityContextImpl(authentication));
        return session;
    }

    @Test void dashboardContainsPostFormAndCsrfBinding() throws Exception {
        mvc.perform(get("/dashboard.html").session(session("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("action=\"/logout\" method=\"post\"")))
            .andExpect(content().string(containsString("id=\"logoutCsrf\"")))
            .andExpect(content().string(containsString("/js/dashboard.js?v=2")));
        mvc.perform(get("/js/dashboard.js?v=2"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("$(\"logoutCsrf\").name = csrf.parameterName")))
            .andExpect(content().string(containsString("$(\"logoutCsrf\").value = csrf.token")))
            .andExpect(content().string(containsString("$(\"logoutButton\").disabled = false")));
    }

    private void verifyLogout(String role) throws Exception {
        MockHttpSession session = session(role);
        String raw = mvc.perform(get("/api/auth/csrf").session(session))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode csrf = mapper.readTree(raw);
        mvc.perform(post("/logout").session(session)
            .param(csrf.get("parameterName").asText(), csrf.get("token").asText()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login.html?logout"));
        assertTrue(session.isInvalid());
        mvc.perform(get("/dashboard.html")).andExpect(status().is3xxRedirection());
    }
    @Test void adminLogoutInvalidatesSession() throws Exception { verifyLogout("ADMIN"); }
    @Test void userLogoutInvalidatesSession() throws Exception { verifyLogout("USER"); }

    @Test void logoutWithoutCsrfIsRejected() throws Exception {
        MockHttpSession session=session("ADMIN");
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
        assertFalse(session.isInvalid());
    }
}