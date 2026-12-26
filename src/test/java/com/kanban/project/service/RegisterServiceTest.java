package com.kanban.project.service;

import com.kanban.project.dto.RegisterRequest;
import com.kanban.project.entity.UserEntity;
import com.kanban.project.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegisterServiceTest {
    private UserRepository users;
    private WorkspaceService workspace;
    private BCryptPasswordEncoder encoder;
    private RegisterService service;
    private RegisterRequest request;
    @BeforeEach void setup(){
        users=mock(UserRepository.class);
        workspace=mock(WorkspaceService.class);
        encoder=new BCryptPasswordEncoder(4);
        service=new RegisterService(users,encoder,workspace);
        request=new RegisterRequest();
        request.setUsername("QA_MEMBER");
        request.setEmail("qa_member@gmail.com");
        request.setFullName("Test Member");
        request.setJobPosition("DEV");
        request.setPassword("Example1234");
        request.setConfirmPassword("Example1234");
    }
    @Test void adminCreatesInactiveUserWithHashedPassword(){
        service.register(request);
        verify(workspace).requireAdmin();
        var captured=ArgumentCaptor.forClass(UserEntity.class);
        verify(users).saveAndFlush(captured.capture());
        UserEntity result=captured.getValue();
        assertEquals("USER",result.getSystemRole());
        assertEquals("qa_member",result.getUsername());
        assertFalse(result.getActive());
        assertTrue(encoder.matches("Example1234",result.getPasswordHash()));
        assertNotEquals("Example1234",result.getPasswordHash());
    }
    @Test void userCannotCreate(){
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN)).when(workspace).requireAdmin();
        assertEquals(HttpStatus.FORBIDDEN,assertThrows(ResponseStatusException.class,()->service.register(request)).getStatusCode());
        verifyNoInteractions(users);
    }
    @Test void duplicateEmailNotSaved(){
        when(users.existsByEmailIgnoreCase("qa_member@gmail.com")).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT,assertThrows(ResponseStatusException.class,()->service.register(request)).getStatusCode());
        verify(users,never()).saveAndFlush(any());
    }
    @Test void invalidConfirmationNotSaved(){
        request.setConfirmPassword("WrongPass123");
        assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ResponseStatusException.class,()->service.register(request)).getStatusCode());
        verify(users,never()).saveAndFlush(any());
    }
}