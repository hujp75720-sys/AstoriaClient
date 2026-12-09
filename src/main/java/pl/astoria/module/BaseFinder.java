package pl.astoria.module;

import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.WorldChunk;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BaseFinder extends Module {

    public static class DetectedChunk {
        public final ChunkPos pos;
        public final int points;
        public final int highlightY;

        public DetectedChunk(ChunkPos pos, int points, int highlightY) {
            this.pos = pos;
            this.points = points;
            this.highlightY = highlightY;
        }
    }

    public static final Map<Long, DetectedChunk> DETECTED = new ConcurrentHashMap<>();
    private int tickCounter = 0;

    public BaseFinder() {
        super("BaseFinder", "Wykrywa slady graczy w chunkach (deepslate, szyby, skrzynie)", "Render");
        nums.put("ZasiegChunkow", 5.0);
        nums.put("ProgPunktow", 8.0);
    }

    @Override
    public void onDisable() {
        DETECTED.clear();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;

        // Skanujemy co 20 ticków (1 raz na sekundę), żeby nie lagować FPS
        tickCounter++;
        if (tickCounter < 20) return;
        tickCounter = 0;

        int radius = (int) num("ZasiegChunkow");
        int minPoints = (int) num("ProgPunktow");
        ChunkPos center = mc.player.getChunkPos();

        DETECTED.keySet().removeIf(key -> {
            ChunkPos cp = new ChunkPos(key);
            return Math.abs(cp.x - center.x) > radius + 1 || Math.abs(cp.z - center.z) > radius + 1;
        });

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int cx = center.x + dx;
                int cz = center.z + dz;
                if (!mc.world.isChunkLoaded(cx, cz)) continue;

                WorldChunk chunk = mc.world.getChunk(cx, cz);
                DetectedChunk result = scanChunk(mc, chunk);

                if (result.points >= minPoints) {
                    DETECTED.put(chunk.getPos().toLong(), result);
                } else {
                    DETECTED.remove(chunk.getPos().toLong());
                }
            }
        }
    }

    private DetectedChunk scanChunk(MinecraftClient mc, WorldChunk chunk) {
        int points = 0;
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        int minY = mc.world.getBottomY();
        int maxY = mc.world.getTopY();
        int lastFoundY = (int) mc.player.getY();

        BlockPos.Mutable pos = new BlockPos.Mutable();

        // 1. Skanowanie bloków (obrócony deepslate, skrzynie, piece)
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = minY; y < maxY; y++) {
                    pos.set(startX + x, y, startZ + z);
                    BlockState state = chunk.getBlockState(pos);
                    if (state.isAir()) continue;

                    Block block = state.getBlock();

                    // Ślad 1: Obrócony Deepslate (w naturze ma oś Y, na boku ma X lub Z) -> +1 pkt
                    if (block == Blocks.DEEPSLATE && state.contains(Properties.AXIS)) {
                        if (state.get(Properties.AXIS) != Direction.Axis.Y) {
                            points += 1;
                            lastFoundY = y;
                        }
                    }
                    // Skrzynie / Beczki / Shulkery -> +3 pkt
                    else if (block instanceof ChestBlock
                            || block instanceof TrappedChestBlock
                            || block instanceof BarrelBlock
                            || block instanceof ShulkerBoxBlock) {
                        points += 3;
                        lastFoundY = y;
                    }
                    // Piece -> +2 pkt
                    else if (block instanceof AbstractFurnaceBlock) {
                        points += 2;
                        lastFoundY = y;
                    }
                }
            }
        }

        // 2. Ślad 2: Szyb 1x1 i min. 8 kratek w dół -> +8 pkt od razu
        if (hasVerticalShaft1x8(mc, chunk, minY, maxY)) {
            points += 8;
        }

        return new DetectedChunk(chunk.getPos(), points, lastFoundY);
    }

    private boolean hasVerticalShaft1x8(MinecraftClient mc, WorldChunk chunk, int minY, int maxY) {
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int streak = 0;
                int wx = startX + x;
                int wz = startZ + z;

                for (int y = maxY - 1; y >= minY; y--) {
                    pos.set(wx, y, wz);
                    BlockState state = chunk.getBlockState(pos);

                    // Musi być powietrze (wykopany szyb) i 4 ściany wokół muszą być pełnymi blokami
                    if (state.isAir() && isEnclosed1x1(mc, wx, y, wz)) {
                        streak++;
                        if (streak >= 8) {
                            return true; // Znaleziono szyb 1x1x8 -> od razu zalicza 8 pkt
                        }
                    } else {
                        streak = 0;
                    }
                }
            }
        }
        return false;
    }

    private boolean isEnclosed1x1(MinecraftClient mc, int x, int y, int z) {
        return isSolidWall(mc, x + 1, y, z)
            && isSolidWall(mc, x - 1, y, z)
            && isSolidWall(mc, x, y, z + 1)
            && isSolidWall(mc, x, y, z - 1);
    }

    private boolean isSolidWall(MinecraftClient mc, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        BlockState s = mc.world.getBlockState(p);
        return !s.isAir() && s.isOpaqueFullCube(mc.world, p);
    }
}