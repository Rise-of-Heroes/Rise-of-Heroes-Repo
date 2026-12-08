package com.plusultra.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.plusultra.quirk.Ability;
import com.plusultra.quirk.Skills;
import com.plusultra.quirk.Strain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Todo el progreso de un jugador.
 * Se guarda en disco: level, xp, skillPoints, quirk, skills, awakened, karma, loadout.
 * Temporal (no se guarda): energy, cooldowns, strain (sobrecarga), modos activos y cargas.
 */
public class PlayerData {
    /** Nivel maximo sin despertar. Al despertar el quirk el limite sube a AWAKENED_MAX_LEVEL. */
    public static final int MAX_LEVEL = 100;
    public static final int AWAKENED_MAX_LEVEL = 150;
    /** Nivel minimo para poder despertar el quirk. */
    public static final int AWAKEN_LEVEL = 20;
    public static final int KARMA_LIMIT = 1000;
    public static final double STRAIN_MAX = 100;
    /** Cantidad de habilidades equipadas a la vez (teclas Z, X, C, V, B, N). */
    public static final int SLOTS = 6;
    /** Maximo de habilidades por quirk (limite de la sincronizacion). */
    public static final int MAX_ABILITIES = 16;

    public static final Codec<PlayerData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("level", 1).forGetter(PlayerData::getLevel),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(PlayerData::getXp),
            Codec.INT.optionalFieldOf("skill_points", 0).forGetter(PlayerData::getSkillPoints),
            Codec.STRING.optionalFieldOf("quirk", "").forGetter(PlayerData::getQuirk),
            Codec.STRING.listOf().optionalFieldOf("skills", List.of()).forGetter(PlayerData::getSkills),
            Codec.BOOL.optionalFieldOf("awakened", false).forGetter(PlayerData::isAwakened),
            Codec.INT.optionalFieldOf("karma", 0).forGetter(PlayerData::getKarma),
            Codec.INT.listOf().optionalFieldOf("loadout", List.of()).forGetter(PlayerData::getLoadout),
            Codec.INT.listOf().optionalFieldOf("uses", List.of()).forGetter(PlayerData::getUsesList),
            Codec.STRING.listOf().optionalFieldOf("achievements", List.of()).forGetter(PlayerData::getAchievements),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("villages", Map.of()).forGetter(PlayerData::getVillages)
    ).apply(i, PlayerData::new));

    private int level;
    private int xp;
    private int skillPoints;
    private String quirk;
    private final List<String> skills;
    private boolean awakened;
    private int karma;
    /** loadout[slot] = indice de la habilidad (en la lista del quirk) equipada en ese slot. */
    private final int[] loadout = new int[SLOTS];
    /** uses[i] = veces que se uso la habilidad i del quirk (sirve para dominarla y desbloquear otras). */
    private final int[] uses = new int[MAX_ABILITIES];

    private final List<String> achievements = new ArrayList<>();
    /** Reputacion por aldea (-100 a 100). La clave identifica la aldea (ver Villages). */
    private final Map<String, Integer> villages = new HashMap<>();

    // temporales
    /** Para detectar subidas de nivel y cambios de reputacion (-1 / \"\" = sin inicializar). */
    private int lastLevel = -1;
    private String lastKarmaTitle = null;
    private String currentVillage = null;
    private long nextGift = 0;
    private double energy;
    /** Clave: indice de habilidad dentro del quirk. */
    private final Map<Integer, Long> cooldowns = new HashMap<>();
    private final double[] strain = new double[Strain.values().length];
    /** Bit i = el modo activable de la habilidad i esta encendido. */
    private int toggleMask;
    /** Marcas de tiempo para habilidades de dos fases (por ejemplo Fa Jin: cargar y soltar). */
    private final Map<String, Long> marks = new HashMap<>();

    public PlayerData() {
        this(1, 0, 0, "", List.of(), false, 0, List.of(), List.of(), List.of(), Map.of());
    }

    public PlayerData(int level, int xp, int skillPoints, String quirk, List<String> skills,
                      boolean awakened, int karma, List<Integer> loadoutList, List<Integer> usesList,
                      List<String> achievementList, Map<String, Integer> villageMap) {
        this.level = level;
        this.xp = xp;
        this.skillPoints = skillPoints;
        this.quirk = quirk;
        this.skills = new ArrayList<>(skills);
        this.awakened = awakened;
        this.karma = karma;
        setLoadoutFrom(loadoutList);
        setUsesFrom(usesList);
        this.achievements.addAll(achievementList);
        this.villages.putAll(villageMap);
        this.energy = getMaxEnergy();
    }

    // ---------- Nivel y experiencia ----------

    /** XP necesaria para pasar del nivel actual al siguiente. */
    public int xpToNext() {
        return 50 + level * 25;
    }

    /** Suma XP. Devuelve cuantos niveles subio (0 si ninguno). */
    public int getMaxLevel() { return awakened ? AWAKENED_MAX_LEVEL : MAX_LEVEL; }

    public int addXp(int amount) {
        if (level >= getMaxLevel()) return 0;
        xp += amount;
        int gained = 0;
        while (level < getMaxLevel() && xp >= xpToNext()) {
            xp -= xpToNext();
            level++;
            skillPoints++;
            gained++;
        }
        if (level >= getMaxLevel()) xp = 0;
        if (gained > 0) energy = getMaxEnergy();
        return gained;
    }

    // ---------- Bonus de skills ----------

    /** Suma el valor de todas tus skills con ese efecto. */
    public double bonus(Skills.Effect e) {
        double sum = 0;
        for (String id : skills) {
            Skills.Skill s = Skills.get(id);
            if (s != null && s.effect() == e) sum += s.value();
        }
        return sum;
    }

    /** Multiplicador del tiempo de recarga (las skills lo acortan hasta un minimo de 30%). */
    public double cooldownFactor() {
        return Math.max(0.3, 1.0 - bonus(Skills.Effect.COOLDOWN));
    }

    // ---------- Energia ----------

    public double getMaxEnergy() {
        return 100 + (level - 1) * 5 + (hasSkill(Skills.ENERGY_UP) ? 50 : 0) + (awakened ? 100 : 0) + bonus(Skills.Effect.ENERGY);
    }

    public double getEnergy() { return energy; }

    public void setEnergy(double e) { this.energy = Math.max(0, Math.min(e, getMaxEnergy())); }

    public double regenPerTick() {
        return 0.1 + (hasSkill(Skills.REGEN_UP) ? 0.15 : 0) + (awakened ? 0.1 : 0) + bonus(Skills.Effect.REGEN);
    }

    public boolean consumeEnergy(double cost) {
        if (energy < cost) return false;
        energy -= cost;
        return true;
    }

    /** Costo real de una habilidad (la skill Uso eficiente lo reduce 20%). */
    public int energyCost(Ability a) {
        return (int) Math.ceil(a.energyCost() * Math.max(0.3, (hasSkill(Skills.EFFICIENCY) ? 0.8 : 1.0) - bonus(Skills.Effect.COST)));
    }

    /** Multiplicador de dano/efecto de las habilidades. */
    public double powerMultiplier() {
        return 1.0 + (level - 1) * 0.03 + (hasSkill(Skills.POWER_UP) ? 0.25 : 0) + (awakened ? 0.5 : 0) + bonus(Skills.Effect.POWER)
                + comboBonus() + powerBoost;
    }

    // ---------- Combos y cargas ----------

    private int comboCount;
    private long comboUntil;
    private int comboLast = -1;
    /** Bono temporal de poder (por ejemplo la carga de Fa Jin) para la habilidad que se esta usando. */
    private double powerBoost;

    public int getComboCount() { return comboCount; }
    public long getComboUntil() { return comboUntil; }
    public int getComboLast() { return comboLast; }

    public void setCombo(int count, long until, int last) {
        this.comboCount = count;
        this.comboUntil = until;
        this.comboLast = last;
    }

    public void resetCombo() { setCombo(0, 0, -1); }

    /** +7% de poder por cada golpe encadenado a partir del segundo (maximo +50%). */
    public double comboBonus() { return Math.min(0.5, 0.07 * Math.max(0, comboCount - 1)); }

    public double getPowerBoost() { return powerBoost; }
    public void setPowerBoost(double v) { powerBoost = v; }

    // ---------- Sobrecarga ----------

    public double getStrain(Strain s) { return strain[s.ordinal()]; }

    public void setStrain(Strain s, double v) {
        strain[s.ordinal()] = Math.max(0, Math.min(STRAIN_MAX, v));
    }

    /** Suma sobrecarga (los valores positivos se reducen con las skills) o la resta (valores negativos, sin reduccion). */
    public void addStrain(Strain s, double amount) {
        double v = amount > 0 ? amount * strainGain() : amount;
        setStrain(s, getStrain(s) + v);
    }

    /** Multiplicador de sobrecarga acumulada. */
    public double strainGain() {
        return Math.max(0.2, 1.0 - (hasSkill(Skills.CONTROL) ? 0.25 : 0) - (hasSkill(Skills.MASTERY) ? 0.25 : 0)
                - bonus(Skills.Effect.STRAIN));
    }

    /** Se llama cada tick: la sobrecarga baja sola. */
    public void tickStrain() {
        double decay = 0.05 * (hasSkill(Skills.DISSIPATE) ? 2 : 1);
        for (int i = 0; i < strain.length; i++) {
            if (strain[i] > 0) strain[i] = Math.max(0, strain[i] - decay);
        }
    }

    // ---------- Modos activables ----------

    public boolean isToggleActive(int abilityIndex) { return (toggleMask & (1 << abilityIndex)) != 0; }

    public void setToggle(int abilityIndex, boolean on) {
        if (on) toggleMask |= (1 << abilityIndex); else toggleMask &= ~(1 << abilityIndex);
    }

    public int getToggleMask() { return toggleMask; }

    public void setToggleMask(int mask) { this.toggleMask = mask; }

    // ---------- Marcas (habilidades de dos fases) ----------

    public long getMark(String key) { return marks.getOrDefault(key, -1L); }

    public void setMark(String key, long time) { marks.put(key, time); }

    public void clearMark(String key) { marks.remove(key); }

    // ---------- Despertar ----------

    public boolean isAwakened() { return awakened; }

    public void setAwakened(boolean awakened) { this.awakened = awakened; }

    public boolean canAwaken() { return !awakened && level >= AWAKEN_LEVEL; }

    // ---------- Logros y avisos ----------

    public List<String> getAchievements() { return achievements; }

    public boolean hasAchievement(String id) { return achievements.contains(id); }

    /** true si era nuevo. */
    public boolean addAchievement(String id) {
        if (achievements.contains(id)) return false;
        achievements.add(id);
        return true;
    }

    public int getLastLevel() { return lastLevel; }
    public void setLastLevel(int v) { lastLevel = v; }
    public String getLastKarmaTitle() { return lastKarmaTitle; }
    public void setLastKarmaTitle(String v) { lastKarmaTitle = v; }

    // ---------- Reputacion por aldea ----------

    public Map<String, Integer> getVillages() { return villages; }

    public int getVillageRep(String key) { return key == null ? 0 : villages.getOrDefault(key, 0); }

    public int addVillageRep(String key, int delta) {
        int v = Math.max(-100, Math.min(100, getVillageRep(key) + delta));
        villages.put(key, v);
        return v;
    }

    public void setVillageRep(String key, int v) { villages.put(key, Math.max(-100, Math.min(100, v))); }

    public String getCurrentVillage() { return currentVillage; }
    public void setCurrentVillage(String v) { currentVillage = v; }
    public long getNextGift() { return nextGift; }
    public void setNextGift(long t) { nextGift = t; }

    // ---------- Karma ----------

    public int getKarma() { return karma; }

    /** El karma se bloquea al llegar a +-800 (Heroe / Villano): ya no puedes pasarte al otro bando. */
    public static final int KARMA_LOCK_AT = 800;
    /** Piso del karma bloqueado: no puede bajar de +-500 hasta llegar a Heroe Numero 1 / Villano Supremo. */
    public static final int KARMA_LOCK_FLOOR = 500;

    public void addKarma(int amount) {
        karma = Math.max(-KARMA_LIMIT, Math.min(KARMA_LIMIT, karma + amount));
        if (!isKarmaLockEnabled()) return;
        if (karma >= KARMA_LOCK_AT) addAchievement("lock_hero");
        if (karma <= -KARMA_LOCK_AT) addAchievement("lock_villain");
        if (achievements.contains("lock_hero")) karma = Math.max(karma, KARMA_LOCK_FLOOR);
        if (achievements.contains("lock_villain")) karma = Math.min(karma, -KARMA_LOCK_FLOOR);
    }

    /** 1 = camino de heroe bloqueado, -1 = camino de villano bloqueado, 0 = libre. (Se guarda como marca en la lista de logros.) */
    public int getKarmaLock() {
        if (!isKarmaLockEnabled()) return 0;
        return achievements.contains("lock_hero") ? 1 : achievements.contains("lock_villain") ? -1 : 0;
    }

    public boolean isKarmaLockEnabled() { return !achievements.contains("lock_off"); }

    /** Activa o desactiva la opcion del bloqueo de karma. Al desactivarla se libera el bloqueo actual. */
    public void setKarmaLockEnabled(boolean on) {
        if (on) {
            achievements.remove("lock_off");
        } else {
            if (!achievements.contains("lock_off")) achievements.add("lock_off");
            achievements.remove("lock_hero");
            achievements.remove("lock_villain");
        }
    }

    // ---------- Set de movimientos (loadout) ----------

    public int loadoutAt(int slot) { return loadout[slot]; }

    public List<Integer> getLoadout() {
        List<Integer> list = new ArrayList<>();
        for (int v : loadout) list.add(v);
        return list;
    }

    /** Equipa la habilidad idx en el slot. Si ya estaba en otro slot, se intercambian. */
    public void setLoadout(int slot, int idx) {
        if (loadout[slot] == idx) return;
        for (int j = 0; j < SLOTS; j++) {
            if (j != slot && loadout[j] == idx) {
                loadout[j] = loadout[slot];
                break;
            }
        }
        loadout[slot] = idx;
    }

    private void resetLoadout() {
        for (int i = 0; i < SLOTS; i++) loadout[i] = i;
    }

    private void setLoadoutFrom(List<Integer> list) {
        if (list != null && list.size() == SLOTS) {
            for (int i = 0; i < SLOTS; i++) loadout[i] = list.get(i);
        } else {
            resetLoadout();
        }
    }

    // ---------- Usos (dominio de habilidades) ----------

    public int getUses(int idx) { return idx < 0 || idx >= MAX_ABILITIES ? 0 : uses[idx]; }

    public void addUse(int idx) {
        if (idx >= 0 && idx < MAX_ABILITIES && uses[idx] < 9999) uses[idx]++;
    }

    public List<Integer> getUsesList() {
        List<Integer> list = new ArrayList<>();
        for (int v : uses) list.add(v);
        return list;
    }

    private void setUsesFrom(List<Integer> list) {
        java.util.Arrays.fill(uses, 0);
        if (list == null) return;
        for (int i = 0; i < MAX_ABILITIES && i < list.size(); i++) uses[i] = list.get(i);
    }

    // ---------- Cooldowns ----------

    public long cooldownUntil(int abilityIndex) { return cooldowns.getOrDefault(abilityIndex, 0L); }

    public void setCooldown(int abilityIndex, long gameTimeEnd) { cooldowns.put(abilityIndex, gameTimeEnd); }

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

    /** Cambiar de quirk reinicia el set de movimientos, las recargas, los modos y la sobrecarga. */
    public void setQuirk(String quirk) {
        if (!quirk.equals(this.quirk)) {
            resetLoadout();
            cooldowns.clear();
            marks.clear();
            java.util.Arrays.fill(uses, 0);
            toggleMask = 0;
            java.util.Arrays.fill(strain, 0);
        }
        this.quirk = quirk;
    }

    /** Usado por el cliente al recibir la sincronizacion del servidor. */
    public void applySync(int level, int xp, int skillPoints, String quirk, List<String> skills,
                          double energy, boolean awakened, int karma, List<Integer> loadoutList, int toggles,
                          List<Integer> usesList, List<String> achievementList) {
        this.level = level;
        this.xp = xp;
        this.skillPoints = skillPoints;
        this.quirk = quirk;
        this.skills.clear();
        this.skills.addAll(skills);
        this.energy = energy;
        this.awakened = awakened;
        this.karma = karma;
        this.toggleMask = toggles;
        setLoadoutFrom(loadoutList);
        setUsesFrom(usesList);
        this.achievements.clear();
        this.achievements.addAll(achievementList);
    }
}
