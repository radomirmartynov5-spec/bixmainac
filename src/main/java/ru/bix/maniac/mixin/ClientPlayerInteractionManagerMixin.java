package ru.bix.maniac.mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.bix.maniac.SuperTool;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
    @Shadow
    private void syncSelectedSlot() {
        throw new AssertionError();
    }

    @Inject(method = "attackBlock", at = @At("HEAD"))
    private void bix$bestToolOnAttack(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (SuperTool.pickBest(pos)) syncSelectedSlot();
    }

    @Inject(method = "updateBlockBreakingProgress", at = @At("HEAD"))
    private void bix$bestToolWhileMining(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (SuperTool.pickBest(pos)) syncSelectedSlot();
    }
}
