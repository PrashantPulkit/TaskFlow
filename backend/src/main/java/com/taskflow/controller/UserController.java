package com.taskflow.controller;

import com.taskflow.dto.response.UserResponse;
import com.taskflow.service.AuthService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final AuthService auth;
    public UserController(AuthService auth) { this.auth = auth; }

    @GetMapping("/search")
    public List<UserResponse> search(@RequestParam(required = false) String email) {
        return auth.search(email);
    }
}
