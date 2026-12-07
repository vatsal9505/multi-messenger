package com.project.multimessenger.controller;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.multimessenger.model.User;
import com.project.multimessenger.service.UserService;

@RestController
@CrossOrigin(origins = "*")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping("/users")
    public List<Map<String, Object>> getAllUsers() {
        List<User> users = userService.getAllUsers();

return users.stream()
        .map(user -> Map.<String, Object>of(
                "id", user.getId(),
                "fullName", user.getFullName()
        ))
        .collect(Collectors.toList());
    }
}
