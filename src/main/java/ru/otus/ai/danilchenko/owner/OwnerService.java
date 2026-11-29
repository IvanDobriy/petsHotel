package ru.otus.ai.danilchenko.owner;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.ai.danilchenko.common.exception.ValidationException;
import ru.otus.ai.danilchenko.wallet.WalletRepository;

@Service
@RequiredArgsConstructor
public class OwnerService {
    private final OwnerRepository owners;
    private final WalletRepository wallets;
    private final PasswordEncoder passwords;

    @Transactional
    public Owner create(String name, String phone, String email, String password, String currency) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ValidationException("password", "must fit in 72 UTF-8 bytes");
        }
        var owner = owners.create(name.strip(), phone, email.strip().toLowerCase(Locale.ROOT), passwords.encode(password));
        wallets.create(owner.id(), currency == null ? "RUB" : currency);
        return owner;
    }
}
