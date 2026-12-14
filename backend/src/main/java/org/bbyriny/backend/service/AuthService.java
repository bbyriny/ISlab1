package org.bbyriny.backend.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.bbyriny.backend.dto.UserInfo;
import org.bbyriny.backend.entity.AppUser;
import org.bbyriny.backend.entity.Role;
import org.bbyriny.backend.exception.ConflictException;
import org.bbyriny.backend.repository.AppUserRepository;

@Service
public class AuthService implements CommandLineRunner {
    private final AppUserRepository userRepository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.findByUsername("admin").isEmpty()) {
            save("admin", "admin", Role.ADMIN);
        }
    }

    public UserInfo register(String username, String password) {
        if (userRepository.findByUsername(username).isPresent()) {
            throw new ConflictException("Пользователь \"" + username + "\" уже существует");
        }
        return save(username, password, Role.USER);
    }

    public UserInfo login(String username, String password) {
        AppUser user = userRepository.findByUsername(username).orElse(null);
        if (user == null || !encoder.matches(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Неверный логин или пароль");
        }
        return toInfo(user);
    }

    private UserInfo save(String username, String password, Role role) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(encoder.encode(password));
        user.setRole(role);
        return toInfo(userRepository.save(user));
    }

    private UserInfo toInfo(AppUser user) {
        return new UserInfo(user.getId(), user.getUsername(), user.getRole());
    }
}
