package ru.bix.maniac;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Hides potion and totem particles. Lingering potion clouds stay visible on purpose. */
public final class ParticleFilter {
    /** Set while an entity spawns its effect swirls (client thread only). */
    public static boolean insideSwirls;

    public static boolean isHidden(ParticleEffect effect) {
        if (!Config.get().hideParticles) return false;
        if (insideSwirls) return true;
        Identifier id = Registries.PARTICLE_TYPE.getId(effect.getType());
        if (id == null) return false;
        return switch (id.getPath()) {
            case "effect", "instant_effect", "totem_of_undying" -> true;
            default -> false;
        };
    }
}
