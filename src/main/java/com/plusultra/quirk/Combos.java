package com.plusultra.quirk;

import com.plusultra.PlusUltra;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Combos de pelea: cada golpe que le das a un enemigo (con la mano o con una habilidad) dentro de 2.5 s
 * del anterior suma al combo. Cada golpe encadenado da +7% de poder a tus habilidades (maximo +50%).
 */
@EventBusSubscriber(modid = PlusUltra.MODID)
public final class Combos {
    private Combos() {}

    public static final int WINDOW = 50;

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        if (event.getEntity() == p || event.getEntity() instanceof AbstractVillager || event.getNewDamage() <= 0) return;
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        if (Quirks.get(d.getQuirk()) == null) return;
        hit(p, d, p.level().getGameTime());
    }

    public static void hit(ServerPlayer p, PlayerData d, long now) {
        int count = d.getComboCount();
        if (count > 0 && now <= d.getComboUntil()) {
            if (now == d.getComboUntil() - WINDOW) return; // varios enemigos en el mismo golpe = un solo golpe de combo
            count++;
        } else {
            count = 1;
        }
        d.setCombo(count, now + WINDOW, 0);
        if (count >= 2) {
            int pct = (int) Math.round(d.comboBonus() * 100);
            p.displayClientMessage(Component.literal("COMBO x" + count + "   +" + pct + "% poder")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            Vfx.sound(p, SoundEvents.NOTE_BLOCK_PLING.value(), 0.5f, 0.8f + Math.min(count, 10) * 0.08f);
            Vfx.burst(Vfx.level(p), ParticleTypes.CRIT, p.position().add(0, 1.2, 0), 6 + Math.min(count, 10), 0.5, 0.3);
        }
    }

    /** Se llama cada tick: el combo se acaba si pasa el tiempo. */
    public static void tick(ServerPlayer p, PlayerData d) {
        if (d.getComboCount() > 0 && p.level().getGameTime() > d.getComboUntil()) d.resetCombo();
    }
}
