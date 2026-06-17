package com.example.userapi;

import com.example.userapi.model.User;
import com.example.userapi.repository.UserRepository;
import com.example.userapi.service.UserService;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

/**
 * Minimal smoke test. Only covers the hardcoded-admin happy path; the
 * repository-backed branches and failure cases are untested.
 */
class UserServiceTest {

    @Test
    void adminCanLogIn() {
        UserRepository repo = mock(UserRepository.class);
        UserService service = new UserService(repo);

        User result = service.login("admin", "admin123");

        assertNotNull(result);
    }
}
