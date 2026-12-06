package com.plusultra.event;

import com.plusultra.PlusUltra;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.network.ModNetwork;
import com.plusultra.quirk.QuirkMenu;
import com.plusultra.quirk.Quirks;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import net.minecraft.network.chat.Component;

@EventBusSubscriber(modid = PlusUltra.MODID)
public class ServerEvents {

    /** Al entrar: si no tiene quirk, se le muestra el menu para elegir uno. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerData d = player.getData(ModAttachments.PLAYER_DATA);
        ModNetwork.sync(player);
        if (Quirks.get(d.getQuirk()) == null) {
            QuirkMenu.send(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getData(ModAttachments.PLAYER_DATA).setEnergy(Double.MAX_VALUE);
            ModNetwork.sync(player);
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ModNetwork.sync(player);
    }

    /** Regeneracion de energia. Sincroniza cada medio segundo. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerData d = player.getData(ModAttachments.PLAYER_DATA);
        d.setEnergy(d.getEnergy() + d.regenPerTick());
        if (player.tickCount % 10 == 0) ModNetwork.sync(player);
    }

    /** XP al matar mobs: segun la vida maxima del mob. */
    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (event.getEntity() instanceof ServerPlayer) return; // sin XP por matar jugadores

        PlayerData d = player.getData(ModAttachments.PLAYER_DATA);
        int xp = Math.max(5, (int) event.getEntity().getMaxHealth());
        int levelsGained = d.addXp(xp);
        if (levelsGained > 0) {
            player.sendSystemMessage(Component.literal(
                    "Subiste al nivel " + d.getLevel() + "! +" + levelsGained + " punto(s) de skill."));
        }
        ModNetwork.sync(player);
    }
}
