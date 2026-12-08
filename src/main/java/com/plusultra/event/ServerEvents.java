package com.plusultra.event;

import com.plusultra.PlusUltra;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.network.ModNetwork;
import com.plusultra.network.OpenScreenPayload;
import com.plusultra.quirk.Toggles;
import com.plusultra.quirk.Achievements;
import com.plusultra.quirk.Quirks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = PlusUltra.MODID)
public class ServerEvents {

    /** Al entrar: si no tiene quirk, se le muestra el menu para elegir uno. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerData d = player.getData(ModAttachments.PLAYER_DATA);
        Toggles.clearAllModifiers(player);
        d.setToggleMask(0);
        d.setLastLevel(-1);
        d.setLastKarmaTitle(null);
        ModNetwork.sync(player);
        if (Quirks.get(d.getQuirk()) == null) {
            PacketDistributor.sendToPlayer(player, new OpenScreenPayload(OpenScreenPayload.SELECT));
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerData d = player.getData(ModAttachments.PLAYER_DATA);
            Toggles.clearAllModifiers(player);
            d.setToggleMask(0);
            d.setEnergy(Double.MAX_VALUE);
            ModNetwork.sync(player);
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ModNetwork.sync(player);
    }

    /** Regeneracion de energia y enfriamiento de la sobrecarga. Sincroniza cada medio segundo. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerData d = player.getData(ModAttachments.PLAYER_DATA);
        d.setEnergy(d.getEnergy() + d.regenPerTick());
        d.tickStrain();
        Toggles.tick(player, d);
        com.plusultra.quirk.Combos.tick(player, d);
        com.plusultra.quirk.Grapple.tick(player, d);
        com.plusultra.quirk.FaJin.tick(player, d);
        if (player.tickCount % 10 == 0) com.plusultra.quirk.DekuQuirk.dangerTick(player, d);
        if (player.tickCount % 20 == 0) {
            Announcer.tick(player, d);
            Achievements.check(player, d);
        }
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
