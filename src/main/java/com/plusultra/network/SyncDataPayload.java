package com.plusultra.network;

import com.plusultra.PlusUltra;
import com.plusultra.data.PlayerData;
import com.plusultra.quirk.Strain;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Servidor -> cliente: copia de los datos del jugador (para el HUD y el menu).
 * strain: sobrecarga por tipo (indice = Strain.ordinal()). cooldowns: ticks restantes por indice de habilidad.
 */
public record SyncDataPayload(int level, int xp, int skillPoints, String quirk, List<String> skills,
                              double energy, boolean awakened, int karma, List<Integer> loadout,
                              int[] strain, int[] cooldowns, int toggles, List<Integer> uses, List<String> achievements) implements CustomPacketPayload {

    /** Maximo de habilidades por quirk que se sincronizan. */
    public static final int MAX_ABILITIES = PlayerData.MAX_ABILITIES;

    public static final Type<SyncDataPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "sync_data"));

    private static final StreamCodec<ByteBuf, List<String>> STRINGS =
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list());
    private static final StreamCodec<ByteBuf, List<Integer>> INTS =
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list());

    // Codec manual porque StreamCodec.composite solo llega a 6 campos.
    public static final StreamCodec<ByteBuf, SyncDataPayload> STREAM_CODEC = new StreamCodec<ByteBuf, SyncDataPayload>() {
        @Override
        public SyncDataPayload decode(ByteBuf buf) {
            int level = ByteBufCodecs.VAR_INT.decode(buf);
            int xp = ByteBufCodecs.VAR_INT.decode(buf);
            int skillPoints = ByteBufCodecs.VAR_INT.decode(buf);
            String quirk = ByteBufCodecs.STRING_UTF8.decode(buf);
            List<String> skills = new ArrayList<>(STRINGS.decode(buf));
            double energy = ByteBufCodecs.DOUBLE.decode(buf);
            boolean awakened = ByteBufCodecs.BOOL.decode(buf);
            int karma = ByteBufCodecs.VAR_INT.decode(buf);
            List<Integer> loadout = new ArrayList<>(INTS.decode(buf));
            int[] strain = new int[Strain.values().length];
            for (int i = 0; i < strain.length; i++) strain[i] = ByteBufCodecs.VAR_INT.decode(buf);
            int[] cooldowns = new int[MAX_ABILITIES];
            for (int i = 0; i < cooldowns.length; i++) cooldowns[i] = ByteBufCodecs.VAR_INT.decode(buf);
            int toggles = ByteBufCodecs.VAR_INT.decode(buf);
            List<Integer> uses = new ArrayList<>(INTS.decode(buf));
            List<String> ach = new ArrayList<>(STRINGS.decode(buf));
            return new SyncDataPayload(level, xp, skillPoints, quirk, skills, energy, awakened, karma,
                    loadout, strain, cooldowns, toggles, uses, ach);
        }

        @Override
        public void encode(ByteBuf buf, SyncDataPayload p) {
            ByteBufCodecs.VAR_INT.encode(buf, p.level());
            ByteBufCodecs.VAR_INT.encode(buf, p.xp());
            ByteBufCodecs.VAR_INT.encode(buf, p.skillPoints());
            ByteBufCodecs.STRING_UTF8.encode(buf, p.quirk());
            STRINGS.encode(buf, p.skills());
            ByteBufCodecs.DOUBLE.encode(buf, p.energy());
            ByteBufCodecs.BOOL.encode(buf, p.awakened());
            ByteBufCodecs.VAR_INT.encode(buf, p.karma());
            INTS.encode(buf, p.loadout());
            for (int v : p.strain()) ByteBufCodecs.VAR_INT.encode(buf, v);
            for (int v : p.cooldowns()) ByteBufCodecs.VAR_INT.encode(buf, v);
            ByteBufCodecs.VAR_INT.encode(buf, p.toggles());
            INTS.encode(buf, p.uses());
            STRINGS.encode(buf, p.achievements());
        }
    };

    public static SyncDataPayload from(PlayerData d, long now) {
        int[] strain = new int[Strain.values().length];
        for (Strain s : Strain.values()) strain[s.ordinal()] = (int) Math.round(d.getStrain(s));
        int[] cooldowns = new int[MAX_ABILITIES];
        for (int i = 0; i < MAX_ABILITIES; i++) {
            cooldowns[i] = (int) Math.max(0, d.cooldownUntil(i) - now);
        }
        return new SyncDataPayload(d.getLevel(), d.getXp(), d.getSkillPoints(), d.getQuirk(),
                List.copyOf(d.getSkills()), d.getEnergy(), d.isAwakened(), d.getKarma(),
                d.getLoadout(), strain, cooldowns, d.getToggleMask(), d.getUsesList(),
                List.copyOf(d.getAchievements()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
