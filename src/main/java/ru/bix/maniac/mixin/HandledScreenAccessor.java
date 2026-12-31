package ru.bix.maniac.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
    @Accessor("x")
    int bix$x();

    @Accessor("y")
    int bix$y();

    @Accessor("backgroundWidth")
    int bix$backgroundWidth();

    @Accessor("backgroundHeight")
    int bix$backgroundHeight();
}
