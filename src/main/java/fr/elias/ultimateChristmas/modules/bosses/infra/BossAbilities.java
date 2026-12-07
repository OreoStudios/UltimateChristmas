package fr.elias.ultimateChristmas.modules.bosses.infra;

import fr.elias.ultimateChristmas.core.effect.Fx;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The boss abilities, kept deliberately simple and safe.
 *
 * <p>Every ability only affects players within a bounded radius and never
 * modifies the world, so an ability can misfire at worst by doing nothing. Each
 * is a static method taking the boss entity, so abilities hold no state and the
 * fight loop just picks one by name.
 */
public final class BossAbilities {

    private static final double RANGE = 14.0;

    private BossAbilities() {
    }

    /** Keeps legacy ability names on the same animation mapping as modern names. */
    public static String canonicalName(String ability) {
        return switch (ability.toLowerCase(java.util.Locale.ROOT)) {
            case "roar_knockback" -> "roar";
            case "snowstorm_slow" -> "frost";
            case "shadow_dash" -> "leap";
            case "summon_minions" -> "summon";
            default -> ability.toLowerCase(java.util.Locale.ROOT);
        };
    }

    /** Runs the named ability, ignoring an unknown name. */
    public static void run(String ability, Mob boss, int summonCount,
                           java.util.function.Consumer<org.bukkit.entity.Zombie> configureMinion) {
        switch (canonicalName(ability)) {
            case "roar" -> roar(boss);
            case "frost" -> frost(boss);
            case "leap" -> leap(boss);
            case "summon" -> summon(boss, summonCount, configureMinion);
            default -> {
                // Unknown ability name: do nothing rather than fail the loop.
            }
        }
    }


    /** Each special has a bounded footprint, a fixed impact time and damage relative to
     * the configured attack-damage attribute. Width is a cosine for cones, half-width for lines.
     * Cast effects are independent of whether the optional display rig is installed. */
    public enum SpecialAttack {
        CLAW_SWIPE(BossAttackGeometry.Shape.CONE, 5, .45, 1.10, 10),
        CHAIN_PULL(BossAttackGeometry.Shape.CONE, 10, .80, .65, 14),
        GROUND_SLAM(BossAttackGeometry.Shape.RADIUS, 6, 0, 1.25, 14),
        HORN_CHARGE(BossAttackGeometry.Shape.LINE, 9, 1.7, 1.35, 12),
        ICE_SLASH(BossAttackGeometry.Shape.CONE, 6, .35, 1.10, 12),
        ICE_LANCE(BossAttackGeometry.Shape.LINE, 12, 1.25, 1.20, 14),
        GLACIAL_BURST(BossAttackGeometry.Shape.RADIUS, 7, 0, .85, 16),
        FROZEN_PRISON(BossAttackGeometry.Shape.TARGET_ZONE, 2.5, 0, .55, 18);

        final BossAttackGeometry.Shape shape;
        final double range, width, multiplier;
        final int windup;
        SpecialAttack(BossAttackGeometry.Shape shape, double range, double width, double multiplier, int windup) {
            this.shape = shape;
            this.range = range;
            this.width = width;
            this.multiplier = multiplier;
            this.windup = windup;
        }
    }

    /** Snapshot the footprint so dodging the visible warning is meaningful. */
    public record SpecialCast(SpecialAttack attack, Location origin, Location centre,
                              double forwardX, double forwardZ) {
        public int windupTicks() { return attack.windup; }
    }

