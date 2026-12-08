package com.chronoclock;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Passive: if you would die with the clock in your inventory, return at full HP with Resistance. */
public final class SecondChance {
    private static final long COOLDOWN_TICKS = 20L * 60 * 10; // 10 minutes
    private static final int RESISTANCE_TICKS = 20 * 60;      // 60 seconds
    private static final int RESISTANCE_AMPLIFIER = 2;        // 0 = I, 1 = II, 2 = III ...

    private static final Map<UUID, Long> READY_AT = new HashMap<>();

    private SecondChance() {}

    private static boolean hasClock(ServerPlayer player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ChronoClockMod.CHRONO_CLOCK)) return true;
        }
        return false;
    }

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer player)) return true;
            if (!(player.level() instanceof ServerLevel level)) return true;
            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true; // void, /kill
            if (!hasClock(player)) return true;

            long now = level.getGameTime();
            if (now < READY_AT.getOrDefault(player.getUUID(), 0L)) return true;
            READY_AT.put(player.getUUID(), now + COOLDOWN_TICKS);

            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            player.clearFire();
            player.resetFallDistance();
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, RESISTANCE_TICKS, RESISTANCE_AMPLIFIER));

            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY(1.0), player.getZ(),
                    60, 0.5, 0.9, 0.5, 0.4);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY(1.0), player.getZ(),
                    40, 0.4, 0.8, 0.4, 0.1);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.8f);
            return false; // cancel death
        });
    }
}
