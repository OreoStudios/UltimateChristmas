package fr.elias.ultimateChristmas.modules.bosses.infra;

import org.bukkit.configuration.ConfigurationSection;

/** Per-encounter lifetime and summon budget, independent of spawn cooldowns. */
public record BossLifetime(long staySeconds, int maxMinions, long minionSeconds,
                           boolean announce) {
    public static BossLifetime read(ConfigurationSection section) {
        long legacyMinutes = section.getLong("stay-minutes",
                section.getLong("stayMinutes", section.getLong("auto-spawn.stay-minutes",
                        section.getLong("auto-spawn.stayMinutes", 15))));
        long minutes = section.getLong("despawn.stay-minutes", legacyMinutes);
        long seconds = section.getLong("despawn.stay-seconds", minutes > 0
                ? Math.min(minutes, Integer.MAX_VALUE) * 60L : 0L);
        if (!section.getBoolean("despawn.enabled", true)) seconds = 0;
        return new BossLifetime(Math.max(0, Math.min(seconds, Integer.MAX_VALUE)),
                Math.max(0, section.getInt("minions.max-alive", 8)),
                Math.max(0, section.getLong("minions.despawn-after-seconds", 120)),
                section.getBoolean("despawn.announce", true));
    }

    public static long deadline(long now, long seconds) {
        if (seconds <= 0) return Long.MAX_VALUE;
        return now + Math.min(seconds, Integer.MAX_VALUE) * 1_000L;
    }

    public static boolean expired(long now, long deadline) {
        return deadline != Long.MAX_VALUE && now >= deadline;
    }

    public int summonBudget(int requested, long existing) {
        return (int) Math.min(Math.max(0, requested), Math.max(0L, maxMinions - existing));
    }
}
