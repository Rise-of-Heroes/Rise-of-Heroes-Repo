package com.plusultra.event;

import com.plusultra.PlusUltra;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * Aldeas hostiles (reputacion Hostil o peor, o "buscado" tras un robo fallido):
 *  - algunos aldeanos te persiguen y te golpean (todos si eres Buscado),
 *  - los aldeanos llaman a mas golems.
 */
@EventBusSubscriber(modid = PlusUltra.MODID)
public class VillagerAggro {

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (p.tickCount % 10 != 0 || p.isCreative() || p.isSpectator()) return;
        ServerLevel level = (ServerLevel) p.level();
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        String key = Villages.keyAt(level, p.blockPosition());
        if (key == null) return;
        int rep = d.getVillageRep(key);
        boolean wanted = d.getMark("wanted") > level.getGameTime();
        if (rep > -60 && !wanted) return;

        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(14));
        if (villagers.isEmpty()) return;

        for (Villager v : villagers) {
            if (v.isBaby()) continue;
            boolean fighter = wanted || rep <= -80 || v.getId() % 3 == 0;
            if (!fighter) continue;
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(p, false), 0.8f, 1));
            v.getLookControl().setLookAt(p);
            if (v.distanceTo(p) < 2.3 && v.tickCount % 20 < 10) {
                p.hurt(level.damageSources().mobAttack(v), rep <= -80 ? 3.0f : 2.0f);
                level.playSound(null, v.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0f, 0.8f);
                level.sendParticles(ParticleTypes.ANGRY_VILLAGER, v.getX(), v.getY() + 2.0, v.getZ(), 3, 0.3, 0.2, 0.3, 0);
            }
        }

        // Llaman a mas golems (cada ~10 s, hasta 5 cerca)
        if (p.tickCount % 200 == 0) {
            List<IronGolem> golems = level.getEntitiesOfClass(IronGolem.class, p.getBoundingBox().inflate(32));
            if (golems.size() < 5) {
                Villager caller = villagers.get(p.getRandom().nextInt(villagers.size()));
                BlockPos pos = caller.blockPosition().offset(p.getRandom().nextInt(5) - 2, 0, p.getRandom().nextInt(5) - 2);
                IronGolem g = EntityType.IRON_GOLEM.spawn(level, pos, MobSpawnType.MOB_SUMMONED);
                if (g != null) {
                    g.setTarget(p);
                    p.sendSystemMessage(Component.literal("Los aldeanos llaman a mas golems!")
                            .withStyle(net.minecraft.ChatFormatting.RED));
                }
            }
        }
    }
}
