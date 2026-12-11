package net.taczer.betterdifficulty.common.treasure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import net.taczer.betterdifficulty.common.api.TreasureBagType;
import org.junit.jupiter.api.Test;

class TreasureBagDropConfigFilesTest {
    @Test
    void createsDefaultFilesAndLoadsAllBags() throws IOException {
        Path root = Files.createTempDirectory("betterdifficulty-bags");
        AtomicInteger warnings = new AtomicInteger();

        TreasureBagDropConfigFiles.LoadResult result = TreasureBagDropConfigFiles.loadAll(root, message -> warnings.incrementAndGet());

        assertEquals(7, result.createdFiles());
        assertEquals(7, result.loadedFiles());
        assertEquals(0, warnings.get());
        for (TreasureBagType bagType : TreasureBagType.values()) {
            assertTrue(Files.exists(root.resolve(bagType.idPath() + ".json")));
            assertTrue(result.bagFiles().containsKey(bagType));
        }
    }

    @Test
    void skipsBrokenBagFileAndKeepsOthers() throws IOException {
        Path root = Files.createTempDirectory("betterdifficulty-bags-broken");
        TreasureBagDropConfigFiles.loadAll(root, ignored -> {});

        Files.writeString(root.resolve("wither.json"), "{ this is invalid json");
        AtomicInteger warnings = new AtomicInteger();

        TreasureBagDropConfigFiles.LoadResult result = TreasureBagDropConfigFiles.loadAll(root, message -> warnings.incrementAndGet());

        assertEquals(0, result.createdFiles());
        assertEquals(6, result.loadedFiles());
        assertFalse(result.bagFiles().containsKey(TreasureBagType.WITHER));
        assertTrue(warnings.get() > 0);
    }
}
