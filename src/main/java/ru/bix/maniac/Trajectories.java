package ru.bix.maniac;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** White lines for our ender pearls, red for the opponents', only in combat. */
final class Trajectories {
    private static final int OWN = 0xFFFFFFFF;
    private static final int ENEMY = 0xFFFF2020;
    /** Lines stay this long after the pearl lands. */
    private static final long KEEP_MS = 3000;

    private static final class Track {
        final boolean own;
        final List<Vec3d> flown = new ArrayList<>();
        List<Vec3d> ahead = new ArrayList<>();
        long seen;

        Track(boolean own) {
            this.own = own;
        }
    }

    private static final Map<Integer, Track> TRACKS = new HashMap<>();

    static void tick(MinecraftClient client) {
        if (!Combat.isActive() || !Config.get().pearlTrajectories) {
            TRACKS.clear();
            return;
        }
        long now = System.currentTimeMillis();
        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof EnderPearlEntity pearl)) continue;
            Entity owner = pearl.getOwner();
            boolean own = owner == client.player;
            if (!own && !Combat.isOpponent(owner)) continue;
            Track track = TRACKS.computeIfAbsent(pearl.getId(), id -> new Track(own));
            track.flown.add(pearl.getEntityPos());
            track.ahead = predict(client.world, pearl);
            track.seen = now;
        }
        TRACKS.values().removeIf(track -> now - track.seen > KEEP_MS);
    }

    /** Same steps as vanilla thrown items: gravity, drag, move. */
    private static List<Vec3d> predict(World world, EnderPearlEntity pearl) {
        List<Vec3d> points = new ArrayList<>();
        Vec3d position = pearl.getEntityPos();
        Vec3d velocity = pearl.getVelocity();
        double drag = pearl.isTouchingWater() ? 0.8 : 0.99;
        points.add(position);
        for (int step = 0; step < 200 && position.y > world.getBottomY(); step++) {
            velocity = velocity.add(0, -0.03, 0).multiply(drag);
            Vec3d next = position.add(velocity);
            BlockHitResult hit = world.raycast(new RaycastContext(position, next,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, pearl));
            if (hit.getType() != HitResult.Type.MISS) {
                points.add(hit.getPos());
                break;
            }
            points.add(next);
            position = next;
        }
        return points;
    }

    /** Runs every frame inside Fabric's debug render event, where gizmos can be drawn. */
    static void render() {
        for (Track track : TRACKS.values()) {
            int color = track.own ? OWN : ENEMY;
            line(track.flown, color, 2f);
            line(track.ahead, color, 3f);
            if (!track.ahead.isEmpty()) GizmoDrawing.point(track.ahead.getLast(), color, 10f);
        }
    }

    private static void line(List<Vec3d> points, int color, float width) {
        for (int i = 1; i < points.size(); i++) {
            GizmoDrawing.line(points.get(i - 1), points.get(i), color, width);
        }
    }

    static void clear() {
        TRACKS.clear();
    }
}
