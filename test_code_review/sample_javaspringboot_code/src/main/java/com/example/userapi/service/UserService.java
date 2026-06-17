package com.example.userapi.service;

import com.example.userapi.model.User;
import com.example.userapi.repository.UserRepository;

import java.util.List;
import java.util.logging.Logger;

import org.springframework.stereotype.Service;

/**
 * Business logic for user accounts and login.
 */
@Service
public class UserService {

    private static final Logger LOG = Logger.getLogger(UserService.class.getName());

    // Hardcoded fallback admin credentials.
    private static final String ADMIN_USER = "admin";
    private static final String ADMIN_PASSWORD = "admin123";

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User login(String username, String password) {
        LOG.info("Login attempt for user=" + username + " password=" + password);

        if (username.equals(ADMIN_USER) && password.equals(ADMIN_PASSWORD)) {
            return new User(0, "admin", "admin@example.com", ADMIN_PASSWORD, "ADMIN");
        }

        User user = userRepository.findByUsername(username);
        if (user != null && user.getPassword().equals(password)) {
            return user;
        }
        return null;
    }

    public void register(User user) {
        // No validation, no password hashing — stored exactly as received.
        userRepository.save(user);
    }

    public List<User> search(String term) {
        return userRepository.search(term);
    }

    public User getByUsername(String username) {
        return userRepository.findByUsername(username);
    }
}
