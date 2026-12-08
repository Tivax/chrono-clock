package com.chronoclock;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Right-click ability: a dark zone where everyone except the caster is slowed for 10 seconds.
 * This is an effect-based slow (not a true tick-rate change): movement, attack speed and
 * projectiles are all dragged down.
 */
public final class TimeDilation {
    private static final double RADIUS = 15.0;
    private static final int DURATION_TICKS = 20 * 10;
    private static final int SLOWNESS_AMPLIFIER = 4;        // Slowness V
    private static final int FATIGUE_AMPLIFIER = 3;         // Mining Fatigue IV (slower attacks)
    private static final double PROJECTILE_DRAG = 0.5;      // projectile speed multiplier per tick

    private record Zone(ResourceKey<Level> dimension, double x, double y, double z, UUID owner, long endTick) {}

    private static final List<Zone> ZONES = new ArrayList<>();
    private static long ticks = 0;

    private TimeDilation() {}

    public static void start(ServerLevel level, ServerPlayer caster) {
        ZONES.add(new Zone(level.dimension(), caster.getX(), caster.getY(), caster.getZ(),
                caster.getUUID(), ticks + DURATION_TICKS));
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 2.0f, 0.5f);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ticks++;
            Iterator<Zone> it = ZONES.iterator();
            while (it.hasNext()) {
                Zone zone = it.next();
                ServerLevel level = server.getLevel(zone.dimension());
                if (level == null) { it.remove(); continue; }
                if (ticks >= zone.endTick()) {
                    level.playSound(null, zone.x(), zone.y(), zone.z(),
                            SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0f, 0.5f);
                    it.remove();
                    continue;
                }
                tickZone(level, zone);
            }
        });
    }

    private static void tickZone(ServerLevel level, Zone zone) {
        double r2 = RADIUS * RADIUS;
        AABB box = new AABB(zone.x() - RADIUS, zone.y() - RADIUS, zone.z() - RADIUS,
                zone.x() + RADIUS, zone.y() + RADIUS, zone.z() + RADIUS);

        // Everyone except the caster: slowed (refreshed every 5 ticks)
        if (ticks % 5 == 0) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                    x -> x.isAlive() && !x.getUUID().equals(zone.owner())
                            && x.distanceToSqr(zone.x(), zone.y(), zone.z()) <= r2)) {
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, SLOWNESS_AMPLIFIER));
                e.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 20, FATIGUE_AMPLIFIER));
                if (e instanceof ServerPlayer) {
                    e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0)); // the "black" feel
                }
            }
        }

        // Projectiles (except the caster's own) crawl
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box,
                x -> (x.getOwner() == null || !x.getOwner().getUUID().equals(zone.owner()))
                        && x.distanceToSqr(zone.x(), zone.y(), zone.z()) <= r2)) {
            p.setDeltaMovement(p.getDeltaMovement().scale(PROJECTILE_DRAG));
        }

        // Black dome: ink particles on the sphere surface
        if (ticks % 2 == 0) {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            for (int i = 0; i < 70; i++) {
                double zc = rnd.nextDouble() * 2 - 1;
                double theta = rnd.nextDouble() * Math.PI * 2;
                double s = Math.sqrt(1 - zc * zc);
                level.sendParticles(ParticleTypes.SQUID_INK,
                        zone.x() + RADIUS * s * Math.cos(theta),
                        zone.y() + RADIUS * zc,
                        zone.z() + RADIUS * s * Math.sin(theta),
                        1, 0, 0, 0, 0);
            }
        }
    }
}
