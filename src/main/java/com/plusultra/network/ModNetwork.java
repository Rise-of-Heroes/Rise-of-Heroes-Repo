package com.plusultra.network;

import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.quirk.Ability;
import com.plusultra.quirk.Quirk;
import com.plusultra.quirk.Quirks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetwork {

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(UseAbilityPayload.TYPE, UseAbilityPayload.STREAM_CODEC, ModNetwork::handleUseAbility);
        registrar.playToClient(SyncDataPayload.TYPE, SyncDataPayload.STREAM_CODEC, ModNetwork::handleSync);
    }

    /** Envia los datos actuales al cliente del jugador. */
    public static void sync(ServerPlayer player) {
        PlayerData d = player.getData(ModAttachments.PLAYER_DATA);
        PacketDistributor.sendToPlayer(player, SyncDataPayload.from(d));
    }

    // ---------- Servidor: usar habilidad ----------
    private static void handleUseAbility(UseAbilityPayload payload, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;

        PlayerData d = player.getData(ModAttachments.PLAYER_DATA);
        Quirk quirk = Quirks.get(d.getQuirk());
        if (quirk == null) {
            msg(player, "No tienes un quirk.");
            return;
        }
        Ability ability = quirk.ability(payload.slot());
        if (ability == null) return;

        if (d.getLevel() < ability.minLevel()) {
            msg(player, ability.name() + " requiere nivel " + ability.minLevel());
            return;
        }
        long now = player.level().getGameTime();
        if (d.cooldownUntil(payload.slot()) > now) {
            long secs = (d.cooldownUntil(payload.slot()) - now) / 20 + 1;
            msg(player, ability.name() + " en recarga (" + secs + "s)");
            return;
        }
        if (!d.consumeEnergy(ability.energyCost())) {
            msg(player, "Sin energia suficiente.");
            return;
        }

        d.setCooldown(payload.slot(), now + ability.cooldownTicks());
        ability.action().use(player, d);
        sync(player);
    }

    // ---------- Cliente: recibir datos ----------
    // Solo usa ctx.player() (no clases de cliente), asi que es seguro en servidor dedicado.
    private static void handleSync(SyncDataPayload p, IPayloadContext ctx) {
        PlayerData d = ctx.player().getData(ModAttachments.PLAYER_DATA);
        d.applySync(p.level(), p.xp(), p.skillPoints(), p.quirk(), p.skills(), p.energy());
    }

    private static void msg(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }
}
