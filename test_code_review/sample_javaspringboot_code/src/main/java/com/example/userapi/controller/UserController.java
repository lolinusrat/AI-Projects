package com.example.userapi.controller;

import com.example.userapi.model.User;
import com.example.userapi.service.UserService;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for the user API. Returns domain objects directly.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/login")
    public User login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        return userService.login(username, password);
    }

    @PostMapping("/register")
    public String register(@RequestBody User user) {
        try {
            userService.register(user);
            return "registered";
        } catch (Exception e) {
            return "error: " + e.getMessage();
        }
    }

    @GetMapping("/search")
    public List<User> search(@RequestParam("q") String query) {
        return userService.search(query);
    }

    @GetMapping("/{username}")
    public User getUser(@org.springframework.web.bind.annotation.PathVariable String username) {
        return userService.getByUsername(username);
    }
}
