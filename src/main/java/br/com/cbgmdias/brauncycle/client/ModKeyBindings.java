package br.com.cbgmdias.brauncycle.client;

import br.com.cbgmdias.brauncycle.rpg.EcoProgression;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class ModKeyBindings {
    public static final KeyMapping OPEN_TALENTS = new KeyMapping(EcoProgression.TALENTS_KEY,
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.brauncycle");

    private ModKeyBindings() {
    }
}
