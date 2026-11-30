package br.com.cbgmdias.brauncycle.pollution;

import br.com.cbgmdias.brauncycle.advancement.ModAdvancements;
import br.com.cbgmdias.brauncycle.block.ModBlocks;
import br.com.cbgmdias.brauncycle.rpg.EcoProgression;
import br.com.cbgmdias.brauncycle.rpg.EcoRewards;
import br.com.cbgmdias.brauncycle.block.custom.TrashPileBlock;
import br.com.cbgmdias.brauncycle.entity.ModEntities;
import br.com.cbgmdias.brauncycle.entity.custom.CorruptedDeerEntity;
import br.com.cbgmdias.brauncycle.entity.custom.PurifiedDeerEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.phys.AABB;

import java.util.Random;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class PollutionManager {
    private static final int ZONE_CHANCE_PER_ELIGIBLE_CHUNK = 128;
    private static final int MAX_ZONES_PER_DIMENSION = 3;
    private static final int CANDIDATES_PER_CHUNK = 16;
    /** Espalha as pilhas pela zona: sem limite, os primeiros chunks carregados gastavam as 30 pilhas. */
    private static final int MAX_TRASH_PILES_PER_CHUNK = 3;
    /** Depois da leva inicial, um cervo corrompido morto so volta depois desse tempo (evita farm de XP). */
    private static final long CORRUPTED_DEER_RESPAWN_TICKS = 20L * 120L;
    /** Cervos nao surgem a menos desta distancia de um jogador (nao "brotam" na frente dele). */
    private static final double DEER_MIN_PLAYER_DISTANCE = 12.0D;
    private static final int CHUNKS_PROCESSED_PER_TICK = 2;
    private static final int GRASS_BLOCKS_RESTORED_PER_TICK = 256;
    private static final int FUTURE_ZONE_SEARCH_RADIUS_CHUNKS = 400;
    private static final int BIOME_SAMPLE_DISTANCE = 32;
    private static final TagKey<Biome> POLLUTION_BIOMES = TagKey.create(Registries.BIOME,
            new ResourceLocation("brauncycle", "has_polluted_zones"));
    private static final Map<ServerLevel, Set<Long>> PENDING_CHUNKS = new WeakHashMap<>();
    /** Quantas pilhas finais ganham contorno brilhante, como o efeito da flecha espectral. */
    public static final int GLOWING_TRASH_PILES = 3;
    public static final String TRASH_GLOW_TAG = "brauncycle_trash_glow";
    private static final int TRASH_GLOW_COLOR = 0x7CFF6B;
    private static final int TRASH_GLOW_CHECK_INTERVAL = 20;

    private PollutionManager() {
    }

    public static void onChunkLoad(ServerLevel level, ChunkPos chunkPos) {
        PENDING_CHUNKS.computeIfAbsent(level, ignored -> new LinkedHashSet<>()).add(chunkPos.toLong());
    }

    public static void processPendingChunks(ServerLevel level) {
        Set<Long> pending = PENDING_CHUNKS.get(level);
        if (pending == null || pending.isEmpty()) return;

        List<Long> batch = new ArrayList<>(CHUNKS_PROCESSED_PER_TICK);
        Iterator<Long> iterator = pending.iterator();
        while (batch.size() < CHUNKS_PROCESSED_PER_TICK && iterator.hasNext()) {
            batch.add(iterator.next());
            iterator.remove();
        }

        // Processing can fire more chunk-load events. The iterator must already be
        // closed before those events are allowed to append to the pending set.
        for (long chunkKey : batch) {
            ChunkPos chunkPos = new ChunkPos(chunkKey);
            BlockPos chunkCenter = new BlockPos(chunkPos.getMiddleBlockX(), level.getSeaLevel(), chunkPos.getMiddleBlockZ());
            if (!level.isLoaded(chunkCenter)) continue;
            processLoadedChunk(level, chunkPos);
        }

        if (pending.isEmpty()) PENDING_CHUNKS.remove(level);
    }

    public static void tick(ServerLevel level) {
        processPendingChunks(level);
        PollutionZoneSavedData data = PollutionZoneSavedData.get(level);
        boolean checkGlow = level.getGameTime() % TRASH_GLOW_CHECK_INTERVAL == 0;
        for (PollutionZone zone : List.copyOf(data.zones())) {
            if (checkGlow) updateTrashHighlights(level, zone);
            zone.tickCleanMessage();
            if (zone.isPurified()) restorePollutedGrass(level, zone, data);
            if (zone.canBeRemoved()) data.removeZone(zone);
        }
    }

    public static void clearPendingChunks(ServerLevel level) {
        PENDING_CHUNKS.remove(level);
    }

    private static void processLoadedChunk(ServerLevel level, ChunkPos chunkPos) {
        PollutionZoneSavedData data = PollutionZoneSavedData.get(level);
        tryCreateZone(level, chunkPos, data);

        for (PollutionZone zone : data.zones()) {
            if (intersectsZone(chunkPos, zone)) decorateChunk(level, chunkPos, zone, data);
        }
    }

    public static PollutionZone createZoneAtPlayerPosition(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        PollutionZoneSavedData data = PollutionZoneSavedData.get(level);
        ChunkPos chunkPos = new ChunkPos(player.blockPosition());
        PollutionZone zone = createZone(level, chunkPos, data);
        if (zone != null) onChunkLoad(level, chunkPos);
        return zone;
    }

    /**
     * Returns the closest active zone, or reserves a closer deterministic future
     * zone without generating any chunks.
     */
    public static PollutionZone locateOrReserveNearestZone(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        PollutionZoneSavedData data = PollutionZoneSavedData.get(level);
        PollutionZone nearestActive = data.zones().stream()
                .filter(zone -> !zone.isPurified())
                .min(java.util.Comparator.comparingDouble(zone -> zone.center().distSqr(player.blockPosition())))
                .orElse(null);

        long activeZones = data.zones().stream().filter(zone -> !zone.isPurified()).count();
        if (activeZones >= MAX_ZONES_PER_DIMENSION) return nearestActive;

        BlockPos futureCenter = findNearestFutureZone(level, player.blockPosition(), data);
        if (futureCenter == null) return nearestActive;
        if (nearestActive != null
                && nearestActive.center().distSqr(player.blockPosition()) <= futureCenter.distSqr(player.blockPosition())) {
            return nearestActive;
        }

        PollutionZone reserved = registerZone(futureCenter, data);
        if (reserved != null && level.isLoaded(futureCenter)) {
            onChunkLoad(level, new ChunkPos(futureCenter));
        }
        return reserved != null ? reserved : nearestActive;
    }

    public static void onTrashPileBroken(ServerLevel level, BlockPos pos) {
        findTrashHighlights(level, pos).forEach(Entity::discard);
        PollutionZoneSavedData data = PollutionZoneSavedData.get(level);
        data.findZoneTrackingTrashPile(pos).ifPresent(zone -> {
            if (!zone.removeTrashPile(pos)) return;
            zone.updateBossBar();
            data.setDirty();
            if (zone.canBePurified() && !zone.isPurified()) {
                purifyZone(level, zone, data);
            } else {
                Component message = Component.translatable("message.brauncycle.trash_collected", zone.trashPileCount())
                        .withStyle(ChatFormatting.GREEN);
                for (ServerPlayer player : level.players()) {
                    if (!zone.contains(player.blockPosition())) continue;
                    player.displayClientMessage(message, true);
                    player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4F, 1.4F);
                }
            }
        });
    }

    public static void updatePlayer(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        PollutionZoneSavedData data = PollutionZoneSavedData.get(level);
        PollutionZone currentZone = data.findZoneAt(player.blockPosition()).orElse(null);

        for (PollutionZone zone : data.zones()) {
            if (zone != currentZone) zone.getBossBar().removePlayer(player);
        }

        if (currentZone != null && (!currentZone.isPurified() || currentZone.isCleanMessageVisible())) {
            boolean entered = currentZone.showBossBarTo(player, level.getGameTime());
            if (entered && !currentZone.isPurified()) {
                sendTitle(player,
                        Component.translatable("title.brauncycle.zone_entered").withStyle(ChatFormatting.DARK_PURPLE),
                        Component.translatable("title.brauncycle.zone_entered.subtitle"));
            }
            if (!currentZone.isPurified() && player.tickCount % 100 == 0) {
                ensureDeerPopulation(level, currentZone, data);
            }
        }
    }

    /**
     * Quando restam poucas pilhas, cada uma recebe um block display brilhante por cima.
     * O contorno do efeito Brilho aparece atraves das paredes, ajudando a achar o fim da limpeza.
     */
    public static void updateTrashHighlights(ServerLevel level, PollutionZone zone) {
        if (zone.isPurified() || !zone.hasFinishedGenerating()
                || zone.trashPileCount() == 0 || zone.trashPileCount() > GLOWING_TRASH_PILES) return;

        for (long packedPos : zone.trashPilePositions()) {
            BlockPos pos = BlockPos.of(packedPos);
            if (!level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModBlocks.TRASH_PILE.get()) || !findTrashHighlights(level, pos).isEmpty()) continue;
            spawnTrashHighlight(level, pos, state);
        }
    }

    public static List<Display.BlockDisplay> findTrashHighlights(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(Display.BlockDisplay.class, new AABB(pos).inflate(0.1D),
                display -> display.getTags().contains(TRASH_GLOW_TAG));
    }

    private static void spawnTrashHighlight(ServerLevel level, BlockPos pos, BlockState state) {
        Display.BlockDisplay display = EntityType.BLOCK_DISPLAY.create(level);
        if (display == null) return;

        // Mesmo modelo da pilha, 2% maior para cobri-la sem piscar, centralizado no bloco.
        CompoundTag transformation = new CompoundTag();
        transformation.put("left_rotation", floats(0, 0, 0, 1));
        transformation.put("right_rotation", floats(0, 0, 0, 1));
        transformation.put("translation", floats(-0.51F, 0, -0.51F));
        transformation.put("scale", floats(1.02F, 1.02F, 1.02F));

        CompoundTag tag = new CompoundTag();
        tag.put("block_state", NbtUtils.writeBlockState(state));
        tag.put("transformation", transformation);
        tag.putInt("glow_color_override", TRASH_GLOW_COLOR);
        tag.putBoolean("Glowing", true);
        display.load(tag);
        display.addTag(TRASH_GLOW_TAG);
        display.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        level.addFreshEntity(display);
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) list.add(FloatTag.valueOf(value));
        return list;
    }

    private static void tryCreateZone(ServerLevel level, ChunkPos chunkPos, PollutionZoneSavedData data) {
        if (!data.hasCreatedFirstZone()) {
            createZone(level, chunkPos, data);
            return;
        }

        Random random = chunkRandom(level.getSeed(), ChunkPos.asLong(chunkPos.x, chunkPos.z));
        if (random.nextInt(ZONE_CHANCE_PER_ELIGIBLE_CHUNK) == 0) {
            createZone(level, chunkPos, data);
        }
    }

    private static PollutionZone createZone(ServerLevel level, ChunkPos chunkPos, PollutionZoneSavedData data) {
        BlockPos center = new BlockPos(chunkPos.getMiddleBlockX(), level.getSeaLevel(), chunkPos.getMiddleBlockZ());
        if (!level.getBiome(center).is(POLLUTION_BIOMES)) return null;
        if (!isSuitableBiomeArea(level, center) || !isSuitableLoadedSurface(level, center)) return null;

        return registerZone(center, data);
    }

    private static PollutionZone registerZone(BlockPos center, PollutionZoneSavedData data) {
        long activeZones = data.zones().stream().filter(zone -> !zone.isPurified()).count();
        if (activeZones >= MAX_ZONES_PER_DIMENSION) return null;

        long minimumDistanceSquared = 4L * PollutionZone.RADIUS_BLOCKS * PollutionZone.RADIUS_BLOCKS;
        if (data.isNearClearedZone(center, minimumDistanceSquared)
                || data.zones().stream().anyMatch(zone -> zone.center().distSqr(center) < minimumDistanceSquared)) {
            return null;
        }

        PollutionZone zone = new PollutionZone(center);
        data.addZone(zone);
        return zone;
    }

    private static boolean intersectsZone(ChunkPos chunkPos, PollutionZone zone) {
        int nearestX = Math.max(chunkPos.getMinBlockX(), Math.min(zone.center().getX(), chunkPos.getMaxBlockX()));
        int nearestZ = Math.max(chunkPos.getMinBlockZ(), Math.min(zone.center().getZ(), chunkPos.getMaxBlockZ()));
        long dx = nearestX - zone.center().getX();
        long dz = nearestZ - zone.center().getZ();
        return dx * dx + dz * dz <= (long) PollutionZone.RADIUS_BLOCKS * PollutionZone.RADIUS_BLOCKS;
    }

    private static void decorateChunk(ServerLevel level, ChunkPos chunkPos, PollutionZone zone, PollutionZoneSavedData data) {
        long chunkKey = ChunkPos.asLong(chunkPos.x, chunkPos.z);
        if (zone.isPurified() || zone.isChunkDecorated(chunkKey)) return;

        Random random = chunkRandom(level.getSeed(), chunkKey, zone.center().asLong());
        if (zone.generatedTrashPileCount() < PollutionZone.MAX_TRASH_PILES) {
            int placedHere = 0;
            for (int i = 0; i < CANDIDATES_PER_CHUNK && placedHere < MAX_TRASH_PILES_PER_CHUNK
                    && zone.generatedTrashPileCount() < PollutionZone.MAX_TRASH_PILES; i++) {
                int x = chunkPos.getMinBlockX() + random.nextInt(16);
                int z = chunkPos.getMinBlockZ() + random.nextInt(16);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos pos = new BlockPos(x, y, z);

                if (!zone.contains(pos) || !isPollutionGround(level, pos.below())
                        || !level.getBlockState(pos).isAir()) continue;

                Direction facing = Direction.from2DDataValue(random.nextInt(4));
                if (level.setBlock(pos, ModBlocks.TRASH_PILE.get().defaultBlockState()
                        .setValue(TrashPileBlock.FACING, facing), net.minecraft.world.level.block.Block.UPDATE_CLIENTS)) {
                    zone.addTrashPile(pos);
                    placedHere++;
                }
            }
        }


        darkenGrass(level, chunkPos, zone);

        zone.markChunkDecorated(chunkKey);
        zone.updateBossBar();
        data.setDirty();
        if (zone.canBePurified() && !zone.isPurified()) purifyZone(level, zone, data);
    }

    private static void purifyZone(ServerLevel level, PollutionZone zone, PollutionZoneSavedData data) {
        zone.purify();
        for (ServerPlayer player : level.players()) {
            if (zone.contains(player.blockPosition())) {
                player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
                sendTitle(player,
                        Component.translatable("bossbar.brauncycle.pollution.clean").withStyle(ChatFormatting.GREEN),
                        Component.translatable("title.brauncycle.zone_cleaned.subtitle"));
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0D, player.getZ(),
                        60, 3.0D, 1.5D, 3.0D, 0.0D);
                ModAdvancements.award(player, ModAdvancements.ZONE_CLEANED, "purified");
                EcoRewards.grant(player, EcoProgression.XP_ZONE_PURIFIED);
            }
        }
        AABB bounds = zoneBounds(level, zone);
        for (CorruptedDeerEntity deer : level.getEntitiesOfClass(CorruptedDeerEntity.class, bounds)) {
            PurifiedDeerEntity purified = ModEntities.PURIFIED_DEER.get().create(level);
            if (purified == null) continue;
            purified.moveTo(deer.getX(), deer.getY(), deer.getZ(), deer.getYRot(), deer.getXRot());
            purified.setHealth(Math.min(purified.getMaxHealth(), deer.getHealth()));
            if (deer.hasCustomName()) purified.setCustomName(deer.getCustomName());
            purified.setCustomNameVisible(deer.isCustomNameVisible());
            deer.discard();
            level.addFreshEntity(purified);
        }
        ensureDeerPopulation(level, zone, data);
        data.setDirty();
    }

    public static void sendTitle(ServerPlayer player, Component title, Component subtitle) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    private static void ensureDeerPopulation(ServerLevel level, PollutionZone zone, PollutionZoneSavedData data) {
        AABB bounds = zoneBounds(level, zone);
        if (zone.isPurified()) {
            int purifiedDeer = level.getEntitiesOfClass(PurifiedDeerEntity.class, bounds).size();
            for (int i = purifiedDeer; i < 2; i++) {
                spawnDeer(level, zone, true);
            }
        } else {
            int corruptedDeer = level.getEntitiesOfClass(CorruptedDeerEntity.class, bounds).size();
            if (!zone.deerSpawned()) {
                // Leva inicial: de 1 a 3 cervos corrompidos.
                int targetCount = 1 + level.random.nextInt(3);
                for (int i = corruptedDeer; i < targetCount; i++) spawnDeer(level, zone, false);
            } else if (corruptedDeer == 0) {
                // Reposicao: no maximo 1 cervo a cada CORRUPTED_DEER_RESPAWN_TICKS.
                long now = level.getGameTime();
                if (zone.nextDeerRespawnTick() == 0L) {
                    zone.setNextDeerRespawnTick(now + CORRUPTED_DEER_RESPAWN_TICKS);
                } else if (now >= zone.nextDeerRespawnTick()) {
                    spawnDeer(level, zone, false);
                    zone.setNextDeerRespawnTick(0L);
                }
            }
        }
        zone.setDeerSpawned();
        data.setDirty();
    }

    private static void spawnDeer(ServerLevel level, PollutionZone zone, boolean purified) {
        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double distance = level.random.nextDouble() * (PollutionZone.RADIUS_BLOCKS - 8);
            int x = zone.center().getX() + (int) (Math.cos(angle) * distance);
            int z = zone.center().getZ() + (int) (Math.sin(angle) * distance);
            BlockPos horizontalPos = new BlockPos(x, level.getSeaLevel(), z);
            if (!level.isLoaded(horizontalPos)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (!isPollutionGround(level, pos.below())
                    || !level.getBlockState(pos).isAir()
                    || level.getNearestPlayer(x + 0.5D, y, z + 0.5D, DEER_MIN_PLAYER_DISTANCE, false) != null) continue;

            Entity deer = purified ? ModEntities.PURIFIED_DEER.get().create(level) : ModEntities.CORRUPTED_DEER.get().create(level);
            if (deer == null) return;
            deer.moveTo(x + 0.5D, y, z + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(deer);
            return;
        }
    }

    /**
     * Random deterministico por chunk. Misturar a seed (Stafford13) evita o padrao correlacionado
     * de new Random(seed ^ chave), cujo primeiro nextInt varia pouco entre chunks vizinhos.
     */
    private static Random chunkRandom(long... parts) {
        long seed = 0L;
        for (long part : parts) seed = RandomSupport.mixStafford13(seed ^ part);
        return new Random(seed);
    }

    private static AABB zoneBounds(ServerLevel level, PollutionZone zone) {
        BlockPos center = zone.center();
        return new AABB(center.getX() - PollutionZone.RADIUS_BLOCKS, level.getMinBuildHeight(), center.getZ() - PollutionZone.RADIUS_BLOCKS,
                center.getX() + PollutionZone.RADIUS_BLOCKS, level.getMaxBuildHeight(), center.getZ() + PollutionZone.RADIUS_BLOCKS);
    }


    private static boolean isPollutionGround(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.GRASS_BLOCK)
                || level.getBlockState(pos).is(ModBlocks.POLLUTED_GRASS_BLOCK.get());
    }

    private static BlockPos findNearestFutureZone(ServerLevel level, BlockPos origin, PollutionZoneSavedData data) {
        ChunkPos originChunk = new ChunkPos(origin);
        boolean requireNaturalChance = data.hasCreatedFirstZone();

        for (int radius = 0; radius <= FUTURE_ZONE_SEARCH_RADIUS_CHUNKS; radius++) {
            BlockPos closestInRing = null;
            double closestDistance = Double.MAX_VALUE;
            for (int offsetX = -radius; offsetX <= radius; offsetX++) {
                closestInRing = chooseFutureCandidate(level, data, origin, originChunk.x + offsetX,
                        originChunk.z - radius, requireNaturalChance, closestInRing, closestDistance);
                if (closestInRing != null) closestDistance = closestInRing.distSqr(origin);
                if (radius != 0) {
                    closestInRing = chooseFutureCandidate(level, data, origin, originChunk.x + offsetX,
                            originChunk.z + radius, requireNaturalChance, closestInRing, closestDistance);
                    if (closestInRing != null) closestDistance = closestInRing.distSqr(origin);
                }
            }
            for (int offsetZ = -radius + 1; offsetZ < radius; offsetZ++) {
                closestInRing = chooseFutureCandidate(level, data, origin, originChunk.x - radius,
                        originChunk.z + offsetZ, requireNaturalChance, closestInRing, closestDistance);
                if (closestInRing != null) closestDistance = closestInRing.distSqr(origin);
                if (radius != 0) {
                    closestInRing = chooseFutureCandidate(level, data, origin, originChunk.x + radius,
                            originChunk.z + offsetZ, requireNaturalChance, closestInRing, closestDistance);
                    if (closestInRing != null) closestDistance = closestInRing.distSqr(origin);
                }
            }
            if (closestInRing != null) return closestInRing;
        }
        return null;
    }

    private static BlockPos chooseFutureCandidate(ServerLevel level, PollutionZoneSavedData data, BlockPos origin,
                                                   int chunkX, int chunkZ, boolean requireNaturalChance,
                                                   BlockPos currentBest, double currentBestDistance) {
        long chunkKey = ChunkPos.asLong(chunkX, chunkZ);
        if (requireNaturalChance
                && chunkRandom(level.getSeed(), chunkKey).nextInt(ZONE_CHANCE_PER_ELIGIBLE_CHUNK) != 0) {
            return currentBest;
        }

        ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
        BlockPos center = new BlockPos(chunkPos.getMiddleBlockX(), level.getSeaLevel(), chunkPos.getMiddleBlockZ());
        long minimumDistanceSquared = 4L * PollutionZone.RADIUS_BLOCKS * PollutionZone.RADIUS_BLOCKS;
        if (data.isNearClearedZone(center, minimumDistanceSquared)
                || data.zones().stream().anyMatch(zone -> zone.center().distSqr(center) < minimumDistanceSquared)
                || !isSuitableBiomeArea(level, center)
                || (level.isLoaded(center) && !isSuitableLoadedSurface(level, center))) {
            return currentBest;
        }

        double distance = center.distSqr(origin);
        return distance < currentBestDistance ? center : currentBest;
    }

    private static boolean isSuitableBiomeArea(ServerLevel level, BlockPos center) {
        int suitable = 0;
        int[] offsets = {-BIOME_SAMPLE_DISTANCE, 0, BIOME_SAMPLE_DISTANCE};
        for (int offsetX : offsets) {
            for (int offsetZ : offsets) {
                int x = center.getX() + offsetX;
                int z = center.getZ() + offsetZ;
                boolean eligible = level.getUncachedNoiseBiome(QuartPos.fromBlock(x),
                        QuartPos.fromBlock(center.getY()), QuartPos.fromBlock(z)).is(POLLUTION_BIOMES);
                if (eligible) suitable++;
            }
        }
        return suitable >= 7;
    }

    private static boolean isSuitableLoadedSurface(ServerLevel level, BlockPos center) {
        int grassSamples = 0;
        int[] offsets = {-BIOME_SAMPLE_DISTANCE, 0, BIOME_SAMPLE_DISTANCE};
        for (int offsetX : offsets) {
            for (int offsetZ : offsets) {
                int x = center.getX() + offsetX;
                int z = center.getZ() + offsetZ;
                BlockPos sample = new BlockPos(x, center.getY(), z);
                if (!level.isLoaded(sample)) return false;
                int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (isPollutionGround(level, new BlockPos(x, surfaceY - 1, z))) grassSamples++;
            }
        }
        return grassSamples >= 6;
    }

    private static void darkenGrass(ServerLevel level, ChunkPos chunkPos, PollutionZone zone) {
        for (int x = chunkPos.getMinBlockX(); x <= chunkPos.getMaxBlockX(); x++) {
            for (int z = chunkPos.getMinBlockZ(); z <= chunkPos.getMaxBlockZ(); z++) {
                int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos grassPos = new BlockPos(x, surfaceY - 1, z);
                if (!zone.contains(grassPos) || !level.getBlockState(grassPos).is(Blocks.GRASS_BLOCK)) continue;
                if (level.setBlock(grassPos, ModBlocks.POLLUTED_GRASS_BLOCK.get().defaultBlockState(),
                        net.minecraft.world.level.block.Block.UPDATE_CLIENTS)) {
                    zone.addPollutedGrass(grassPos);
                }
            }
        }
    }

    private static void restorePollutedGrass(ServerLevel level, PollutionZone zone, PollutionZoneSavedData data) {
        int processed = 0;
        for (long packedPos : zone.pollutedGrassPositions()) {
            if (processed >= GRASS_BLOCKS_RESTORED_PER_TICK) break;
            BlockPos pos = BlockPos.of(packedPos);
            if (!level.isLoaded(pos)) continue;
            zone.removePollutedGrass(pos);
            if (level.getBlockState(pos).is(ModBlocks.POLLUTED_GRASS_BLOCK.get())) {
                level.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(),
                        net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            }
            processed++;
            data.setDirty();
        }
    }
}
