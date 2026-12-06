package com.plusultra.quirk;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.stream.Collectors;

/** Menu en el chat: lista de quirks clicables. Al hacer clic se ejecuta /plusultra choose <id>. */
public class QuirkMenu {

    public static void send(ServerPlayer player) {
        player.sendSystemMessage(Component.literal("=== Elige tu quirk (haz clic) ===")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        for (String id : Quirks.ids()) {
            Quirk q = Quirks.get(id);
            String abilities = q.abilities().stream().map(Ability::name).collect(Collectors.joining(", "));
            MutableComponent line = Component.literal(" > " + q.name()).withStyle(style -> style
                    .withColor(ChatFormatting.AQUA)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/plusultra choose " + id))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(abilities))));
            player.sendSystemMessage(line);
        }
        player.sendSystemMessage(Component.literal("Pasa el mouse por encima para ver sus habilidades. Solo puedes elegir una vez.")
                .withStyle(ChatFormatting.GRAY));
    }
}
