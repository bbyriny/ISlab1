package org.bbyriny.backend.controller;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.bbyriny.backend.dto.AuthRequest;
import org.bbyriny.backend.dto.UserInfo;
import org.bbyriny.backend.exception.UnauthorizedException;
import org.bbyriny.backend.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserInfo register(@Valid @RequestBody AuthRequest request, HttpSession session) {
        UserInfo user = service.register(request.username(), request.password());
        session.setAttribute("user", user);
        return user;
    }

    @PostMapping("/login")
    public UserInfo login(@Valid @RequestBody AuthRequest request, HttpSession session) {
        UserInfo user = service.login(request.username(), request.password());
        session.setAttribute("user", user);
        return user;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpSession session) {
        session.invalidate();
    }

    @GetMapping("/me")
    public UserInfo me(HttpSession session) {
        UserInfo user = (UserInfo) session.getAttribute("user");
        if (user == null) {
            throw new UnauthorizedException("Требуется вход в систему");
        }
        return user;
    }
}
