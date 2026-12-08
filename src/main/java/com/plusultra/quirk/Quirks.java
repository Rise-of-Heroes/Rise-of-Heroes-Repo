package com.plusultra.quirk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Registro de todos los quirks. Para agregar uno nuevo: crear su Quirk y sumarlo en la lista de abajo. */
public class Quirks {
    private static final Map<String, Quirk> BY_ID = new LinkedHashMap<>();
    public static final List<Quirk> ALL = new ArrayList<>();

    static {
        // Requisitos: REQ[i] = indice de la tecnica que hay que dominar (usarla 10 veces) para desbloquear la i. -1 = ninguno.
        add(DekuQuirk.create(), new int[]{-1, 0, 1, 1, 0, 2, 4, -1, 1, 8, 1, 3, 2});
        add(ShotoQuirk.create(), new int[]{-1, -1, 0, 1, 0, 4, 3, 5, 6, 3, 7});
        add(KatsukiQuirk.create(), new int[]{-1, 0, 0, 1, 0, 1, 2, 1, 6, 5});
        for (Quirk q : OtherQuirks.all()) add(q, new int[]{-1, 0, 0, 1, 2, 4});
        for (Quirk q : HeroVillainQuirks.all()) add(q, new int[]{-1, 0, 0, 1, 2, 4});
    }

    /** Registra el quirk aplicando su arbol de requisitos entre tecnicas. */
    private static void add(Quirk q, int[] req) {
        List<Ability> list = new ArrayList<>();
        for (int i = 0; i < q.abilities().size(); i++) {
            Ability a = q.abilities().get(i);
            list.add(i < req.length && req[i] >= 0 ? a.after(req[i]) : a);
        }
        Quirk built = new Quirk(q.id(), q.name(), q.shortName(), q.description(), list);
        BY_ID.put(built.id(), built);
        ALL.add(built);
    }

    public static Quirk get(String id) { return BY_ID.get(id); }

    public static List<String> ids() { return new ArrayList<>(BY_ID.keySet()); }
}
