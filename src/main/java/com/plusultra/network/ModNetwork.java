package com.plusultra.network;

import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.quirk.Ability;
import com.plusultra.quirk.Achievements;
import com.plusultra.quirk.Combos;
import com.plusultra.quirk.Awakening;
import com.plusultra.quirk.Overload;
import com.plusultra.quirk.Quirk;
import com.plusultra.quirk.Quirks;
import com.plusultra.quirk.Skills;
import com.plusultra.quirk.Strain;
import com.plusultra.quirk.Toggles;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetwork {

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("5");
        registrar.playToServer(UseAbilityPayload.TYPE, UseAbilityPayload.STREAM_CODEC, ModNetwork::handleUseAbility);
        registrar.playToServer(ActionPayload.TYPE, ActionPayload.STREAM_CODEC, ModNetwork::handleAction);
        registrar.playToClient(OpenScreenPayload.TYPE, OpenScreenPayload.STREAM_CODEC, ModNetwork::handleOpenScreen);
        registrar.playToClient(AnimationPayload.TYPE, AnimationPayload.STREAM_CODEC, (p, c) -> ClientHooks.animation(p));
        registrar.playToClient(WingsPayload.TYPE, WingsPayload.STREAM_CODEC, (p, c) -> ClientHooks.wings(p));
        registrar.playToClient(RopePayload.TYPE, RopePayload.STREAM_CODEC, (p, c) -> ClientHooks.rope(p));
        registrar.playToClient(SyncDataPayload.TYPE, SyncDataPayload.STREAM_CODEC, ModNetwork::handleSync);
    }

    /** Envia los datos actuales al cliente del jugador. */
    public static void sync(ServerPlayer player) {
        PlayerData d = player.getData(ModAttachments.PLAYER_DATA);
        long now = player.level().getGameTime();
        PacketDistributor.sendToPlayer(player, SyncDataPayload.from(d, now));
    }

    // ---------- Servidor: usar habilidad (por slot: 0..5 = Z X C V B N) ----------
    private static void handleUseAbility(UseAbilityPayload payload, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;

        int slot = payload.slot();
        if (slot < 0 || slot >= PlayerData.SLOTS) return;

        PlayerData d = player.getData(ModAttachments.PLAYER_DATA);
        Quirk quirk = Quirks.get(d.getQuirk());
        if (quirk == null) {
            msg(player, "No tienes un quirk. Usa /plusultra quirks");
            return;
        }
        int idx = d.loadoutAt(slot);
        Ability ability = quirk.ability(idx);
        if (ability == null) return;

        if (!ability.unlockedFor(d)) {
            msg(player, ability.name() + " requiere " + ability.requirement());
            return;
        }
        // Modo activable: un uso lo enciende, otro lo apaga
        if (ability.isToggle()) {
            if (d.isToggleActive(idx)) {
                Toggles.deactivate(player, d, idx, ability);
                msg(player, ability.name() + ": DESACTIVADO");
            } else if (Toggles.conflict(d, quirk, idx, ability) != null) {
                msg(player, "Primero desactiva " + Toggles.conflict(d, quirk, idx, ability) + ".");
            } else if (!d.consumeEnergy(d.energyCost(ability))) {
                msg(player, "Sin energia suficiente.");
            } else {
                Toggles.activate(player, d, idx, ability);
                Achievements.grant(player, d, "toggle");
                ability.action().use(player, d);
                d.addUse(idx);
            }
            sync(player);
            return;
        }
        long now = player.level().getGameTime();
        if (d.cooldownUntil(idx) > now) {
            long secs = (d.cooldownUntil(idx) - now) / 20 + 1;
            msg(player, ability.name() + " en recarga (" + secs + "s)");
            return;
        }
        boolean chainFree = com.plusultra.quirk.Grapple.chainIdx(player) == idx;
        if (!chainFree && !d.consumeEnergy(d.energyCost(ability))) {
            msg(player, "Sin energia suficiente.");
            return;
        }

        d.setCooldown(idx, now + (long) (ability.cooldownTicks() * d.cooldownFactor()));
        com.plusultra.quirk.FaJin.beforeUse(player, d, quirk, ability);
        try {
            ability.action().use(player, d);
        } finally {
            d.setPowerBoost(0);
        }
        d.addUse(idx);
        Overload.onUse(player, d, ability);
        sync(player);
    }

    // ---------- Servidor: acciones del menu ----------
    private static void handleAction(ActionPayload p, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player)) return;
        PlayerData d = player.getData(ModAttachments.PLAYER_DATA);

        switch (p.action()) {
            case ActionPayload.EQUIP -> equip(player, d, p.a(), p.b());
            case ActionPayload.BUY_SKILL -> buySkill(player, d, p.arg());
            case ActionPayload.AWAKEN -> {
                String error = Awakening.tryAwaken(player);
                if (error != null) msg(player, error);
            }
            case ActionPayload.CHOOSE -> choose(player, d, p.arg());
            case ActionPayload.FLAP -> { com.plusultra.quirk.Wings.flap(player, d); return; }
            default -> { }
        }
        sync(player);
    }

    private static void choose(ServerPlayer player, PlayerData d, String id) {
        Quirk q = Quirks.get(id);
        if (q == null) return;
        // Solo se puede elegir desde la pantalla si aun no tienes quirk (para cambiar: comando o libro)
        if (Quirks.get(d.getQuirk()) != null) {
            msg(player, "Ya tienes un quirk.");
            return;
        }
        Toggles.deactivateAll(player, d);
        com.plusultra.quirk.Grapple.clear(player);
        d.setQuirk(id);
        player.sendSystemMessage(Component.literal("Tu quirk es: " + q.name()));
    }

    private static void equip(ServerPlayer player, PlayerData d, int slot, int idx) {
        Quirk quirk = Quirks.get(d.getQuirk());
        if (quirk == null || slot < 0 || slot >= PlayerData.SLOTS) return;
        Ability ability = quirk.ability(idx);
        if (ability == null || !ability.unlockedFor(d)) {
            msg(player, "Aun no has desbloqueado esa tecnica.");
            return;
        }
        d.setLoadout(slot, idx);
    }

    private static void buySkill(ServerPlayer player, PlayerData d, String id) {
        Skills.Skill s = Skills.get(id);
        if (s == null) return;
        if (!s.availableFor(d.getQuirk())) {
            msg(player, "Esa skill es de otro quirk.");
            return;
        }
        if (s.awakenedOnly() && !d.isAwakened()) {
            msg(player, "Esa skill requiere el quirk despertado.");
            return;
        }
        if (d.getLevel() < s.minLevel()) {
            msg(player, "Necesitas nivel " + s.minLevel());
            return;
        }
        if (!s.requires().isEmpty() && !d.hasSkill(s.requires())) {
            Skills.Skill pre = Skills.get(s.requires());
            msg(player, "Primero necesitas: " + (pre == null ? s.requires() : pre.name()));
            return;
        }
        if (!d.unlockSkill(id, s.cost())) {
            msg(player, "Ya la tienes o no te alcanzan los puntos.");
            return;
        }
        msg(player, "Skill desbloqueada: " + s.name());
    }

    // ---------- Cliente: recibir datos ----------
    // Solo usa ctx.player() (no clases de cliente), asi que es seguro en servidor dedicado.
    private static void handleSync(SyncDataPayload p, IPayloadContext ctx) {
        PlayerData d = ctx.player().getData(ModAttachments.PLAYER_DATA);
        d.applySync(p.level(), p.xp(), p.skillPoints(), p.quirk(), p.skills(), p.energy(),
                p.awakened(), p.karma(), p.loadout(), p.toggles(), p.uses(), p.achievements());

        Strain[] types = Strain.values();
        for (int i = 0; i < types.length && i < p.strain().length; i++) {
            d.setStrain(types[i], p.strain()[i]);
        }
        long now = ctx.player().level().getGameTime();
        for (int i = 0; i < p.cooldowns().length; i++) {
            d.setCooldown(i, now + p.cooldowns()[i]);
        }
    }

    // El cliente abre la pantalla por reflexion-free: el handler real vive en una clase solo de cliente
    private static void handleOpenScreen(OpenScreenPayload p, IPayloadContext ctx) {
        ClientHooks.openScreen(p.screen());
    }

    private static void msg(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }
}