    private static SpecialAttack special(String name) {
        try {
            return SpecialAttack.valueOf(canonicalName(name).toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public static boolean isSpecial(String name) { return special(name) != null; }

    /** Pick a footprint only when a valid player is already in reach. */
    public static SpecialCast prepareSpecial(String name, Mob boss) {
        SpecialAttack attack = special(name);
        if (attack == null) return null;
        Location origin = boss.getLocation();
        Location centre = origin.clone();
        double yaw = Math.toRadians(boss.getBodyYaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        var candidates = nearbyPlayers(boss).stream()
                .filter(p -> p.isValid() && !p.isDead() && boss.hasLineOfSight(p)).toList();
        if (attack.shape == BossAttackGeometry.Shape.TARGET_ZONE) {
            Player target = candidates.stream()
                    .filter(p -> p.getLocation().distanceSquared(origin) <= 144)
                    .min(java.util.Comparator.comparingDouble(p -> p.getLocation().distanceSquared(origin)))
                    .orElse(null);
            if (target == null) return null;
            centre = target.getLocation().clone();
        } else if (candidates.stream().noneMatch(p -> {
            Location at = p.getLocation();
            return BossAttackGeometry.contains(attack.shape, at.getX() - origin.getX(),
                    at.getY() - origin.getY(), at.getZ() - origin.getZ(), fx, fz, attack.range, attack.width);
        })) {
            return null;
        }
        return new SpecialCast(attack, origin, centre, fx, fz);
    }

    /** Mark the same area later used for damage; no block or terrain changes. */
    public static void telegraph(SpecialCast cast) {
        SpecialAttack a = cast.attack();
        Location centre = cast.centre();
        Particle particle = a.name().startsWith("ICE_") || a == SpecialAttack.GLACIAL_BURST
                || a == SpecialAttack.FROZEN_PRISON ? Particle.SNOWFLAKE : Particle.FLAME;
        Fx.sound(centre, Sound.BLOCK_NOTE_BLOCK_BASS, 1f, .7f);
        if (a.shape == BossAttackGeometry.Shape.RADIUS || a.shape == BossAttackGeometry.Shape.TARGET_ZONE) {
            Fx.ring(centre, particle, a.range, 32);
            return;
        }
        double angle = a.shape == BossAttackGeometry.Shape.CONE ? Math.acos(a.width) : 0;
        for (int i = 1; i <= 12; i++) {
            double distance = a.range * i / 12;
            double longitudinal = a.shape == BossAttackGeometry.Shape.CONE ? distance * Math.cos(angle) : distance;
            double lateral = a.shape == BossAttackGeometry.Shape.CONE ? distance * Math.sin(angle) : a.width;
            for (int sign : new int[]{-1, 1}) {
                Location point = centre.clone().add(cast.forwardX() * longitudinal + sign * cast.forwardZ() * lateral,
                        .2, cast.forwardZ() * longitudinal - sign * cast.forwardX() * lateral);
                Fx.burst(point, particle, 1, 0);
            }
        }
        if (a.shape == BossAttackGeometry.Shape.CONE) {
            for (int i = 0; i <= 12; i++) {
                double theta = -angle + 2 * angle * i / 12;
                Fx.burst(centre.clone().add(a.range * (cast.forwardX() * Math.cos(theta) + cast.forwardZ() * Math.sin(theta)),
                        .2, a.range * (cast.forwardZ() * Math.cos(theta) - cast.forwardX() * Math.sin(theta))), particle, 1, 0);
            }
        }
    }

    /** Resolve once at the animation impact. Creative/spectator players, walls, and
     * players who left the marked footprint are excluded. */
    public static void impactSpecial(SpecialCast cast, Mob boss, double configuredDamage) {
        Location centre = cast.centre();
        SpecialAttack a = cast.attack();
        if (!boss.getWorld().equals(cast.origin().getWorld())
                || boss.getLocation().distanceSquared(cast.origin()) > 25) return;
        boolean icy = a.name().startsWith("ICE_") || a == SpecialAttack.GLACIAL_BURST
                || a == SpecialAttack.FROZEN_PRISON;
        Particle particle = icy ? Particle.SNOWFLAKE : Particle.SWEEP_ATTACK;
        Fx.sound(centre, icy ? Sound.BLOCK_GLASS_BREAK : Sound.ENTITY_RAVAGER_ROAR, 1f, .85f);
        Fx.burst(centre.clone().add(0, 1, 0), particle, 20, .8);
        if (a == SpecialAttack.HORN_CHARGE) {
            boss.setVelocity(new Vector(cast.forwardX() * 1.1, .2, cast.forwardZ() * 1.1));
        }
        if (a.shape == BossAttackGeometry.Shape.RADIUS || a.shape == BossAttackGeometry.Shape.TARGET_ZONE) {
            Fx.ring(centre, particle, a.range, 24);
        }
        for (Entity entity : boss.getWorld().getNearbyEntities(centre, a.range + 2, 3, a.range + 2)) {
            if (!(entity instanceof Player player) || !player.isValid() || player.isDead()
                    || isInvulnerable(player) || !boss.hasLineOfSight(player)) continue;
            Location at = player.getLocation();
            if (!BossAttackGeometry.contains(a.shape, at.getX() - centre.getX(), at.getY() - centre.getY(),
                    at.getZ() - centre.getZ(), cast.forwardX(), cast.forwardZ(), a.range, a.width)) continue;
            player.damage(Math.max(0, configuredDamage) * a.multiplier, boss);
            if (player.isDead()) continue;
            Fx.burst(at.clone().add(0, 1, 0), particle, 12, .4);
            Vector horizontal = at.toVector().subtract(cast.origin().toVector()).setY(0);
            if (horizontal.lengthSquared() < .001) horizontal = new Vector(cast.forwardX(), 0, cast.forwardZ());
            switch (a) {
                case CLAW_SWIPE, ICE_SLASH -> player.setVelocity(horizontal.normalize().multiply(.7).setY(.22));
                case CHAIN_PULL -> {
                    player.setVelocity(horizontal.normalize().multiply(-1.05).setY(.25));
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 1));
                }
                case GROUND_SLAM -> player.setVelocity(horizontal.normalize().multiply(1.05).setY(.65));
                case HORN_CHARGE -> player.setVelocity(new Vector(cast.forwardX() * 1.15, .45, cast.forwardZ() * 1.15));
                case ICE_LANCE -> player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 70, 2));
                case GLACIAL_BURST -> {
                    player.setVelocity(horizontal.normalize().multiply(.6).setY(.35));
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 1));
                }
                case FROZEN_PRISON -> {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 80, 5));
                    player.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 80, 1));
                }
            }
        }
    }

    /** Knocks nearby players back and deals a little damage. */
    private static void roar(Mob boss) {
        Location centre = boss.getLocation();
        Fx.ring(centre.clone().add(0, 1, 0), Particle.SWEEP_ATTACK, 3.0, 20);
        Fx.sound(centre, Sound.ENTITY_RAVAGER_ROAR, 1.0f, 0.8f);
        for (Player player : nearbyPlayers(boss)) {
            Vector push = player.getLocation().toVector()
                    .subtract(centre.toVector());
            if (push.lengthSquared() < 0.01) {
                push = new Vector(0, 1, 0);
            }
            player.setVelocity(player.getVelocity()
                    .add(push.normalize().multiply(1.2).setY(0.5)));
            player.damage(4.0, boss);
        }
    }

    /** Chills nearby players with slowness and mining fatigue. */
    private static void frost(Mob boss) {
        Fx.snowfall(boss.getLocation().add(0, 3, 0), RANGE, 40);
        Fx.sound(boss.getLocation(), Sound.BLOCK_GLASS_BREAK, 1.0f, 0.7f);
        for (Player player : nearbyPlayers(boss)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 120, 1));
            player.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 120, 0));
            Fx.burst(player.getLocation().add(0, 1, 0), Particle.SNOWFLAKE, 15, 0.4);
        }
    }

    /** Leaps toward a random nearby player. */
    private static void leap(Mob boss) {
        List<Player> players = nearbyPlayers(boss);
        if (players.isEmpty()) {
            return;
        }
        Player target = players.get(ThreadLocalRandom.current().nextInt(players.size()));
        Vector toTarget = target.getLocation().toVector()
                .subtract(boss.getLocation().toVector());
        if (toTarget.lengthSquared() < 0.01) {
            return;
        }
        boss.setVelocity(toTarget.normalize().multiply(1.4).setY(0.5));
        Fx.sound(boss.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1.0f, 1.2f);
        Fx.burst(boss.getLocation(), Particle.LARGE_SMOKE, 20, 0.5);
    }

    /** Summons a couple of minions to back the boss up. */
    private static void summon(Mob boss, int requested,
                               java.util.function.Consumer<org.bukkit.entity.Zombie> configureMinion) {
        if (boss.getWorld() == null) {
            return;
        }
        // The module supplies the remaining encounter-wide budget.
        int count = Math.max(0, requested);
        if (count == 0) return;
        for (int index = 0; index < count; index++) {
            Location spot = boss.getLocation().clone().add(
                    ThreadLocalRandom.current().nextDouble(-3, 3), 0,
                    ThreadLocalRandom.current().nextDouble(-3, 3));
            var spawned = boss.getWorld().spawn(spot, org.bukkit.entity.Zombie.class, minion -> {
                minion.getPersistentDataContainer().set(
                        fr.elias.ultimateChristmas.core.item.Keys.bossMinionOwner(),
                        org.bukkit.persistence.PersistentDataType.STRING, boss.getUniqueId().toString());
                // Summons belong to this live encounter and must not survive unloading.
                minion.setPersistent(false);
                minion.setRemoveWhenFarAway(true);
                var reinforcement = minion.getAttribute(org.bukkit.attribute.Attribute.SPAWN_REINFORCEMENTS);
                if (reinforcement != null) reinforcement.setBaseValue(0);
                minion.setAdult();
                minion.setShouldBurnInDay(false);
                minion.setCanPickupItems(false);
            });
            // The entity now exists, so its display rig can be attached safely.
            configureMinion.accept(spawned);
        }
        Fx.ring(boss.getLocation(), Particle.WITCH, 2.0, 16);
    }

    private static List<Player> nearbyPlayers(Mob boss) {
        List<Player> players = new java.util.ArrayList<>();
        for (Entity entity : boss.getNearbyEntities(RANGE, RANGE, RANGE)) {
            if (entity instanceof Player player && !isInvulnerable(player)) {
                players.add(player);
            }
        }
        return players;
    }

    private static boolean isInvulnerable(LivingEntity entity) {
        return entity instanceof Player player
                && (player.getGameMode() == org.bukkit.GameMode.CREATIVE
                    || player.getGameMode() == org.bukkit.GameMode.SPECTATOR);
    }
}
