package com.eventtix.infra;

import com.eventtix.service.AccountRecord;
import com.eventtix.service.AccountStore;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Accounts in a file (salted password hashes only), so they survive a restart. */
public class FileAccountStore implements AccountStore {
    private final Path file;

    public FileAccountStore(Path file) { this.file = file; }

    @Override public synchronized Optional<AccountRecord> find(String username) { return Optional.ofNullable(read().get(username)); }

    @Override public synchronized void save(AccountRecord account) {
        Map<String, AccountRecord> data = read();
        data.put(account.username(), account);
        write(data);
    }

    @Override public synchronized List<AccountRecord> all() { return new ArrayList<>(read().values()); }

    @SuppressWarnings("unchecked")
    private Map<String, AccountRecord> read() {
        if (!Files.exists(file)) return new LinkedHashMap<>();
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            return (Map<String, AccountRecord>) in.readObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private void write(Map<String, AccountRecord> data) {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(tmp))) {
                out.writeObject(new LinkedHashMap<>(data));
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
