package com.kanban.project;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kanban.project.controller.AuthController;
import com.kanban.project.controller.RegisterController;
import com.kanban.project.security.DatabaseUserDetailsService;
import com.kanban.project.security.SecurityConfig;
import com.kanban.project.service.RegisterService;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = { RegisterController.class, AuthController.class })
@Import(SecurityConfig.class)
class AdminRegistrationMvcTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @MockBean RegisterService registration;
    @MockBean UserService users;
    @MockBean DatabaseUserDetailsService details;
    private final String data = """
        {"fullName":"Test Member","username":"qa_member","email":"qa_member@gmail.com","jobPosition":"DEV","password":"Example1234","confirmPassword":"Example1234"}
        """;

    private MockHttpSession session(String role) {
        MockHttpSession session = new MockHttpSession();
        if (role != null) {
            var authentication = new UsernamePasswordAuthenticationToken("test@gmail.com", "unused",
                AuthorityUtils.createAuthorityList("ROLE_" + role));
            session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, new SecurityContextImpl(authentication));
        }
        return session;
    }
    private MockHttpServletRequestBuilder registrationPost(String url, MockHttpSession session) throws Exception {
        String raw = mvc.perform(get("/api/auth/csrf").session(session))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode csrf = mapper.readTree(raw);
        return post(url).session(session).header(csrf.get("headerName").asText(), csrf.get("token").asText())
            .contentType("application/json").content(data);
    }
    @Test void loginNoLongerLinksToRegistration() throws Exception {
        mvc.perform(get("/login.html")).andExpect(status().isOk())
            .andExpect(content().string(not(containsString("/register.html"))));
    }
    @Test void guestCannotOpenOrRegister() throws Exception {
        MockHttpSession session = session(null);
        mvc.perform(get("/register.html").session(session)).andExpect(status().is3xxRedirection());
        mvc.perform(registrationPost("/api/admin/users/register", session)).andExpect(status().is3xxRedirection());
        verifyNoInteractions(registration);
    }
    @Test void regularUserCannotOpenOrRegister() throws Exception {
        MockHttpSession session = session("USER");
        mvc.perform(get("/register.html").session(session)).andExpect(status().isForbidden());
        mvc.perform(registrationPost("/api/admin/users/register", session)).andExpect(status().isForbidden());
        verifyNoInteractions(registration);
    }
    @Test void adminCanOpenUsersAndCreateForm() throws Exception {
        MockHttpSession session = session("ADMIN");
        mvc.perform(get("/users.html").session(session)).andExpect(status().isOk())
            .andExpect(content().string(containsString("/register.html")));
        mvc.perform(get("/register.html").session(session)).andExpect(status().isOk())
            .andExpect(content().string(containsString("/users.html")));
        mvc.perform(registrationPost("/api/admin/users/register", session)).andExpect(status().isCreated());
        verify(registration).register(any());
    }
    @Test void previousPublicEndpointDeniedEvenForAdmin() throws Exception {
        mvc.perform(registrationPost("/api/auth/register", session("ADMIN"))).andExpect(status().isForbidden());
        verifyNoInteractions(registration);
    }
    @Test void csrfStillRequiredForAdmin() throws Exception {
        mvc.perform(post("/api/admin/users/register").session(session("ADMIN"))
            .contentType("application/json").content(data)).andExpect(status().isForbidden());
        verifyNoInteractions(registration);
    }
}