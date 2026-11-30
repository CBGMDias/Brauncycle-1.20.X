package br.com.cbgmdias.brauncycle.rpg;

/** Regras numericas da progressao de Eco-XP (ROADMAP.md, secao 1.1). */
public final class EcoProgression {
    public static final int MAX_LEVEL = 30;
    /** Nome da tecla que abre a tela de talentos (registrada no cliente). */
    public static final String TALENTS_KEY = "key.brauncycle.talents";

    public static final int XP_TRASH_PILE = 5;
    public static final int XP_RECYCLED_ITEM = 2;
    public static final int XP_CORRUPTED_DEER = 15;
    public static final int XP_ZONE_PURIFIED = 100;

    private EcoProgression() {
    }

    /** Eco-XP necessario para sair de {@code level} e chegar ao proximo: 50 x nivel^1,5. */
    public static int xpToNextLevel(int level) {
        if (level >= MAX_LEVEL) return 0;
        return (int) Math.round(50.0D * Math.pow(Math.max(1, level), 1.5D));
    }
}
