package org.bbyriny.backend.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.bbyriny.backend.config.CacheStatisticsAspect;
import org.bbyriny.backend.dto.UserInfo;
import org.bbyriny.backend.entity.Role;
import org.bbyriny.backend.exception.ForbiddenException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/cache/logging")
public class CacheController {
    private final CacheStatisticsAspect statistics;

    public CacheController(CacheStatisticsAspect statistics) {
        this.statistics = statistics;
    }

    @GetMapping
    public Map<String, Boolean> logging(@RequestAttribute("user") UserInfo user) {
        checkAdmin(user);
        return Map.of("enabled", statistics.isEnabled());
    }

    @PutMapping
    public Map<String, Boolean> logging(@RequestAttribute("user") UserInfo user,
                                        @Valid @RequestBody LoggingRequest request) {
        checkAdmin(user);
        statistics.setEnabled(request.enabled());
        return Map.of("enabled", statistics.isEnabled());
    }

    private void checkAdmin(UserInfo user) {
        if (user.role() != Role.ADMIN) {
            throw new ForbiddenException("Изменять логирование может только администратор");
        }
    }

    public record LoggingRequest(@NotNull Boolean enabled) {
    }
}
