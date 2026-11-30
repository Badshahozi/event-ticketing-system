package com.eventtix.infra;

import com.eventtix.domain.Entity;
import com.eventtix.domain.Repository;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Second Repository implementation (L14): one Java-serialised file per entity type. It is swapped in by the
 * composition root; no service changes. Every write goes to a temporary file first and is then moved over the
 * old file, so a crash in the middle never leaves a half-written file.
 */
public class FileRepository<T extends Entity & Serializable> implements Repository<T> {
    private final Path file;

    public FileRepository(Path file) { this.file = file; }

    @Override public synchronized void save(T entity) {
        Map<String, T> data = read();
        data.put(entity.id(), entity);
        write(data);
    }

    @Override public synchronized Optional<T> findById(String id) { return Optional.ofNullable(read().get(id)); }

    @Override public synchronized List<T> findAll() { return new ArrayList<>(read().values()); }

    @Override public synchronized void delete(String id) {
        Map<String, T> data = read();
        data.remove(id);
        write(data);
    }

    @SuppressWarnings("unchecked")
    private Map<String, T> read() {
        if (!Files.exists(file)) return new LinkedHashMap<>();
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            return (Map<String, T>) in.readObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private void write(Map<String, T> data) {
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
