package dev.boxadactle.rerollplus.macro;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashSet;

/** Short walking routes to a nearby drop and back, using ordinary player movement and collisions. */
final class PickupWalk extends ClientInput {
    private record Step(BlockPos cell, Vec3 feet, Vec3 firstWaypoint) {}
    private static final int[] STEP_HEIGHTS = {0, 1, -1};
    private final LocalPlayer player;
    private @Nullable Vec3 waypoint;
    private int replan;

    PickupWalk(LocalPlayer player) {
        this.player = player;
    }

    void idle() {
        keyPresses = Input.EMPTY;
        moveVector = Vec2.ZERO;
        waypoint = null;
        replan = 0;
    }

    void toward(Vec3 target, boolean collecting) {
        if (--replan <= 0 || waypoint != null && player.position().closerThan(waypoint, 0.18, 0.55)) {
            waypoint = nextStep(target, collecting);
            replan = 6;
        }
        if (waypoint == null) {
            keyPresses = Input.EMPTY;
            moveVector = Vec2.ZERO;
            return;
        }
        Vec3 delta = waypoint.subtract(player.position());
        double distance = delta.horizontalDistance();
        if (distance > 0.025) player.setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        boolean jump = player.onGround() && (delta.y > 0.55 || player.horizontalCollision);
        keyPresses = new Input(distance > 0.025, false, false, false, jump, false, false);
        moveVector = new Vec2(0, (float) Math.min(1, distance * 3));
    }

    private @Nullable Vec3 nextStep(Vec3 target, boolean collecting) {
        BlockPos start = player.blockPosition();
        BlockPos goal = BlockPos.containing(target);
        if (start.equals(goal)) return target;
        var queue = new ArrayDeque<Step>();
        var visited = new HashSet<BlockPos>();
        queue.add(new Step(start, player.position(), player.position()));
        visited.add(start);
        while (!queue.isEmpty()) {
            var current = queue.remove();
            for (var direction : Direction.Plane.HORIZONTAL) {
                var adjacent = current.cell.relative(direction);
                if (Math.abs(adjacent.getX() - start.getX()) > 10 || Math.abs(adjacent.getZ() - start.getZ()) > 10) continue;
                for (int dy : STEP_HEIGHTS) {
                    var cell = adjacent.above(dy);
                    if (Math.abs(cell.getY() - start.getY()) > 3 || visited.contains(cell)) continue;
                    Vec3 feet = standingPosition(cell);
                    if (feet == null || Math.abs(feet.y - current.feet.y) > 1.05) continue;
                    Vec3 step = current.cell.equals(start) ? feet : current.firstWaypoint;
                    // Drops inside a stall can often be picked up from an adjacent walkable cell.
                    if (cell.equals(goal) || collecting && feet.closerThan(target, 1, 0.5)) return step;
                    visited.add(cell);
                    queue.add(new Step(cell, feet, step));
                    break;
                }
            }
        }
        return null;
    }

    private @Nullable Vec3 standingPosition(BlockPos cell) {
        var level = player.level();
        // A slab or a path can put the player's feet inside the block containing its surface.
        var shape = level.getBlockState(cell).getCollisionShape(level, cell);
        double y = cell.getY();
        if (!shape.isEmpty()) {
            double top = shape.max(Direction.Axis.Y);
            if (top >= 1) return null;
            y += top;
        }
        var feet = new Vec3(cell.getX() + 0.5, y, cell.getZ() + 0.5);
        AABB body = player.getBoundingBox().move(feet.subtract(player.position())).deflate(0.001);
        return level.noCollision(player, body) && !level.noCollision(player, body.move(0, -0.06, 0)) ? feet : null;
    }
}
