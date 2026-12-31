package ru.bix.maniac.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.bix.maniac.ParticleFilter;

/** Marks the moment an entity spawns its potion swirls, so they can be hidden. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "tickStatusEffects", at = @At("HEAD"))
    private void bix$swirlsStart(CallbackInfo ci) {
        // In singleplayer the server thread runs this too; only the client spawns particles.
        if (MinecraftClient.getInstance().isOnThread()) ParticleFilter.insideSwirls = true;
    }

    @Inject(method = "tickStatusEffects", at = @At("RETURN"))
    private void bix$swirlsEnd(CallbackInfo ci) {
        if (MinecraftClient.getInstance().isOnThread()) ParticleFilter.insideSwirls = false;
    }
}
