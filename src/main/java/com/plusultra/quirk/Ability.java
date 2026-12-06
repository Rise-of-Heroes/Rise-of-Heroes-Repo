package com.plusultra.quirk;

import com.plusultra.data.PlayerData;
import net.minecraft.server.level.ServerPlayer;

/** Una habilidad activable de un quirk. */
public record Ability(String name, int minLevel, int energyCost, int cooldownTicks, Action action) {

    @FunctionalInterface
    public interface Action {
        void use(ServerPlayer player, PlayerData data);
    }
}
