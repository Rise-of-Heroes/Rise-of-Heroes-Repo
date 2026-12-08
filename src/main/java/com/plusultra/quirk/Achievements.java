package com.plusultra.quirk;

import com.plusultra.PlusUltra;
import com.plusultra.data.PlayerData;
import com.plusultra.data.Titles;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.LinkedHashMap;
import java.util.Map;

/** Logros propios del mod. Se revisan cada segundo; algunos se otorgan al instante desde un evento. */
public class Achievements {
    public record Achievement(String id, String name, String description) {}

    public static final Map<String, Achievement> ALL = new LinkedHashMap<>();

    static {
        reg("first_quirk", "Primer paso", "Elige tu quirk.");
        reg("lvl5", "Aprendiz de heroe", "Llega al nivel 5.");
        reg("lvl10", "Heroe en practica", "Llega al nivel 10.");
        reg("lvl25", "Profesional", "Llega al nivel 25.");
        reg("lvl50", "Elite", "Llega al nivel 50.");
        reg("lvl100", "Plus Ultra!", "Llega al nivel maximo (100).");
        reg("toggle", "Modo activado", "Enciende un modo de tu quirk.");
        reg("mastery", "Dominio", "Domina una tecnica (usala 10 veces).");
        reg("mastery3", "Maestro", "Domina 3 tecnicas.");
        reg("skill1", "Mejorando", "Compra tu primera skill.");
        reg("skill6", "Arbol de poder", "Ten 6 skills.");
        reg("overload", "Demasiado lejos", "Provoca una sobrecarga.");
        reg("swing", "Columpio", "Cuelgate de un bloque con un latigo o lengua.");
        reg("awakened", "Despertar", "Despierta tu quirk.");
        reg("arsenal", "Arsenal completo", "Desbloquea todas las tecnicas de tu quirk.");
        reg("hero", "Heroe de la gente", "Llega a la reputacion de Heroe.");
        reg("no1", "Heroe Numero 1", "Llega a karma 1000.");
        reg("villain", "Camino oscuro", "Llega a la reputacion de Villano.");
        reg("supreme", "Villano Supremo", "Llega a karma -1000.");
        reg("thief", "Manos largas", "Intenta robarle a un aldeano.");
        reg("kh2", "Guardian de la ciudad", "Llega a karma 250 (Guardian).");
        reg("kh3", "Campeon del pueblo", "Llega a karma 500 (Campeon).");
        reg("kh4", "Heroe profesional", "Llega a karma 800 (Heroe): tu camino se fija.");
        reg("kv2", "Forajido", "Llega a karma -250 (Forajido).");
        reg("kv3", "Infame", "Llega a karma -500 (Infame).");
        reg("kv4", "Villano temido", "Llega a karma -800 (Villano): tu camino se fija.");
        reg("lvl150", "Mas alla del limite", "Llega al nivel 150 con el quirk despertado.");
        reg("combo", "Encadenando", "Encadena 5 habilidades distintas en un combo.");
        reg("friend", "Amigo del pueblo", "Una aldea que te venera te hace un regalo.");
    }

    private static void reg(String id, String name, String desc) { ALL.put(id, new Achievement(id, name, desc)); }

    /** Otorga el logro como advancement de Minecraft (sale en el menu de logros de siempre, con su aviso). */
    public static void grant(ServerPlayer p, PlayerData d, String id) {
        if (!ALL.containsKey(id) || !d.addAchievement(id)) return;
        MinecraftServer server = p.getServer();
        if (server == null) return;
        AdvancementHolder root = server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "root"));
        if (root != null) p.getAdvancements().award(root, "done");
        AdvancementHolder adv = server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, id));
        if (adv != null) p.getAdvancements().award(adv, "done");
    }

    /** Revisa los logros basados en el estado del jugador. */
    public static void check(ServerPlayer p, PlayerData d) {
        Quirk q = Quirks.get(d.getQuirk());
        if (q != null) grant(p, d, "first_quirk");
        int lv = d.getLevel();
        if (lv >= 5) grant(p, d, "lvl5");
        if (lv >= 10) grant(p, d, "lvl10");
        if (lv >= 25) grant(p, d, "lvl25");
        if (lv >= 50) grant(p, d, "lvl50");
        if (lv >= PlayerData.MAX_LEVEL) grant(p, d, "lvl100");
        if (d.isAwakened()) grant(p, d, "awakened");
        if (!d.getSkills().isEmpty()) grant(p, d, "skill1");
        if (d.getSkills().size() >= 6) grant(p, d, "skill6");
        int masters = 0;
        for (int i = 0; i < PlayerData.MAX_ABILITIES; i++) if (d.getUses(i) >= Ability.MASTERY_USES) masters++;
        if (masters >= 1) grant(p, d, "mastery");
        if (masters >= 3) grant(p, d, "mastery3");
        if (q != null) {
            boolean all = true;
            for (Ability a : q.abilities()) if (!a.unlockedFor(d)) { all = false; break; }
            if (all) grant(p, d, "arsenal");
        }
        int k = d.getKarma();
        if (Titles.isHero(k)) grant(p, d, "hero");
        if (k >= 1000) grant(p, d, "no1");
        if (Titles.isVillain(k)) grant(p, d, "villain");
        if (k <= -1000) grant(p, d, "supreme");
        if (k >= 250) grant(p, d, "kh2");
        if (k >= 500) grant(p, d, "kh3");
        if (k >= 800) grant(p, d, "kh4");
        if (k <= -250) grant(p, d, "kv2");
        if (k <= -500) grant(p, d, "kv3");
        if (k <= -800) grant(p, d, "kv4");
        if (lv >= 150) grant(p, d, "lvl150");
        if (d.getComboCount() >= 5) grant(p, d, "combo");
    }
}
