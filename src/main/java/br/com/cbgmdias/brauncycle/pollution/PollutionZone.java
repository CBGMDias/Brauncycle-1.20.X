package br.com.cbgmdias.brauncycle.pollution;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PollutionZone {
    /** A 40-block circle centered in a chunk intersects roughly 27 chunk tiles. */
    public static final int RADIUS_BLOCKS = 40;
    public static final int MAX_TRASH_PILES = 30;
    private static final int CLEAN_MESSAGE_TICKS = 100;
    private static final long ENTRY_TITLE_COOLDOWN_TICKS = 20L * 60L;

    private final BlockPos center;
    private final Set<Long> trashPiles = new HashSet<>();
    private final Set<Long> decoratedChunks = new HashSet<>();
    private final Set<Long> pollutedGrassBlocks = new HashSet<>();
    private int generatedTrashPiles;
    private int collectedTrashPiles;
    private boolean purified;
    private boolean deerSpawned;
    private transient ServerBossEvent bossBar;
    private transient int cleanMessageTicks;
    private final transient Map<UUID, Long> lastEntryTitle = new HashMap<>();
    private transient long nextDeerRespawnTick;

    public PollutionZone(BlockPos center) {
        this.center = center.immutable();
    }

    public static PollutionZone load(CompoundTag tag) {
        PollutionZone zone = new PollutionZone(BlockPos.of(tag.getLong("Center")));
        for (long pos : tag.getLongArray("TrashPiles")) zone.trashPiles.add(pos);
        for (long chunk : tag.getLongArray("DecoratedChunks")) zone.decoratedChunks.add(chunk);
        for (long pos : tag.getLongArray("PollutedGrassBlocks")) zone.pollutedGrassBlocks.add(pos);
        zone.generatedTrashPiles = tag.contains("GeneratedTrashPiles")
                ? tag.getInt("GeneratedTrashPiles")
                : zone.trashPiles.size();
        zone.collectedTrashPiles = tag.getInt("CollectedTrashPiles");
        zone.purified = tag.getBoolean("Purified");
        zone.deerSpawned = tag.getBoolean("DeerSpawned");
        return zone;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Center", center.asLong());
        tag.putLongArray("TrashPiles", trashPiles.stream().toList());
        tag.putLongArray("DecoratedChunks", decoratedChunks.stream().toList());
        tag.putLongArray("PollutedGrassBlocks", pollutedGrassBlocks.stream().toList());
        tag.putInt("GeneratedTrashPiles", generatedTrashPiles);
        tag.putInt("CollectedTrashPiles", collectedTrashPiles);
        tag.putBoolean("Purified", purified);
        tag.putBoolean("DeerSpawned", deerSpawned);
        return tag;
    }

    public BlockPos center() {
        return center;
    }

    public boolean contains(BlockPos pos) {
        long x = pos.getX() - center.getX();
        long z = pos.getZ() - center.getZ();
        return x * x + z * z <= (long) RADIUS_BLOCKS * RADIUS_BLOCKS;
    }

    public boolean addTrashPile(BlockPos pos) {
        if (generatedTrashPiles >= MAX_TRASH_PILES || !trashPiles.add(pos.asLong())) return false;
        generatedTrashPiles++;
        return true;
    }

    public boolean removeTrashPile(BlockPos pos) {
        if (!trashPiles.remove(pos.asLong())) return false;
        collectedTrashPiles++;
        return true;
    }

    public boolean tracksTrashPile(BlockPos pos) {
        return trashPiles.contains(pos.asLong());
    }

    public List<Long> trashPilePositions() {
        return List.copyOf(trashPiles);
    }

    public boolean markChunkDecorated(long chunkPos) {
        return decoratedChunks.add(chunkPos);
    }

    public boolean isChunkDecorated(long chunkPos) {
        return decoratedChunks.contains(chunkPos);
    }

    public void addPollutedGrass(BlockPos pos) {
        pollutedGrassBlocks.add(pos.asLong());
    }

    public void removePollutedGrass(BlockPos pos) {
        pollutedGrassBlocks.remove(pos.asLong());
    }

    public List<Long> pollutedGrassPositions() {
        return List.copyOf(pollutedGrassBlocks);
    }

    public boolean hasPollutedGrass() {
        return !pollutedGrassBlocks.isEmpty();
    }

    public boolean isFullyDecorated() {
        int minChunkX = (center.getX() - RADIUS_BLOCKS) >> 4;
        int maxChunkX = (center.getX() + RADIUS_BLOCKS) >> 4;
        int minChunkZ = (center.getZ() - RADIUS_BLOCKS) >> 4;
        int maxChunkZ = (center.getZ() + RADIUS_BLOCKS) >> 4;
        long radiusSquared = (long) RADIUS_BLOCKS * RADIUS_BLOCKS;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                int nearestX = Math.max(chunkX << 4, Math.min(center.getX(), (chunkX << 4) + 15));
                int nearestZ = Math.max(chunkZ << 4, Math.min(center.getZ(), (chunkZ << 4) + 15));
                long dx = nearestX - center.getX();
                long dz = nearestZ - center.getZ();
                if (dx * dx + dz * dz <= radiusSquared && !decoratedChunks.contains(ChunkPos.asLong(chunkX, chunkZ))) {
                    return false;
                }
            }
        }
        return true;
    }

    public int trashPileCount() {
        return trashPiles.size();
    }

    public int generatedTrashPileCount() {
        return generatedTrashPiles;
    }

    public boolean hasFinishedGenerating() {
        return generatedTrashPiles >= MAX_TRASH_PILES || isFullyDecorated();
    }

    public boolean canBePurified() {
        return hasFinishedGenerating() && trashPiles.isEmpty();
    }

    public boolean isPurified() {
        return purified;
    }

    public void purify() {
        purified = true;
        cleanMessageTicks = CLEAN_MESSAGE_TICKS;
        updateBossBar();
    }

    public void tickCleanMessage() {
        if (cleanMessageTicks > 0 && --cleanMessageTicks == 0 && bossBar != null) {
            bossBar.removeAllPlayers();
        }
    }

    public boolean isCleanMessageVisible() {
        return purified && cleanMessageTicks > 0;
    }

    public boolean canBeRemoved() {
        return purified && cleanMessageTicks == 0 && !hasPollutedGrass();
    }

    public boolean deerSpawned() {
        return deerSpawned;
    }

    public void setDeerSpawned() {
        deerSpawned = true;
    }

    public long nextDeerRespawnTick() {
        return nextDeerRespawnTick;
    }

    public void setNextDeerRespawnTick(long tick) {
        nextDeerRespawnTick = tick;
    }

    /**
     * Registra o jogador na barra da zona. Retorna true quando ele acabou de entrar
     * e nao recebeu o aviso de entrada nos ultimos {@link #ENTRY_TITLE_COOLDOWN_TICKS}.
     */
    public boolean showBossBarTo(ServerPlayer player, long gameTime) {
        ServerBossEvent bar = getBossBar();
        boolean entered = !bar.getPlayers().contains(player);
        bar.addPlayer(player);
        if (!entered) return false;
        Long last = lastEntryTitle.get(player.getUUID());
        if (last != null && gameTime - last < ENTRY_TITLE_COOLDOWN_TICKS) return false;
        lastEntryTitle.put(player.getUUID(), gameTime);
        return true;
    }

    public ServerBossEvent getBossBar() {
        if (bossBar == null) {
            bossBar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
        }
        updateBossBar();
        return bossBar;
    }

    public void updateBossBar() {
        if (bossBar == null) return;
        if (purified) {
            bossBar.setName(Component.translatable("bossbar.brauncycle.pollution.clean"));
            bossBar.setColor(BossEvent.BossBarColor.GREEN);
            bossBar.setProgress(1.0F);
            return;
        }
        int target = isFullyDecorated()
                ? Math.max(1, generatedTrashPiles)
                : Math.max(MAX_TRASH_PILES, generatedTrashPiles);
        int remaining = Math.max(0, target - collectedTrashPiles);
        int percentage = Math.round(remaining * 100.0F / target);
        // Vermelho com muita poluicao, amarelo da metade em diante e verde quando a zona fica limpa.
        bossBar.setColor(percentage > 50 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
        bossBar.setName(Component.translatable("bossbar.brauncycle.pollution", percentage, trashPiles.size()));
        bossBar.setProgress(remaining / (float) target);
    }
}
