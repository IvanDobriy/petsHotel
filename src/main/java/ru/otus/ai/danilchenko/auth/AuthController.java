package ru.otus.ai.danilchenko.auth;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService service;

    @PostMapping("/token")
    @Operation(summary = "Issue an owner or staff bearer token")
    public ResponseEntity<AuthService.Token> login(@Valid @RequestBody Login request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(service.login(request.role(), request.login(), request.password()));
    }

    public record Login(@NotNull Actor.Role role, @NotBlank @Size(max = 254) String login,
                        @NotBlank @Size(max = 72) String password) {
    }
}
