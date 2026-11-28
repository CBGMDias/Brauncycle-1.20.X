package br.com.cbgmdias.brauncycle.pollution;

import br.com.cbgmdias.brauncycle.BrauncycleMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class PollutionZoneSavedData extends SavedData {
    private static final String DATA_NAME = BrauncycleMod.MOD_ID + "_pollution_zones";
    private final List<PollutionZone> zones = new ArrayList<>();
    private final Set<Long> clearedZoneCenters = new HashSet<>();
    private boolean firstZoneCreated;

    public static PollutionZoneSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                PollutionZoneSavedData::load,
                PollutionZoneSavedData::new,
                DATA_NAME);
    }

    public static PollutionZoneSavedData load(CompoundTag tag) {
        PollutionZoneSavedData data = new PollutionZoneSavedData();
        ListTag zoneTags = tag.getList("Zones", Tag.TAG_COMPOUND);
        for (int i = 0; i < zoneTags.size(); i++) {
            data.zones.add(PollutionZone.load(zoneTags.getCompound(i)));
        }
        data.firstZoneCreated = tag.contains("FirstZoneCreated")
                ? tag.getBoolean("FirstZoneCreated")
                : !data.zones.isEmpty();
        for (long center : tag.getLongArray("ClearedZoneCenters")) data.clearedZoneCenters.add(center);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag zoneTags = new ListTag();
        for (PollutionZone zone : zones) zoneTags.add(zone.save());
        tag.put("Zones", zoneTags);
        tag.putBoolean("FirstZoneCreated", firstZoneCreated);
        tag.putLongArray("ClearedZoneCenters", clearedZoneCenters.stream().toList());
        return tag;
    }

    public List<PollutionZone> zones() {
        return zones;
    }

    public Optional<PollutionZone> findZoneAt(net.minecraft.core.BlockPos pos) {
        return zones.stream().filter(zone -> zone.contains(pos)).findFirst();
    }

    public Optional<PollutionZone> findZoneTrackingTrashPile(net.minecraft.core.BlockPos pos) {
        return zones.stream().filter(zone -> zone.tracksTrashPile(pos)).findFirst();
    }

    public void addZone(PollutionZone zone) {
        zones.add(zone);
        firstZoneCreated = true;
        setDirty();
    }

    public boolean hasCreatedFirstZone() {
        return firstZoneCreated;
    }

    public void removeZone(PollutionZone zone) {
        if (zones.remove(zone)) {
            if (zone.isPurified()) clearedZoneCenters.add(zone.center().asLong());
            setDirty();
        }
    }

    public boolean isNearClearedZone(net.minecraft.core.BlockPos pos, long minimumDistanceSquared) {
        return clearedZoneCenters.stream()
                .map(net.minecraft.core.BlockPos::of)
                .anyMatch(center -> center.distSqr(pos) < minimumDistanceSquared);
    }
}
