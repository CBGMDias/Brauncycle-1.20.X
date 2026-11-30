package br.com.cbgmdias.brauncycle.rpg;

import net.minecraft.nbt.CompoundTag;

import java.util.EnumSet;
import java.util.Set;

/** Progressao de um jogador: nivel, Eco-XP, pontos de talento e talentos desbloqueados. */
public class EcoData {
    private int level = 1;
    private int xp;
    private int talentPoints;
    private final EnumSet<Talent> talents = EnumSet.noneOf(Talent.class);

    public int level() {
        return level;
    }

    public int xp() {
        return xp;
    }

    public int talentPoints() {
        return talentPoints;
    }

    public int xpToNext() {
        return EcoProgression.xpToNextLevel(level);
    }

    public boolean isMaxLevel() {
        return level >= EcoProgression.MAX_LEVEL;
    }

    public boolean has(Talent talent) {
        return talents.contains(talent);
    }

    public Set<Talent> talents() {
        return EnumSet.copyOf(talents.isEmpty() ? EnumSet.noneOf(Talent.class) : talents);
    }

    /** Soma Eco-XP e devolve quantos niveis o jogador subiu (1 ponto de talento por nivel). */
    public int addXp(int amount) {
        if (amount <= 0 || isMaxLevel()) return 0;
        xp += amount;
        int gained = 0;
        while (!isMaxLevel() && xp >= xpToNext()) {
            xp -= xpToNext();
            level++;
            talentPoints++;
            gained++;
        }
        if (isMaxLevel()) xp = 0;
        return gained;
    }

    public UnlockResult checkUnlock(Talent talent) {
        if (talents.contains(talent)) return UnlockResult.ALREADY_UNLOCKED;
        if (!talent.implemented()) return UnlockResult.NOT_IMPLEMENTED;
        if (level < talent.minLevel()) return UnlockResult.LEVEL_TOO_LOW;
        if (talent.requires() != null && !talents.contains(talent.requires())) return UnlockResult.MISSING_REQUIREMENT;
        if (talentPoints <= 0) return UnlockResult.NO_POINTS;
        return UnlockResult.OK;
    }

    public UnlockResult unlock(Talent talent) {
        UnlockResult result = checkUnlock(talent);
        if (result == UnlockResult.OK) {
            talents.add(talent);
            talentPoints--;
        }
        return result;
    }

    public void reset() {
        level = 1;
        xp = 0;
        talentPoints = 0;
        talents.clear();
    }

    public void copyFrom(EcoData other) {
        level = other.level;
        xp = other.xp;
        talentPoints = other.talentPoints;
        talents.clear();
        talents.addAll(other.talents);
    }

    /** Usado na sincronizacao com o cliente. */
    public void set(int level, int xp, int talentPoints, int talentMask) {
        this.level = level;
        this.xp = xp;
        this.talentPoints = talentPoints;
        talents.clear();
        for (Talent talent : Talent.values()) {
            if ((talentMask & (1 << talent.ordinal())) != 0) talents.add(talent);
        }
    }

    public int talentMask() {
        int mask = 0;
        for (Talent talent : talents) mask |= 1 << talent.ordinal();
        return mask;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Level", level);
        tag.putInt("Xp", xp);
        tag.putInt("TalentPoints", talentPoints);
        CompoundTag unlocked = new CompoundTag();
        for (Talent talent : talents) unlocked.putBoolean(talent.name(), true);
        tag.put("Talents", unlocked);
        return tag;
    }

    public void load(CompoundTag tag) {
        level = Math.max(1, Math.min(EcoProgression.MAX_LEVEL, tag.contains("Level") ? tag.getInt("Level") : 1));
        xp = Math.max(0, tag.getInt("Xp"));
        talentPoints = Math.max(0, tag.getInt("TalentPoints"));
        talents.clear();
        CompoundTag unlocked = tag.getCompound("Talents");
        for (String name : unlocked.getAllKeys()) {
            try {
                talents.add(Talent.valueOf(name));
            } catch (IllegalArgumentException ignored) {
                // Talento removido numa versao futura: ignora em vez de quebrar o save.
            }
        }
    }

    public enum UnlockResult {
        OK, ALREADY_UNLOCKED, NOT_IMPLEMENTED, LEVEL_TOO_LOW, MISSING_REQUIREMENT, NO_POINTS;

        public String key() {
            return "talent.brauncycle.result." + name().toLowerCase();
        }
    }
}
