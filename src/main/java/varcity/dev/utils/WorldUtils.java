package varcity.dev.utils;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class WorldUtils {
    
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    
    /**
     * Get all players in a radius around the player
     */
    public static List<PlayerEntity> getPlayersInRadius(double radius) {
        if (mc.world == null || mc.player == null) return new ArrayList<>();
        
        return mc.world.getOtherEntities(mc.player, 
            Box.of(mc.player.getPos(), radius * 2, radius * 2, radius * 2))
            .stream()
            .filter(entity -> entity instanceof PlayerEntity)
            .filter(entity -> entity != mc.player)
            .filter(entity -> entity.isAlive())
            .map(entity -> (PlayerEntity) entity)
            .filter(entity -> getDistanceToEntity(entity) <= radius)
            .collect(Collectors.toList());
    }
    
    /**
     * Get all entities in a radius around the player
     */
    public static List<Entity> getEntitiesInRadius(double radius) {
        if (mc.world == null || mc.player == null) return new ArrayList<>();
        
        return mc.world.getOtherEntities(mc.player, 
            Box.of(mc.player.getPos(), radius * 2, radius * 2, radius * 2))
            .stream()
            .filter(entity -> entity != mc.player)
            .filter(entity -> entity.isAlive())
            .filter(entity -> getDistanceToEntity(entity) <= radius)
            .collect(Collectors.toList());
    }
    
    /**
     * Check if a block is visible (can see through it)
     */
    public static boolean canSeeBlock(BlockPos pos) {
        if (mc.world == null || mc.player == null) return false;
        
        Vec3d playerPos = mc.player.getEyePos();
        Vec3d blockPos = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        
        return mc.world.raycast(
            new net.minecraft.world.RaycastContext(
                playerPos,
                blockPos,
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                net.minecraft.world.RaycastContext.FluidHandling.NONE,
                mc.player
            )
        ).getType() == net.minecraft.util.hit.HitResult.Type.MISS;
    }
    
    /**
     * Check if a block is solid
     */
    public static boolean isBlockSolid(BlockPos pos) {
        if (mc.world == null) return false;
        return mc.world.getBlockState(pos).isSolidBlock(mc.world, pos);
    }
    
    /**
     * Check if player is in a hole (surrounded by solid blocks)
     */
    public static boolean isInHole() {
        if (mc.player == null) return false;
        
        BlockPos playerPos = mc.player.getBlockPos();
        
        // Check if surrounded by solid blocks
        return isBlockSolid(playerPos.north()) &&
               isBlockSolid(playerPos.south()) &&
               isBlockSolid(playerPos.east()) &&
               isBlockSolid(playerPos.west()) &&
               isBlockSolid(playerPos.down());
    }
    
    /**
     * Check if player is in a 1x1 hole
     */
    public static boolean isIn1x1Hole() {
        if (mc.player == null) return false;
        
        BlockPos playerPos = mc.player.getBlockPos();
        
        // Check if surrounded by solid blocks on all sides
        return isBlockSolid(playerPos.north()) &&
               isBlockSolid(playerPos.south()) &&
               isBlockSolid(playerPos.east()) &&
               isBlockSolid(playerPos.west()) &&
               isBlockSolid(playerPos.down()) &&
               !isBlockSolid(playerPos.up());
    }
    
    /**
     * Check if player is in a 2x1 hole
     */
    public static boolean isIn2x1Hole() {
        if (mc.player == null) return false;
        
        BlockPos playerPos = mc.player.getBlockPos();
        
        // Check for 2x1 hole patterns
        boolean northSouth = isBlockSolid(playerPos.north()) && isBlockSolid(playerPos.south()) &&
                           !isBlockSolid(playerPos.east()) && !isBlockSolid(playerPos.west());
        
        boolean eastWest = isBlockSolid(playerPos.east()) && isBlockSolid(playerPos.west()) &&
                          !isBlockSolid(playerPos.north()) && !isBlockSolid(playerPos.south());
        
        return (northSouth || eastWest) && isBlockSolid(playerPos.down()) && !isBlockSolid(playerPos.up());
    }
    
    /**
     * Get the distance between player and entity
     */
    public static double getDistanceToEntity(Entity entity) {
        if (mc.player == null || entity == null) return Double.MAX_VALUE;
        return mc.player.getPos().distanceTo(entity.getPos());
    }
    
    /**
     * Check if an entity is behind a wall
     */
    public static boolean isEntityBehindWall(Entity entity) {
        if (mc.world == null || mc.player == null || entity == null) return false;
        
        Vec3d playerPos = mc.player.getEyePos();
        Vec3d entityPos = entity.getBoundingBox().getCenter();
        
        return mc.world.raycast(
            new net.minecraft.world.RaycastContext(
                playerPos,
                entityPos,
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                net.minecraft.world.RaycastContext.FluidHandling.NONE,
                mc.player
            )
        ).getType() != net.minecraft.util.hit.HitResult.Type.MISS;
    }
    
    /**
     * Get the closest player to the player
     */
    public static PlayerEntity getClosestPlayer(double maxDistance) {
        List<PlayerEntity> players = getPlayersInRadius(maxDistance);
        if (players.isEmpty()) return null;
        
        return players.stream()
            .min((p1, p2) -> Double.compare(getDistanceToEntity(p1), getDistanceToEntity(p2)))
            .orElse(null);
    }
    
    /**
     * Check if a position is safe to place blocks
     */
    public static boolean isPositionSafe(BlockPos pos) {
        if (mc.world == null) return false;
        
        // Check if the position is air and has solid blocks below
        return mc.world.getBlockState(pos).isAir() && 
               isBlockSolid(pos.down()) &&
               !isBlockSolid(pos.up());
    }
    
    /**
     * Get the height of the highest block at a position
     */
    public static int getHighestBlockY(int x, int z) {
        if (mc.world == null) return 0;
        
        for (int y = mc.world.getHeight() - 1; y >= 0; y--) {
            if (isBlockSolid(new BlockPos(x, y, z))) {
                return y;
            }
        }
        return 0;
    }
} 