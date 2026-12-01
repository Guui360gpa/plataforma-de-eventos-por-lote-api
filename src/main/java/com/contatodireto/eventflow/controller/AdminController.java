package com.contatodireto.eventflow.controller;

import com.contatodireto.eventflow.dto.AdminUserResponse;
import com.contatodireto.eventflow.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    @GetMapping
    public List<AdminUserResponse> list() {
        return userService.listUsers();
    }

    @PutMapping("/{id}/ban")
    public ResponseEntity<Void> ban(@PathVariable Long id) {
        userService.banUser(id);
        return ResponseEntity.noContent().build();
    }
}
