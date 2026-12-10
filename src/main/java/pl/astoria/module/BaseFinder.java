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
    private int scanIndex = 0; // round-robin przez chunki

    public BaseFinder() {
        super("BaseFinder", "Wykrywa slady graczy w chunkach (deepslate, szyby, skrzynie)", "Render");
        nums.put("ZasiegChunkow", 4.0);   // trochę mniejszy domyślny zasięg
        nums.put("ProgPunktow", 8.0);
    }

    @Override
    public void onDisable() {
        DETECTED.clear();
        scanIndex = 0;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;

        // Skanujemy co 5 ticków, ale tylko 1-2 chunki naraz → brak spike'ów
        tickCounter++;
        if (tickCounter < 5) return;
        tickCounter = 0;

        int radius = (int) num("ZasiegChunkow");
        int minPoints = (int) num("ProgPunktow");
        ChunkPos center = mc.player.getChunkPos();

        // Usuwamy stare chunki poza zasięgiem
        DETECTED.keySet().removeIf(key -> {
            ChunkPos cp = new ChunkPos(key);
            return Math.abs(cp.x - center.x) > radius + 1 || Math.abs(cp.z - center.z) > radius + 1;
        });

        // Zbieramy listę chunków do przeskanowania
        java.util.List<ChunkPos> toScan = new java.util.ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int cx = center.x + dx;
                int cz = center.z + dz;
                if (mc.world.isChunkLoaded(cx, cz)) {
                    toScan.add(new ChunkPos(cx, cz));
                }
            }
        }

        if (toScan.isEmpty()) return;

        // Skanujemy tylko 1-2 chunki na tick (round-robin)
        int chunksPerTick = 2;
        for (int i = 0; i < chunksPerTick; i++) {
            if (toScan.isEmpty()) break;
            
            scanIndex = scanIndex % toScan.size();
            ChunkPos cp = toScan.get(scanIndex);
            scanIndex++;

            WorldChunk chunk = mc.world.getChunk(cp.x, cp.z);
            DetectedChunk result = scanChunkFast(mc, chunk);

            if (result.points >= minPoints) {
                DETECTED.put(cp.toLong(), result);
            } else {
                DETECTED.remove(cp.toLong());
            }
        }
    }

    private DetectedChunk scanChunkFast(MinecraftClient mc, WorldChunk chunk) {
        int points = 0;
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        int minY = mc.world.getBottomY();
        int maxY = mc.world.getTopY();
        int lastFoundY = (int) mc.player.getY();

        BlockPos.Mutable pos = new BlockPos.Mutable();

        // 1. Skanowanie bloków – tylko interesujące nas rzeczy
        //    Zamiast sprawdzać powietrze, od razu filtrujemy po typie bloku
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = minY; y < maxY; y++) {
                    pos.set(startX + x, y, startZ + z);
                    BlockState state = chunk.getBlockState(pos);
                    
                    // Szybkie wyjście – powietrze i zwykłe bloki nas nie interesują
                    if (state.isAir()) continue;

                    Block block = state.getBlock();

                    // Obrócony Deepslate
                    if (block == Blocks.DEEPSLATE && state.contains(Properties.AXIS)) {
                        if (state.get(Properties.AXIS) != Direction.Axis.Y) {
                            points += 1;
                            lastFoundY = y;
                        }
                    }
                    // Skrzynie / Beczki / Shulkery
                    else if (block instanceof ChestBlock
                            || block instanceof TrappedChestBlock
                            || block instanceof BarrelBlock
                            || block instanceof ShulkerBoxBlock) {
                        points += 3;
                        lastFoundY = y;
                    }
                    // Piece
                    else if (block instanceof AbstractFurnaceBlock) {
                        points += 2;
                        lastFoundY = y;
                    }
                }
            }
        }

        // 2. Szyb 1x1 – tylko jeśli jeszcze nie mamy dużo punktów
        //    (żeby nie robić ciężkiego skanu jak już mamy bazę)
        if (points < 12) {
            if (hasVerticalShaft1x8Fast(mc, chunk, minY, maxY)) {
                points += 8;
            }
        }

        return new DetectedChunk(chunk.getPos(), points, lastFoundY);
    }

    private boolean hasVerticalShaft1x8Fast(MinecraftClient mc, WorldChunk chunk, int minY, int maxY) {
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        // Skanujemy co 2 bloki w X/Z – szyby 1x1 i tak złapiemy,
        // a robimy 4x mniej pracy
        for (int x = 0; x < 16; x += 2) {
            for (int z = 0; z < 16; z += 2) {
                int streak = 0;
                int wx = startX + x;
                int wz = startZ + z;

                for (int y = maxY - 1; y >= minY; y--) {
                    pos.set(wx, y, wz);
                    BlockState state = chunk.getBlockState(pos);

                    if (state.isAir() && isEnclosed1x1(mc, wx, y, wz)) {
                        streak++;
                        if (streak >= 8) {
                            return true;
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
        if (!mc.world.isChunkLoaded(x >> 4, z >> 4)) return false;
        BlockPos p = new BlockPos(x, y, z);
        BlockState state = mc.world.getBlockState(p);
        return state.isSolidBlock(mc.world, p);
    }
}
