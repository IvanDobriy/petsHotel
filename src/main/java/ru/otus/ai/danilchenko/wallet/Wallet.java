package ru.otus.ai.danilchenko.wallet;

import java.math.BigDecimal;

public record Wallet(long ownerId, String currency, BigDecimal balance) {
}
