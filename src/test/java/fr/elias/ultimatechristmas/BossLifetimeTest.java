package fr.elias.ultimateChristmas;

import fr.elias.ultimateChristmas.modules.bosses.infra.BossLifetime;
import org.bukkit.configuration.MemoryConfiguration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BossLifetimeTest {
    @Test void defaultsAndExactExpiry() {
        var policy = BossLifetime.read(new MemoryConfiguration());
        assertEquals(900, policy.staySeconds());
        assertEquals(120, policy.minionSeconds());
        long deadline = BossLifetime.deadline(1_000, policy.staySeconds());
        assertFalse(BossLifetime.expired(deadline - 1, deadline));
        assertTrue(BossLifetime.expired(deadline, deadline));
        assertFalse(BossLifetime.expired(Long.MAX_VALUE, BossLifetime.deadline(0, 0)));
    }

    @Test void legacyAndExplicitSettings() {
        var config = new MemoryConfiguration();
        config.set("stayMinutes", 3);
        assertEquals(180, BossLifetime.read(config).staySeconds());
        config.set("despawn.stay-seconds", 20);
        assertEquals(20, BossLifetime.read(config).staySeconds());
        config.set("despawn.enabled", false);
        assertEquals(0, BossLifetime.read(config).staySeconds());
    }

    @Test void encounterWideBudgetNeverExceedsCap() {
        var config = new MemoryConfiguration();
        config.set("minions.max-alive", 8);
        var policy = BossLifetime.read(config);
        assertEquals(3, policy.summonBudget(3, 0));
        assertEquals(1, policy.summonBudget(3, 7));
        assertEquals(0, policy.summonBudget(3, 8));
        assertEquals(0, policy.summonBudget(3, 20));
        config.set("minions.max-alive", 0);
        assertEquals(0, BossLifetime.read(config).summonBudget(3, 0));
    }
}
