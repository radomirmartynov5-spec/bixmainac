package ru.bix.maniac;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PointedDripstoneBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** PvE: shows how high the fall is and flashes a skull when it is going to hurt badly. */
final class FallWarning {
    private static final double SHOW_FROM = 10;
    private static final double SKULL_FROM = 22;

    /** Ordered by priority when the feet cover several blocks on the same level. */
    private enum Landing { SOFT, SOLID, DRIPSTONE, LAVA }

    private static double peakY = Double.NaN;
    private static double lastY;
    private static int soundCooldown;

    static double height;
    static boolean showNumber;
    static boolean showSkull;
    static boolean intoVoid;

    static void reset() {
        peakY = Double.NaN;
        showNumber = false;
        showSkull = false;
        intoVoid = false;
        soundCooldown = 0;
    }

    static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        double y = player.getY();
        boolean teleported = Math.abs(y - lastY) > 8;
        lastY = y;

        boolean safe = player.isOnGround() || player.isTouchingWater() || player.isInLava() || player.isClimbing()
                || player.isGliding() || player.getAbilities().flying || player.isCreative() || player.isSpectator()
                || player.hasVehicle() || player.hasStatusEffect(StatusEffects.SLOW_FALLING)
                || player.hasStatusEffect(StatusEffects.LEVITATION) || player.getVelocity().y > 0;
        if (safe || teleported) {
            reset();
            peakY = y;
            return;
        }
        if (Double.isNaN(peakY) || y > peakY) peakY = y;
        if (peakY - y < 2) return; // ordinary jumps and steps

        // Look straight down under the feet for the first thing the player would touch.
        World world = client.world;
        Box box = player.getBoundingBox();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        Landing landing = null;
        int ground = 0;
        for (int by = MathHelper.floor(box.minY - 0.01); by >= world.getBottomY() && landing == null; by--) {
            for (int bx = MathHelper.floor(box.minX); bx <= MathHelper.floor(box.maxX - 1.0E-5); bx++) {
                for (int bz = MathHelper.floor(box.minZ); bz <= MathHelper.floor(box.maxZ - 1.0E-5); bz++) {
                    Landing found = classify(world, pos.set(bx, by, bz));
                    if (found != null && (landing == null || found.ordinal() > landing.ordinal())) {
                        landing = found;
                        ground = by + 1;
                    }
                }
            }
        }

        intoVoid = landing == null;
        height = intoVoid ? 0 : peakY - ground;
        boolean hazard = landing == Landing.LAVA || landing == Landing.DRIPSTONE;
        boolean skull = intoVoid
                || (landing != Landing.SOFT && (height > SKULL_FROM || (hazard && height > 3)));
        showNumber = intoVoid || height > SHOW_FROM;
        if (skull && (!showSkull || --soundCooldown <= 0)) {
            Sfx.play("entity.wither_skeleton.ambient", 1f, 1f);
            soundCooldown = 20;
        }
        showSkull = skull;
    }

    private static Landing classify(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getFluidState().isIn(FluidTags.LAVA)) return Landing.LAVA;
        if (state.isOf(Blocks.POINTED_DRIPSTONE)
                && state.get(PointedDripstoneBlock.VERTICAL_DIRECTION) == Direction.UP) return Landing.DRIPSTONE;
        if (state.getFluidState().isIn(FluidTags.WATER) || state.isOf(Blocks.COBWEB)
                || state.isOf(Blocks.POWDER_SNOW) || state.isOf(Blocks.SLIME_BLOCK)) return Landing.SOFT;
        return state.getCollisionShape(world, pos).isEmpty() ? null : Landing.SOLID;
    }
}
