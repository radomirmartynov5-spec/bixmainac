package ru.bix.maniac.mixin;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.bix.maniac.ParticleFilter;

@Mixin(ParticleManager.class)
public abstract class ParticleManagerMixin {
    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true)
    private void bix$hide(ParticleEffect effect, double x, double y, double z,
                          double velocityX, double velocityY, double velocityZ,
                          CallbackInfoReturnable<Particle> cir) {
        if (ParticleFilter.isHidden(effect)) cir.setReturnValue(null);
    }

    /** The totem of undying uses an emitter instead of single particles. */
    @Inject(method = "addEmitter(Lnet/minecraft/entity/Entity;Lnet/minecraft/particle/ParticleEffect;I)V",
            at = @At("HEAD"), cancellable = true)
    private void bix$hideEmitter(Entity entity, ParticleEffect effect, int maxAge, CallbackInfo ci) {
        if (ParticleFilter.isHidden(effect)) ci.cancel();
    }
}
