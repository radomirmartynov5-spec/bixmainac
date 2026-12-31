package ru.bix.maniac.mixin;

import net.minecraft.client.sound.MusicTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.bix.maniac.Music;

@Mixin(MusicTracker.class)
public abstract class MusicTrackerMixin {
    /** No vanilla background music on top of the combat soundtrack. */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void bix$quiet(CallbackInfo ci) {
        if (Music.isPlaying()) ci.cancel();
    }
}
