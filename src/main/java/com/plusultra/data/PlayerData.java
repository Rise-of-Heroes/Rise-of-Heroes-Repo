package com.plusultra.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.plusultra.quirk.Skills;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Todo el progreso de un jugador. Lo guardado en disco: level, xp, skillPoints, quirk, skills.
 * Lo temporal (no se guarda): energy y cooldowns.
 */
public class PlayerData {
    public static final int MAX_LEVEL = 100;

    public static final Codec<PlayerData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("level", 1).forGetter(PlayerData::getLevel),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(PlayerData::getXp),
            Codec.INT.optionalFieldOf("skill_points", 0).forGetter(PlayerData::getSkillPoints),
            Codec.STRING.optionalFieldOf("quirk", "").forGetter(PlayerData::getQuirk),
            Codec.STRING.listOf().optionalFieldOf("skills", List.of()).forGetter(PlayerData::getSkills)
    ).apply(i, PlayerData::new));

    private int level;
    private int xp;
    private int skillPoints;
    private String quirk;
    private final List<String> skills;

    // temporales
    private double energy;
    private final Map<Integer, Long> cooldowns = new HashMap<>();

    public PlayerData() {
        this(1, 0, 0, "", List.of());
    }

    public PlayerData(int level, int xp, int skillPoints, String quirk, List<String> skills) {
        this.level = level;
        this.xp = xp;
        this.skillPoints = skillPoints;
        this.quirk = quirk;
        this.skills = new ArrayList<>(skills);
        this.energy = getMaxEnergy();
    }

    // ---------- Nivel y experiencia ----------

    /** XP necesaria para pasar del nivel actual al siguiente. */
    public int xpToNext() {
        return 50 + level * 25;
    }

    /**
     * Suma XP. Devuelve cuántos niveles subió (0 si ninguno).
     */
    public int addXp(int amount) {
        if (level >= MAX_LEVEL) return 0;
        xp += amount;
        int gained = 0;
        while (level < MAX_LEVEL && xp >= xpToNext()) {
            xp -= xpToNext();
            level++;
            skillPoints++;
            gained++;
        }
        if (level >= MAX_LEVEL) xp = 0;
        if (gained > 0) energy = getMaxEnergy();
        return gained;
    }

    // ---------- Energía (stamina del quirk) ----------

    public double getMaxEnergy() {
        return 100 + (level - 1) * 5 + (hasSkill(Skills.ENERGY_UP) ? 50 : 0);
    }

    public double getEnergy() { return energy; }

    public void setEnergy(double e) { this.energy = Math.max(0, Math.min(e, getMaxEnergy())); }

    public double regenPerTick() {
        return 0.1 + (hasSkill(Skills.REGEN_UP) ? 0.15 : 0);
    }

    public boolean consumeEnergy(double cost) {
        if (energy < cost) return false;
        energy -= cost;
        return true;
    }

    /** Multiplicador de daño/efecto de las habilidades. */
    public double powerMultiplier() {
        return 1.0 + (level - 1) * 0.03 + (hasSkill(Skills.POWER_UP) ? 0.25 : 0);
    }

    // ---------- Cooldowns ----------

    public long cooldownUntil(int slot) { return cooldowns.getOrDefault(slot, 0L); }

    public void setCooldown(int slot, long gameTimeEnd) { cooldowns.put(slot, gameTimeEnd); }

    // ---------- Skills ----------

    public boolean hasSkill(String id) { return skills.contains(id); }

    public boolean unlockSkill(String id, int cost) {
        if (hasSkill(id) || skillPoints < cost) return false;
        skillPoints -= cost;
        skills.add(id);
        return true;
    }

    // ---------- Getters / setters ----------

    public int getLevel() { return level; }
    public int getXp() { return xp; }
    public int getSkillPoints() { return skillPoints; }
    public String getQuirk() { return quirk; }
    public List<String> getSkills() { return skills; }

    public void setQuirk(String quirk) { this.quirk = quirk; }

    /** Usado por el cliente al recibir la sincronización del servidor. */
    public void applySync(int level, int xp, int skillPoints, String quirk, List<String> skills, double energy) {
        this.level = level;
        this.xp = xp;
        this.skillPoints = skillPoints;
        this.quirk = quirk;
        this.skills.clear();
        this.skills.addAll(skills);
        this.energy = energy;
    }
}
