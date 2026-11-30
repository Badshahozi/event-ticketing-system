package com.eventtix.service;

import com.eventtix.domain.AccountStatus;
import com.eventtix.domain.Role;
import java.io.Serializable;
import java.time.Instant;

/** One stored account. Only a salted hash of the password is kept, never the password. */
public record AccountRecord(String username, byte[] salt, byte[] hash, Role role, AccountStatus status, Instant createdAt) implements Serializable {
    public AccountRecord withStatus(AccountStatus newStatus) {
        return new AccountRecord(username, salt, hash, role, newStatus, createdAt);
    }
}
