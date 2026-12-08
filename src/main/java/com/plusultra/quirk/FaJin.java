package com.plusultra.quirk;

import com.plusultra.data.PlayerData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Fa Jin: energia cinetica. La barra se carga con el MOVIMIENTO del jugador, de forma consecutiva:
 *  - agacharte varias veces (+8% cada vez),
 *  - golpear el aire con la mano (+6%),
 *  - correr (+5% cada medio segundo).
 * Si pasas 1.5 s sin moverte asi, la barra se descarga sola.
 * La siguiente habilidad de Deku consume la carga y sale mas potente (hasta +100%); con el Latigo Negro
 * se convierte en un gran impulso. Usar la habilidad Fa Jin suelta la carga como un golpe enorme.
 */
public final class FaJin {
    private FaJin() {}

    private static final String CHARGE = "fj_c";
    private static final String LAST = "fj_last";
    private static final String SNEAK = "fj_sn";
    private static final String SWING = "fj_sw";
    /** Marca con el tick en que se apaga solo el modo cargando (0 / ausente = desarmado). */
    private static final String ARMED = "fj_on";
    private static final int ARM_TICKS = 600;

    public static boolean armed(PlayerData d, long now) { return d.getMark(ARMED) > now; }

    /** Activa el modo de carga: desde ahora tu movimiento llena la barra. */
    public static void arm(PlayerData d, long now) {
        d.setMark(ARMED, now + ARM_TICKS);
        d.setMark(CHARGE, 0);
        d.setMark(LAST, now);
    }

    public static void disarm(PlayerData d) {
        d.setMark(ARMED, 0);
        d.setMark(CHARGE, 0);
    }

    private static int raw(PlayerData d, String key) {
        long v = d.getMark(key);
        return v < 0 ? 0 : (int) v;
    }

    /** Carga actual de 0.0 a 1.0. */
    public static double charge(PlayerData d) { return Math.min(1000, raw(d, CHARGE)) / 1000.0; }

    public static void clear(PlayerData d) { disarm(d); }

    private static int fajinIdx(Quirk q) {
        for (int i = 0; q != null && i < q.abilities().size(); i++) if (q.ability(i).name().equals("Fa Jin")) return i;
        return -1;
    }

    /** Antes de usar una habilidad: si hay carga, se convierte en bono de poder para esa habilidad. */
    public static void beforeUse(ServerPlayer p, PlayerData d, Quirk q, Ability a) {
        if (q == null || !q.id().equals("one_for_all") || a.name().equals("Fa Jin")) return;
        double c = charge(d);
        if (!armed(d, p.level().getGameTime()) || c < 0.2) return;
        clear(d);
        d.setPowerBoost(c);
        p.displayClientMessage(Component.literal("Fa Jin combinado: +" + (int) (c * 100) + "% de poder")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
    }

    /** Cada tick: detecta los movimientos que cargan la barra y la muestra. */
    public static void tick(ServerPlayer p, PlayerData d) {
        Quirk q = Quirks.get(d.getQuirk());
        if (q == null || !q.id().equals("one_for_all")) return;
        int idx = fajinIdx(q);
        if (idx < 0 || !q.ability(idx).unlockedFor(d)) return;

        long now = p.level().getGameTime();
        boolean sneak = p.isShiftKeyDown();
        boolean sneakEdge = sneak && raw(d, SNEAK) == 0;
        d.setMark(SNEAK, sneak ? 1 : 0);
        boolean swing = p.swinging;
        boolean swingEdge = swing && raw(d, SWING) == 0;
        d.setMark(SWING, swing ? 1 : 0);

        if (!armed(d, now)) {
            if (d.getMark(ARMED) > 0) disarm(d); // se agoto el tiempo sin usarlo
            return;
        }

        int before = raw(d, CHARGE);
        int c = before;
        if (sneakEdge) c += 80;
        if (swingEdge) c += 60;
        if (p.isSprinting() && p.tickCount % 10 == 0) c += 50;

        if (c > before) {
            d.setMark(LAST, now);
            d.setMark(ARMED, now + ARM_TICKS);
        } else if (c > 0 && now - Math.max(0, d.getMark(LAST)) > 30) {
            c = Math.max(0, c - 15);
        }
        c = Math.min(1000, c);
        d.setMark(CHARGE, c);

        if (p.tickCount % 4 == 0) {
            int filled = Math.round(c / 100f);
            StringBuilder bar = new StringBuilder();
            for (int i = 0; i < 10; i++) bar.append(i < filled ? '|' : '.');
            p.displayClientMessage(Component.literal("FA JIN  [" + bar + "]  " + filled * 10 + "%")
                    .withStyle(filled >= 10 ? ChatFormatting.GREEN : ChatFormatting.DARK_GREEN), true);
        }
    }
}
