package ru.bix.maniac.mixin;

import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.bix.maniac.SuperTool;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    /** In first person the super tool looks like a bare hand. */
    @ModifyVariable(method = "updateHeldItems", at = @At("STORE"), ordinal = 0, require = 0)
    private ItemStack bix$bareHand(ItemStack mainHand) {
        return SuperTool.isHolding() ? ItemStack.EMPTY : mainHand;
    }
}
