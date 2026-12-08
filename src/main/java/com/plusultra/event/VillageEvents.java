package com.plusultra.event;

import com.plusultra.PlusUltra;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.data.Titles;
import com.plusultra.quirk.Achievements;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Comercio segun reputacion de la aldea y robo a aldeanos.
 *  - Aldea hostil / desconfiada: precios mas altos. Aldea amigable / que te venera: descuentos.
 *  - Agachado + mano vacia + click derecho a un aldeano: intentas robarle.
 */
@EventBusSubscriber(modid = PlusUltra.MODID)
public class VillageEvents {
    private static final String ROBBED_TAG = "plusultra_robbed";
    private static final long ROB_COOLDOWN = 12000;

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (!(event.getContainer() instanceof MerchantMenu menu)) return;
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        String key = Villages.keyAt((ServerLevel) p.level(), p.blockPosition());
        if (key == null) return;
        int rep = d.getVillageRep(key);
        double pct = Villages.priceFactor(rep, Titles.karmaTier(d.getKarma()));
        if (pct == 0) return;

        for (MerchantOffer offer : menu.getOffers()) {
            int base = offer.getBaseCostA().getCount();
            int diff = (int) Math.round(base * pct);
            if (pct >= 0.2 && diff == 0) diff = 1;
            offer.addToSpecialPriceDiff(diff);
        }
        int shown = (int) Math.round(pct * 100);
        p.displayClientMessage(Component.literal("Aldea " + Villages.label(rep).toLowerCase() + ": precios "
                        + (shown > 0 ? "+" : "") + shown + "%")
                .withStyle(shown > 0 ? ChatFormatting.RED : ChatFormatting.GREEN), true);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (!(event.getTarget() instanceof Villager v)) return;
        if (!p.isShiftKeyDown() || !p.getMainHandItem().isEmpty()) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        steal(p, v);
    }

    private static void steal(ServerPlayer p, Villager v) {
        ServerLevel level = (ServerLevel) p.level();
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        long now = level.getGameTime();
        long last = v.getPersistentData().contains(ROBBED_TAG) ? v.getPersistentData().getLong(ROBBED_TAG) : -ROB_COOLDOWN;
        if (now - last < ROB_COOLDOWN) {
            p.displayClientMessage(Component.literal("Ya no le queda nada que robar."), true);
            return;
        }
        v.getPersistentData().putLong(ROBBED_TAG, now);

        int tier = Titles.karmaTier(d.getKarma());
        int villainTier = Math.max(0, -tier);
        int chance = 55 + 5 * villainTier;
        boolean ok = p.getRandom().nextInt(100) < chance;
        String key = Villages.keyAt(level, v.blockPosition());

        if (ok) {
            int emeralds = 1 + p.getRandom().nextInt(2) + villainTier / 2;
            give(p, new ItemStack(Items.EMERALD, emeralds));
            if (p.getRandom().nextInt(100) < 30) {
                ItemStack extra = switch (p.getRandom().nextInt(3)) {
                    case 0 -> new ItemStack(Items.BREAD, 2);
                    case 1 -> new ItemStack(Items.GOLDEN_CARROT, 1);
                    default -> new ItemStack(Items.COOKIE, 4);
                };
                give(p, extra);
            }
            level.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 0.7f);
            level.sendParticles(ParticleTypes.SMOKE, v.getX(), v.getY() + 1.2, v.getZ(), 8, 0.3, 0.3, 0.3, 0.01);
            p.displayClientMessage(Component.literal("Le robaste " + emeralds + " esmeralda(s)").withStyle(ChatFormatting.GRAY), true);
            HeroEvents.changeKarma(p, tier > 0 ? -8 : -3, "robo");
            if (key != null) d.addVillageRep(key, -6);
        } else {
            level.playSound(null, v.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0f, 1.0f);
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, v.getX(), v.getY() + 1.8, v.getZ(), 6, 0.3, 0.2, 0.3, 0.0);
            p.displayClientMessage(Component.literal("Te descubrieron!").withStyle(ChatFormatting.RED), true);
            HeroEvents.changeKarma(p, tier > 0 ? -15 : -10, "robo fallido");
            if (key != null) d.addVillageRep(key, -18);
            // Te descubrieron: durante 1 minuto los aldeanos de la zona te persiguen
            d.setMark("wanted", now + 1200);
            p.sendSystemMessage(Component.literal("Los aldeanos te persiguen!").withStyle(ChatFormatting.RED));
            for (IronGolem g : level.getEntitiesOfClass(IronGolem.class, p.getBoundingBox().inflate(16))) {
                if (g.getTarget() == null) g.setTarget(p);
            }
        }
        Achievements.grant(p, d, "thief");
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }
}
