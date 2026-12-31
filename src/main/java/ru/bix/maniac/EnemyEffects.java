package ru.bix.maniac;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.TintedParticleEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import ru.bix.maniac.mixin.LivingEntityAccessor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The server does not tell a client which effects another player has. It only sends the
 * particles around that player, so each particle colour is matched back to its effect.
 */
final class EnemyEffects {
    private static Map<Object, RegistryEntry<StatusEffect>> byParticle;

    static List<RegistryEntry<StatusEffect>> of(LivingEntity entity) {
        if (byParticle == null) {
            byParticle = new HashMap<>();
            Registries.STATUS_EFFECT.streamEntries().forEach(entry -> byParticle.putIfAbsent(
                    key(entry.value().createParticle(new StatusEffectInstance(entry))), entry));
        }
        List<RegistryEntry<StatusEffect>> found = new ArrayList<>();
        for (ParticleEffect particle : entity.getDataTracker().get(LivingEntityAccessor.bix$potionSwirls())) {
            RegistryEntry<StatusEffect> effect = byParticle.get(key(particle));
            if (effect != null && !found.contains(effect)) found.add(effect);
        }
        return found;
    }

    private static Object key(ParticleEffect particle) {
        if (particle instanceof TintedParticleEffect tinted) {
            return (Math.round(tinted.getRed() * 255) << 16)
                    | (Math.round(tinted.getGreen() * 255) << 8)
                    | Math.round(tinted.getBlue() * 255);
        }
        return particle.getType();
    }
}
