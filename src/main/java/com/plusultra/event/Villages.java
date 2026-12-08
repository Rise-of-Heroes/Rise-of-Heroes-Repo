package com.plusultra.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;

import java.util.Optional;

/** Identifica aldeas (por su campana) y traduce la reputacion local a nombres, colores y precios. */
public class Villages {

    /** Clave de la aldea que contiene esa posicion, o null si no hay aldea cerca. */
    public static String keyAt(ServerLevel level, BlockPos pos) {
        Optional<BlockPos> bell = level.getPoiManager().findClosest(
                h -> h.is(PoiTypes.MEETING), pos, 48, PoiManager.Occupancy.ANY);
        if (bell.isPresent()) return level.dimension().location() + "@" + bell.get().asLong();
        // Aldea sin campana: se agrupa por zonas de 64x64 si hay aldeanos cerca
        if (!level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(24)).isEmpty()) {
            return level.dimension().location() + "~" + (pos.getX() >> 6) + "," + (pos.getZ() >> 6);
        }
        return null;
    }

    /** Rangos de la aldea: lado malo (Ladron, Amenaza, Hostil, Buscado), Neutral, lado bueno (Amable, Amigo, Heroe local, Heroe de la aldea). */
    public static String label(int rep) {
        if (rep <= -80) return "Buscado";
        if (rep <= -60) return "Hostil";
        if (rep <= -40) return "Amenaza";
        if (rep <= -20) return "Ladron";
        if (rep < 20) return "Neutral";
        if (rep < 40) return "Amable";
        if (rep < 60) return "Amigo";
        if (rep < 80) return "Heroe local";
        return "Heroe de la aldea";
    }

    public static int color(int rep) {
        if (rep <= -80) return 0xB71C1C;
        if (rep <= -60) return 0xFF5555;
        if (rep <= -40) return 0xFF8A50;
        if (rep <= -20) return 0xFFC107;
        if (rep < 20) return 0xCCCCCC;
        if (rep < 40) return 0xC5E1A5;
        if (rep < 60) return 0x66BB6A;
        if (rep < 80) return 0x26C6DA;
        return 0xFFD54F;
    }

    /** Cambio de precio (0.25 = +25%, -0.1 = -10%) segun reputacion local y nivel de karma heroico. */
    public static double priceFactor(int rep, int karmaTier) {
        if (rep <= -20) return 0.25 + (-rep - 20) / 80.0 * 0.75;
        if (rep >= 20) return -(0.08 + (rep - 20) / 80.0 * 0.17) - 0.02 * Math.max(0, karmaTier);
        return 0;
    }
}
