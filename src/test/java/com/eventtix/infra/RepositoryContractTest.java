package com.eventtix.infra;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.domain.PromoCode;
import com.eventtix.domain.Repository;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Repository (L14): the same rules must hold for every implementation, so one can replace the other. */
class RepositoryContractTest {
    @TempDir Path tmp;

    private static PromoCode promo(String code, int value) { return new PromoCode(code, "PERCENT", value, null, null, 0, null); }

    private void contract(Repository<PromoCode> repo) {
        assertTrue(repo.findAll().isEmpty());
        assertTrue(repo.findById("NOPE").isEmpty());
        repo.save(promo("AAA", 10));
        repo.save(promo("BBB", 20));
        assertEquals(2, repo.findAll().size());
        assertEquals(20, repo.findById("BBB").orElseThrow().value());
        repo.save(promo("BBB", 30));                       // same id replaces
        assertEquals(2, repo.findAll().size());
        assertEquals(30, repo.findById("BBB").orElseThrow().value());
        repo.delete("AAA");
        assertTrue(repo.findById("AAA").isEmpty());
        repo.delete("AAA");                                // deleting something missing is harmless
        assertEquals(1, repo.findAll().size());
    }

    @Test void memoryFollowsTheContract() { contract(new InMemoryRepository<>()); }

    @Test void fileFollowsTheContract() { contract(new FileRepository<>(tmp.resolve("promos.bin"))); }

    @Test void fileDataSurvivesANewInstance() {
        Path file = tmp.resolve("sub").resolve("promos.bin");
        new FileRepository<PromoCode>(file).save(promo("KEEP", 15));
        assertEquals(15, new FileRepository<PromoCode>(file).findById("KEEP").orElseThrow().value());
    }

    @Test void changesToAReadCopyDoNotChangeTheStoredFileUntilSaved() {
        FileRepository<PromoCode> repo = new FileRepository<>(tmp.resolve("p.bin"));
        repo.save(promo("COPY", 10));
        PromoCode copy = repo.findById("COPY").orElseThrow();
        copy.recordUse();
        assertEquals(0, repo.findById("COPY").orElseThrow().usedCount());
        repo.save(copy);
        assertEquals(1, repo.findById("COPY").orElseThrow().usedCount());
    }

    @Test void noTemporaryFileIsLeftBehind() throws Exception {
        FileRepository<PromoCode> repo = new FileRepository<>(tmp.resolve("p.bin"));
        repo.save(promo("TIDY", 10));
        try (var files = java.nio.file.Files.list(tmp)) {
            assertEquals(1, files.count());
        }
    }
}
