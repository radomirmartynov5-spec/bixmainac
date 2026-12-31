package ru.bix.maniac;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

final class Sfx {
    static void play(String vanillaSound, float pitch, float volume) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(
                SoundEvent.of(Identifier.of("minecraft", vanillaSound)), pitch, volume));
    }
}
