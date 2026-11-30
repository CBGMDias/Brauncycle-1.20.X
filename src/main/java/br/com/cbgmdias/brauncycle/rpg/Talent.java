package br.com.cbgmdias.brauncycle.rpg;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Arvore de talentos do Guardiao Ambiental. Cada ramo tem 5 talentos em sequencia; os marcados como
 * nao implementados aparecem na tela como "Em breve" (ROADMAP.md, secao 1.2).
 */
public enum Talent {
    QUICK_HANDS(Branch.COLLECTOR, 0, 2, null, true, () -> Items.IRON_SHOVEL),
    DEEP_POCKET(Branch.COLLECTOR, 1, 4, QUICK_HANDS, true, () -> Items.BUNDLE),
    KEEN_NOSE(Branch.COLLECTOR, 2, 8, DEEP_POCKET, false, () -> Items.SPYGLASS),
    TRASH_MAGNET(Branch.COLLECTOR, 3, 12, KEEN_NOSE, false, () -> Items.LODESTONE),
    DETECTOR(Branch.COLLECTOR, 4, 18, TRASH_MAGNET, false, () -> Items.COMPASS),

    FINE_GEAR(Branch.RECYCLER, 0, 2, null, true, () -> Items.CLOCK),
    SPARE_PARTS(Branch.RECYCLER, 1, 4, FINE_GEAR, true, () -> Items.IRON_NUGGET),
    SORTING(Branch.RECYCLER, 2, 8, SPARE_PARTS, false, () -> Items.HOPPER),
    UPCYCLING(Branch.RECYCLER, 3, 12, SORTING, false, () -> Items.SMITHING_TABLE),
    MASTER_RECYCLER(Branch.RECYCLER, 4, 18, UPCYCLING, false, () -> Items.NETHER_STAR),

    THICK_SKIN(Branch.GUARDIAN, 0, 2, null, true, () -> Items.LEATHER_CHESTPLATE),
    CLEAN_STRIKE(Branch.GUARDIAN, 1, 4, THICK_SKIN, true, () -> Items.IRON_SWORD),
    FOREST_BREATH(Branch.GUARDIAN, 2, 8, CLEAN_STRIKE, false, () -> Items.OAK_SAPLING),
    PURIFYING_SHOUT(Branch.GUARDIAN, 3, 12, FOREST_BREATH, false, () -> Items.GOAT_HORN),
    ALLY(Branch.GUARDIAN, 4, 18, PURIFYING_SHOUT, false, () -> Items.LEAD);

    // Valores usados pelos talentos implementados.
    public static final float QUICK_HANDS_SPEED = 1.3F;
    public static final float FINE_GEAR_SPEED = 0.75F;
    public static final float SPARE_PARTS_CHANCE = 0.15F;
    public static final float THICK_SKIN_DAMAGE = 0.85F;
    public static final float CLEAN_STRIKE_DAMAGE = 1.2F;

    private final Branch branch;
    private final int tier;
    private final int minLevel;
    @Nullable
    private final Talent requires;
    private final boolean implemented;
    private final Supplier<Item> icon;

    Talent(Branch branch, int tier, int minLevel, @Nullable Talent requires, boolean implemented, Supplier<Item> icon) {
        this.branch = branch;
        this.tier = tier;
        this.minLevel = minLevel;
        this.requires = requires;
        this.implemented = implemented;
        this.icon = icon;
    }

    public Branch branch() {
        return branch;
    }

    public int tier() {
        return tier;
    }

    public int minLevel() {
        return minLevel;
    }

    @Nullable
    public Talent requires() {
        return requires;
    }

    public boolean implemented() {
        return implemented;
    }

    public Item icon() {
        return icon.get();
    }

    public String key() {
        return "talent.brauncycle." + name().toLowerCase();
    }

    public static Talent byTier(Branch branch, int tier) {
        for (Talent talent : values()) {
            if (talent.branch == branch && talent.tier == tier) return talent;
        }
        throw new IllegalArgumentException(branch + " sem talento no nivel " + tier);
    }

    public enum Branch {
        COLLECTOR(ChatFormatting.AQUA, 0xFF4FC3F7, () -> Items.BUNDLE),
        RECYCLER(ChatFormatting.GREEN, 0xFF5EBD63, () -> Items.PAPER),
        GUARDIAN(ChatFormatting.GOLD, 0xFFE2B33C, () -> Items.SHIELD);

        private final ChatFormatting color;
        private final int argb;
        private final Supplier<Item> icon;

        Branch(ChatFormatting color, int argb, Supplier<Item> icon) {
            this.color = color;
            this.argb = argb;
            this.icon = icon;
        }

        public ChatFormatting color() {
            return color;
        }

        public int argb() {
            return argb;
        }

        public Item icon() {
            return icon.get();
        }

        public String key() {
            return "talent.brauncycle.branch." + name().toLowerCase();
        }
    }
}
