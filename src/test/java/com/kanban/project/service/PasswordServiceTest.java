package com.kanban.project.service;

import com.kanban.project.entity.UserEntity;
import com.kanban.project.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordServiceTest {
    private UserRepository users;
    private WorkspaceService workspace;
    private BCryptPasswordEncoder encoder;
    private PasswordService service;
    private UserEntity target;

    @BeforeEach
    void setup() {
        users = mock(UserRepository.class);
        workspace = mock(WorkspaceService.class);
        encoder = new BCryptPasswordEncoder(4);
        service = new PasswordService(users, workspace, encoder);
        target = new UserEntity();
        target.setUserId(12L);
        target.setSystemRole("USER");
        target.setPasswordHash(encoder.encode("OldPass123"));
        when(users.findById(12L)).thenReturn(Optional.of(target));
        when(workspace.getCurrentUser()).thenReturn(target);
    }

    @Test void adminResetHashesPassword() {
        service.resetPassword(12L, "NewPass123", "NewPass123");
        verify(workspace).requireAdmin();
        verify(users).saveAndFlush(target);
        assertTrue(encoder.matches("NewPass123", target.getPasswordHash()));
        assertFalse(encoder.matches("OldPass123", target.getPasswordHash()));
        assertNotEquals("NewPass123", target.getPasswordHash());
    }

    @Test void nonAdminCannotReset() {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN)).when(workspace).requireAdmin();
        assertThrows(ResponseStatusException.class, () -> service.resetPassword(12L, "NewPass123", "NewPass123"));
        verifyNoInteractions(users);
    }

    @Test void administratorAccountIsProtected() {
        target.setSystemRole("ADMIN");
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
            () -> service.resetPassword(12L, "NewPass123", "NewPass123")).getStatusCode());
        verify(users, never()).saveAndFlush(any());
    }

    @Test void wrongCurrentPasswordCannotChange() {
        assertThrows(ResponseStatusException.class, () -> service.changeOwnPassword("WrongPass", "NewPass123", "NewPass123"));
        verify(users, never()).saveAndFlush(any());
        assertTrue(encoder.matches("OldPass123", target.getPasswordHash()));
    }

    @Test void userChangesOwnPassword() {
        service.changeOwnPassword("OldPass123", "NewPass123", "NewPass123");
        verify(users).saveAndFlush(target);
        assertTrue(encoder.matches("NewPass123", target.getPasswordHash()));
        assertFalse(encoder.matches("OldPass123", target.getPasswordHash()));
    }

    @Test void validateConfirmationAndBcryptByteLimit() {
        assertThrows(ResponseStatusException.class, () -> service.resetPassword(12L, "NewPass123", "Different123"));
        String longPassword = "é".repeat(37);
        assertThrows(ResponseStatusException.class, () -> service.resetPassword(12L, longPassword, longPassword));
        verify(users, never()).saveAndFlush(any());
    }
}
