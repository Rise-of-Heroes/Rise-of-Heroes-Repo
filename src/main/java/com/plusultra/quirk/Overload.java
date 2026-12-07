package com.plusultra.quirk;

import com.plusultra.data.PlayerData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;

/**
 * Sobrecarga por abusar de las habilidades.
 * Cada habilidad (o modo activable, por segundo) suma sobrecarga de un tipo. Al llegar a 100 se aplica una
 * penalizacion y el medidor baja a 40 (20 con la skill Maestria). Calor y frio se compensan entre si.
 */
public class Overload {
    public static final double WARN_AT = 75;

    /** Uso de una habilidad instantanea. */
    public static void onUse(ServerPlayer p, PlayerData d, Ability a) {
        Strain s = a.strain();
        if (s == Strain.NONE || a.strainAmount() <= 0) return;
        add(p, d, s, a.strainAmount());
    }

    /**
     * Sobrecarga continua (modos activables). Devuelve true si se provoco una sobrecarga.
     */
    public static boolean addContinuous(ServerPlayer p, PlayerData d, Strain s, double amount) {
        if (s == Strain.NONE || amount <= 0) return false;
        return add(p, d, s, amount);
    }

    private static boolean add(ServerPlayer p, PlayerData d, Strain s, double amount) {
        // Mitad frio, mitad calor: usar uno enfria/calienta el otro lado
        if (s == Strain.HEAT) d.addStrain(Strain.COLD, -amount * 0.6);
        if (s == Strain.COLD) d.addStrain(Strain.HEAT, -amount * 0.6);

        double before = d.getStrain(s);
        d.addStrain(s, amount);
        double after = d.getStrain(s);

        if (after >= PlayerData.STRAIN_MAX) {
            trigger(p, d, s);
            return true;
        }
        if (before < WARN_AT && after >= WARN_AT) {
            p.displayClientMessage(Component.literal("Cuidado: " + s.label + " al " + (int) after + "%")
                    .withStyle(ChatFormatting.YELLOW), true);
        }
        return false;
    }

    private static void trigger(ServerPlayer p, PlayerData d, Strain s) {
        double sev = d.hasSkill(Skills.ENDURANCE) ? 0.5 : 1.0;
        ServerLevel level = (ServerLevel) p.level();

        switch (s) {
            case HEAT -> {
                p.igniteForSeconds((float) (6 * sev));
                p.hurt(p.damageSources().onFire(), (float) (2 * sev));
                puff(level, p, ParticleTypes.FLAME);
            }
            case COLD -> {
                p.setTicksFrozen(p.getTicksRequiredToFreeze() + (int) (140 * sev));
                p.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, (int) (120 * sev), 2));
                puff(level, p, ParticleTypes.SNOWFLAKE);
            }
            case BODY -> {
                p.hurt(p.damageSources().generic(), (float) (3 * sev));
                p.addEffect(Fx.eff(MobEffects.WEAKNESS, (int) (200 * sev), 1));
                p.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, (int) (120 * sev), 1));
                puff(level, p, ParticleTypes.CRIT);
            }
            case MIND -> {
                p.addEffect(Fx.eff(MobEffects.DARKNESS, (int) (140 * sev), 0));
                p.addEffect(Fx.eff(MobEffects.CONFUSION, (int) (120 * sev), 0));
                puff(level, p, ParticleTypes.SQUID_INK);
            }
            case NAUSEA -> {
                p.addEffect(Fx.eff(MobEffects.CONFUSION, (int) (200 * sev), 0));
                p.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, (int) (100 * sev), 0));
                puff(level, p, ParticleTypes.HAPPY_VILLAGER);
            }
            default -> { }
        }

        d.setStrain(s, d.hasSkill(Skills.MASTERY) ? 20 : 40);
        Achievements.grant(p, d, "overload");
        p.sendSystemMessage(Component.literal("SOBRECARGA: " + s.label + "!")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
    }

    private static void puff(ServerLevel level, ServerPlayer p, ParticleOptions type) {
        level.sendParticles(type, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.8, 0.5, 0.05);
    }
}
