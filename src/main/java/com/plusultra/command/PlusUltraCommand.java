package com.plusultra.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.logging.LogUtils;
import com.plusultra.PlusUltra;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.data.Titles;
import com.plusultra.event.HeroEvents;
import com.plusultra.network.ModNetwork;
import com.plusultra.quirk.Awakening;
import com.plusultra.quirk.Quirk;
import com.plusultra.quirk.Quirks;
import com.plusultra.quirk.Toggles;
import com.plusultra.network.OpenScreenPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import com.plusultra.quirk.Skills;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /plusultra                     (igual que info)
 * /plusultra info
 * /plusultra quirks              (menu clicable para elegir)
 * /plusultra choose <id>         (elegir quirk; solo una vez, los OP pueden cambiarlo siempre)
 * /plusultra awaken              (despertar el quirk, nivel 20)
 * /plusultra skill list | unlock <id>
 * /plusultra quirk <id>          (OP)
 * /plusultra addxp <n>           (OP)
 * /plusultra karma <n>           (OP: suma o resta karma, acepta negativos)
 */
@EventBusSubscriber(modid = PlusUltra.MODID)
public class PlusUltraCommand {

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("plusultra")
                .executes(ctx -> info(ctx.getSource().getPlayerOrException(), ctx.getSource()))
                .then(Commands.literal("info").executes(ctx -> info(ctx.getSource().getPlayerOrException(), ctx.getSource())))
                .then(Commands.literal("quirks").executes(ctx -> {
                    PacketDistributor.sendToPlayer(ctx.getSource().getPlayerOrException(), new OpenScreenPayload(OpenScreenPayload.SELECT));
                    return 1;
                }))
                .then(Commands.literal("choose")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Quirks.ids(), b))
                                .executes(ctx -> choose(ctx.getSource().getPlayerOrException(), ctx.getSource(),
                                        StringArgumentType.getString(ctx, "id")))))
                .then(Commands.literal("awaken").executes(ctx -> awaken(ctx.getSource().getPlayerOrException(), ctx.getSource())))
                .then(Commands.literal("skill")
                        .then(Commands.literal("list").executes(ctx -> listSkills(ctx.getSource())))
                        .then(Commands.literal("unlock")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Skills.ALL.keySet(), b))
                                        .executes(ctx -> unlock(ctx.getSource().getPlayerOrException(), ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id"))))))
                .then(Commands.literal("quirk")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Quirks.ids(), b))
                                .executes(ctx -> setQuirk(ctx.getSource().getPlayerOrException(), ctx.getSource(),
                                        StringArgumentType.getString(ctx, "id")))))
                .then(Commands.literal("anim")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("tipo", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        java.util.List.of("nivel", "heroe", "villano", "despertar", "logro"), b))
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    String t = StringArgumentType.getString(ctx, "tipo");
                                    com.plusultra.network.AnimationPayload ap = switch (t) {
                                        case "heroe" -> new com.plusultra.network.AnimationPayload(1, "HEROE", "La gente confia en ti");
                                        case "villano" -> new com.plusultra.network.AnimationPayload(2, "VILLANO", "Te temen en cada aldea");
                                        case "despertar" -> new com.plusultra.network.AnimationPayload(4, "DESPERTAR", "Tu quirk evoluciona");
                                        case "logro" -> new com.plusultra.network.AnimationPayload(3, "Logro de prueba", "Asi se ve un logro");
                                        default -> new com.plusultra.network.AnimationPayload(0, "NIVEL 10", "PLUS ULTRA!  Aprendiz");
                                    };
                                    PacketDistributor.sendToPlayer(sp, ap);
                                    return 1;
                                })))
                .then(Commands.literal("aldea")
                        .executes(ctx -> village(ctx.getSource().getPlayerOrException(), ctx.getSource(), null))
                        .then(Commands.literal("set")
                                .requires(s -> s.hasPermission(2))
                                .then(Commands.argument("valor", IntegerArgumentType.integer(-100, 100))
                                        .executes(ctx -> village(ctx.getSource().getPlayerOrException(), ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "valor"))))))
                .then(Commands.literal("addxp")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(ctx -> addXp(ctx.getSource().getPlayerOrException(), ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "amount")))))
                .then(Commands.literal("karma")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(-1000, 1000))
                                .executes(ctx -> karma(ctx.getSource().getPlayerOrException(), ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "amount")))))
                .then(Commands.literal("karmalock")
                        .then(Commands.literal("on")
                                .executes(ctx -> karmaLock(ctx.getSource().getPlayerOrException(), ctx.getSource(), true)))
                        .then(Commands.literal("off")
                                .executes(ctx -> karmaLock(ctx.getSource().getPlayerOrException(), ctx.getSource(), false)))));
        // Si ves esta linea en runs/client/logs/latest.log, los comandos SI se registraron.
        LogUtils.getLogger().info("[PlusUltra] Comandos /plusultra registrados");
    }

    private static int info(ServerPlayer p, CommandSourceStack src) {
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        Quirk q = Quirks.get(d.getQuirk());
        src.sendSuccess(() -> Component.literal(
                "Quirk: " + (q == null ? "ninguno (usa /plusultra quirks)" : q.name())
                        + (d.isAwakened() ? " [DESPERTADO]" : "")
                        + " | Nivel " + d.getLevel() + " " + Titles.levelRank(d.getLevel())
                        + " (" + d.getXp() + "/" + d.xpToNext() + " XP)"
                        + " | Puntos de skill: " + d.getSkillPoints()
                        + " | " + Titles.karmaTitle(d.getKarma()) + " (karma " + d.getKarma() + ")"), false);
        return 1;
    }

    private static int choose(ServerPlayer p, CommandSourceStack src, String id) {
        Quirk q = Quirks.get(id);
        if (q == null) {
            src.sendFailure(Component.literal("Ese quirk no existe. Usa /plusultra quirks"));
            return 0;
        }
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        boolean hasQuirk = Quirks.get(d.getQuirk()) != null;
        if (hasQuirk && !src.hasPermission(2)) {
            src.sendFailure(Component.literal("Ya tienes un quirk. Solo un admin puede cambiarlo."));
            return 0;
        }
        Toggles.deactivateAll(p, d);
        d.setQuirk(id);
        ModNetwork.sync(p);
        src.sendSuccess(() -> Component.literal("Tu quirk ahora es: " + q.name()), false);
        return 1;
    }

    private static int awaken(ServerPlayer p, CommandSourceStack src) {
        String error = Awakening.tryAwaken(p);
        if (error != null) {
            src.sendFailure(Component.literal(error));
            return 0;
        }
        return 1;
    }

    private static int listSkills(CommandSourceStack src) {
        for (Skills.Skill s : Skills.ALL.values()) {
            src.sendSuccess(() -> Component.literal(
                    s.id() + " - " + s.name() + ": " + s.description()
                            + " (costo " + s.cost() + ", nivel " + s.minLevel() + ")"), false);
        }
        return 1;
    }

    private static int unlock(ServerPlayer p, CommandSourceStack src, String id) {
        Skills.Skill s = Skills.get(id);
        if (s == null) { src.sendFailure(Component.literal("Esa skill no existe.")); return 0; }
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        if (!s.availableFor(d.getQuirk())) {
            src.sendFailure(Component.literal("Esa skill es de otro quirk.")); return 0;
        }
        if (d.getLevel() < s.minLevel()) {
            src.sendFailure(Component.literal("Necesitas nivel " + s.minLevel())); return 0;
        }
        if (!s.requires().isEmpty() && !d.hasSkill(s.requires())) {
            src.sendFailure(Component.literal("Primero necesitas la skill: " + s.requires())); return 0;
        }
        if (!d.unlockSkill(id, s.cost())) {
            src.sendFailure(Component.literal("Ya la tienes o no te alcanzan los puntos.")); return 0;
        }
        ModNetwork.sync(p);
        src.sendSuccess(() -> Component.literal("Skill desbloqueada: " + s.name()), false);
        return 1;
    }

    private static int setQuirk(ServerPlayer p, CommandSourceStack src, String id) {
        if (Quirks.get(id) == null) { src.sendFailure(Component.literal("Quirk inexistente.")); return 0; }
        PlayerData pd = p.getData(ModAttachments.PLAYER_DATA);
        Toggles.deactivateAll(p, pd);
        pd.setQuirk(id);
        ModNetwork.sync(p);
        src.sendSuccess(() -> Component.literal("Quirk cambiado a " + Quirks.get(id).name()), true);
        return 1;
    }

    private static int addXp(ServerPlayer p, CommandSourceStack src, int amount) {
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        int lv = d.addXp(amount);
        ModNetwork.sync(p);
        src.sendSuccess(() -> Component.literal("+" + amount + " XP (subiste " + lv + " nivel(es))"), true);
        return 1;
    }

    private static int village(ServerPlayer p, CommandSourceStack src, Integer set) {
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        String key = com.plusultra.event.Villages.keyAt((net.minecraft.server.level.ServerLevel) p.level(), p.blockPosition());
        if (key == null) {
            src.sendFailure(Component.literal("No hay ninguna aldea cerca."));
            return 0;
        }
        if (set != null) d.setVillageRep(key, set);
        int rep = d.getVillageRep(key);
        src.sendSuccess(() -> Component.literal("Reputacion en esta aldea: " + rep + " (" + com.plusultra.event.Villages.label(rep)
                + ")  |  Karma: " + Titles.karmaTitle(d.getKarma()) + " (" + d.getKarma() + ")"), false);
        return 1;
    }

    private static int karmaLock(ServerPlayer p, CommandSourceStack src, boolean on) {
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        d.setKarmaLockEnabled(on);
        src.sendSuccess(() -> Component.literal(on
                ? "Bloqueo de karma ACTIVADO: al llegar a Heroe/Villano tu camino se fija."
                : "Bloqueo de karma DESACTIVADO: puedes cambiar de bando libremente."), false);
        return 1;
    }

    private static int karma(ServerPlayer p, CommandSourceStack src, int amount) {
        HeroEvents.changeKarma(p, amount, "comando");
        return 1;
    }
}
