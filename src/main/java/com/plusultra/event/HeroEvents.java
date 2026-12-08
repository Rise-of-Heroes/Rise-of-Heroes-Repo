package com.plusultra.event;

import com.plusultra.PlusUltra;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.data.Titles;
import com.plusultra.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Karma / reputacion:
 *  - Herir o matar aldeanos y golems resta karma.
 *  - Matar monstruos cerca de una aldea suma karma.
 *  - Cada aldea te recuerda por separado (reputacion local): hostil = golems y precios altos, amigable = descuentos y regalos.
 * Tambien avisa cuando el quirk esta listo para despertar.
 */
@EventBusSubscriber(modid = PlusUltra.MODID)
public class HeroEvents {

    private static final Set<UUID> AWAKEN_HINTED = new HashSet<>();

    /** Cambia el karma, avisa al jugador y anuncia al servidor si cruza al rango de heroe o villano. */
    public static void changeKarma(ServerPlayer p, int amount, String reason) {
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        int before = d.getKarma();
        int lockBefore = d.getKarmaLock();
        d.addKarma(amount);
        int after = d.getKarma();
        if (lockBefore == 0 && d.getKarmaLock() != 0) {
            p.sendSystemMessage(Component.literal(d.getKarmaLock() > 0
                            ? "Tu camino de HEROE se ha fijado: ya no puedes volverte villano. Llega a Heroe Numero 1!"
                            : "Tu camino de VILLANO se ha fijado: ya no hay vuelta atras. Llega a Villano Supremo!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }

        p.displayClientMessage(Component.literal((amount > 0 ? "+" : "") + amount + " karma (" + reason + ")")
                .withStyle(amount > 0 ? ChatFormatting.GREEN : ChatFormatting.RED), true);

        if (!Titles.karmaTitle(before).equals(Titles.karmaTitle(after))) {
            p.sendSystemMessage(Component.literal("Tu reputacion cambio: ")
                    .append(Component.literal(Titles.karmaTitle(after))
                            .withStyle(s -> s.withColor(Titles.karmaColor(after)).withBold(true))));
        }
        if (Titles.isVillain(after) && !Titles.isVillain(before)) {
            p.getServer().getPlayerList().broadcastSystemMessage(
                    Component.literal(p.getName().getString() + " ahora es un VILLANO. Cuidado!")
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
        } else if (Titles.isHero(after) && !Titles.isHero(before)) {
            p.getServer().getPlayerList().broadcastSystemMessage(
                    Component.literal(p.getName().getString() + " fue reconocido como HEROE!")
                            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
        }
        ModNetwork.sync(p);
    }

    /** Cambia la reputacion de la aldea que rodea a pos (si hay una). */
    public static void changeVillageRep(ServerPlayer p, BlockPos pos, int amount) {
        String key = Villages.keyAt((ServerLevel) p.level(), pos);
        if (key != null) p.getData(ModAttachments.PLAYER_DATA).addVillageRep(key, amount);
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        if (event.getEntity() instanceof AbstractVillager) {
            changeKarma(p, -5, "herir a un aldeano");
            changeVillageRep(p, event.getEntity().blockPosition(), -10);
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        LivingEntity target = event.getEntity();
        if (target instanceof AbstractVillager) {
            changeKarma(p, -50, "mataste a un aldeano");
            changeVillageRep(p, target.blockPosition(), -40);
        } else if (target instanceof IronGolem) {
            changeKarma(p, -30, "mataste a un golem");
            changeVillageRep(p, target.blockPosition(), -25);
        } else if (target instanceof Enemy && villagersNear(p, 40)) {
            changeKarma(p, 6, "protegiste una aldea");
            changeVillageRep(p, p.blockPosition(), 4);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (p.tickCount % 40 != 0) return;
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);

        // Aviso de despertar (una vez por sesion)
        if (d.canAwaken() && AWAKEN_HINTED.add(p.getUUID())) {
            p.sendSystemMessage(Component.literal("Tu quirk esta listo para despertar! Usa /plusultra awaken")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }

        // Reputacion de la aldea donde estas
        ServerLevel level = (ServerLevel) p.level();
        String key = Villages.keyAt(level, p.blockPosition());
        if (!java.util.Objects.equals(key, d.getCurrentVillage())) {
            d.setCurrentVillage(key);
            if (key != null) {
                int rep = d.getVillageRep(key);
                p.displayClientMessage(Component.literal("Aldea: " + Villages.label(rep))
                        .withStyle(s -> s.withColor(Villages.color(rep))), true);
            }
        }
        if (key == null) return;
        int rep = d.getVillageRep(key);

        // Aldea hostil: los golems te atacan (solo en ESA aldea)
        if (rep <= -60) {
            for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class, p.getBoundingBox().inflate(20))) {
                if (golem.getTarget() == null) golem.setTarget(p);
            }
        }

        // Aldea que te venera: regalos de vez en cuando
        long now = level.getGameTime();
        if (rep >= 60 && now >= d.getNextGift() && p.getRandom().nextInt(100) < 25
                && !level.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(8)).isEmpty()) {
            giveGift(p, d, rep);
            d.setNextGift(now + 9000 + p.getRandom().nextInt(6000));
        }
    }

    private static void giveGift(ServerPlayer p, PlayerData d, int rep) {
        int tier = Titles.karmaTier(d.getKarma());
        int roll = p.getRandom().nextInt(100);
        ItemStack stack;
        if (tier >= 4 && rep >= 90 && roll < 15) stack = new ItemStack(Items.DIAMOND, 1 + p.getRandom().nextInt(2));
        else if (rep >= 80 && roll < 45) stack = new ItemStack(Items.GOLDEN_CARROT, 3);
        else if (roll < 70) stack = new ItemStack(Items.EMERALD, 1 + p.getRandom().nextInt(3) + Math.max(0, tier));
        else stack = new ItemStack(Items.BREAD, 3);
        if (!p.getInventory().add(stack)) p.drop(stack, false);
        p.sendSystemMessage(Component.literal("Un aldeano te regala algo en agradecimiento.").withStyle(ChatFormatting.GOLD));
        com.plusultra.quirk.Achievements.grant(p, d, "friend");
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        AWAKEN_HINTED.remove(event.getEntity().getUUID());
    }

    private static boolean villagersNear(ServerPlayer p, double radius) {
        return !p.level().getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(radius)).isEmpty();
    }
}
