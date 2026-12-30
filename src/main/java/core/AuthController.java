package core;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
record AuthController(AccountRepository accounts, BCryptPasswordEncoder passwords, JwtEncoder encoder) {
    record Credentials(@NotBlank @Pattern(regexp = "[a-zA-Z0-9_]{3,40}") String username,
                       @NotBlank @Size(min = 8, max = 72) String password) {
        @AssertTrue(message = "La contraseña admite hasta 72 bytes UTF-8")
        public boolean isPasswordLengthValid() {
            return password == null || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
        }
    }

    record Token(String token) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    Token register(@Valid @RequestBody Credentials input) {
        Account account = new Account();
        account.username = input.username();
        account.hash = passwords.encode(input.password());
        accounts.save(account);
        return issue(account);
    }

    @PostMapping("/login")
    Token login(@Valid @RequestBody Credentials input) {
        Account account = accounts.findByUsername(input.username())
            .filter(a -> passwords.matches(input.password(), a.hash))
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas"));
        return issue(account);
    }

    private Token issue(Account account) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().subject(account.username)
            .issuedAt(now).expiresAt(now.plusSeconds(3600)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new Token(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue());
    }
}
