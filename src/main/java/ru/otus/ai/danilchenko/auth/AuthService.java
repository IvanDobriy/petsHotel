package ru.otus.ai.danilchenko.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final String GET_OWNER = """
            SELECT o.id, a.password_hash FROM owners o JOIN owner_accounts a ON a.owner_id = o.id
            WHERE o.email = :email
            """;
    private static final String SAVE_SESSION = """
            INSERT INTO api_sessions(token_hash, actor_role, actor_id, owner_id, expires_at)
            VALUES (:hash, :role, :id, :owner, :expires)
            """;
    private static final String GET_SESSION = """
            SELECT actor_role, actor_id, owner_id FROM api_sessions
            WHERE token_hash = :hash AND expires_at > clock_timestamp()
            """;
    private static final String DELETE_EXPIRED = "DELETE FROM api_sessions WHERE expires_at <= clock_timestamp()";

    private final NamedParameterJdbcTemplate jdbc;
    private final PasswordEncoder passwords;
    private final String staffLogin;
    private final String staffHash;
    private final String dummyHash;
    private final SecureRandom random = new SecureRandom();

    public AuthService(NamedParameterJdbcTemplate jdbc, PasswordEncoder passwords,
                       @Value("${PETSHOTEL_STAFF_LOGIN:}") String staffLogin,
                       @Value("${PETSHOTEL_STAFF_PASSWORD_HASH:}") String staffHash) {
        this.jdbc = jdbc;
        this.passwords = passwords;
        this.staffLogin = staffLogin;
        this.staffHash = staffHash;
        this.dummyHash = passwords.encode("unused account");
    }

    @Transactional
    public Token login(Actor.Role role, String login, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Invalid credentials");
        }
        var actor = switch (role) {
            case OWNER -> {
                var account = jdbc.query(GET_OWNER, Map.of("email", login.strip().toLowerCase(Locale.ROOT)),
                        (rs, row) -> new Account(rs.getLong("id"), rs.getString("password_hash")))
                        .stream().findFirst();
                if (!passwords.matches(password, account.map(Account::hash).orElse(dummyHash)) || account.isEmpty()) {
                    throw new BadCredentialsException("Invalid credentials");
                }
                long ownerId = account.orElseThrow().id();
                yield new Actor(Actor.Role.OWNER, Long.toString(ownerId), ownerId);
            }
            case STAFF -> {
                boolean configured = !staffLogin.isBlank() && !staffHash.isBlank();
                if (!passwords.matches(password, configured ? staffHash : dummyHash)
                        || !configured || !staffLogin.equals(login)) {
                    throw new BadCredentialsException("Invalid credentials");
                }
                yield new Actor(Actor.Role.STAFF, staffLogin, null);
            }
            case SYSTEM -> throw new BadCredentialsException("Invalid credentials");
        };
        var bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var expiry = Instant.now().plusSeconds(3600);
        jdbc.update(DELETE_EXPIRED, Map.of());
        jdbc.update(SAVE_SESSION, new MapSqlParameterSource()
                .addValue("hash", hash(token)).addValue("role", actor.role().name())
                .addValue("id", actor.id()).addValue("owner", actor.ownerId())
                .addValue("expires", expiry.atOffset(ZoneOffset.UTC)));
        return new Token(token, expiry);
    }

    public Optional<Actor> authenticate(String token) {
        return jdbc.query(GET_SESSION, Map.of("hash", hash(token)), (rs, row) -> new Actor(
                Actor.Role.valueOf(rs.getString("actor_role")), rs.getString("actor_id"),
                rs.getObject("owner_id", Long.class))).stream().findFirst();
    }

    private byte[] hash(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private record Account(long id, String hash) {
    }

    public record Token(String token, Instant expiresAt) {
    }
}
