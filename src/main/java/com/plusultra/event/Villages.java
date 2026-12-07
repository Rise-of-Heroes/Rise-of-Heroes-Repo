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

    public static String label(int rep) {
        if (rep <= -60) return "Hostil";
        if (rep <= -20) return "Desconfiada";
        if (rep < 20) return "Neutral";
        if (rep < 60) return "Amigable";
        return "Te veneran";
    }

    public static int color(int rep) {
        if (rep <= -60) return 0xFF5555;
        if (rep <= -20) return 0xFFAA00;
        if (rep < 20) return 0xCCCCCC;
        if (rep < 60) return 0x55FF55;
        return 0xFFD54F;
    }

    /** Cambio de precio (0.25 = +25%, -0.1 = -10%) segun reputacion local y nivel de karma heroico. */
    public static double priceFactor(int rep, int karmaTier) {
        if (rep <= -20) return 0.25 + (-rep - 20) / 80.0 * 0.75;
        if (rep >= 20) return -(0.08 + (rep - 20) / 80.0 * 0.17) - 0.02 * Math.max(0, karmaTier);
        return 0;
    }
}
