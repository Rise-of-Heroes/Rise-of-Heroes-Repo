package com.plusultra.client;

import com.plusultra.PlusUltra;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.data.Titles;
import com.plusultra.network.ActionPayload;
import com.plusultra.quirk.Ability;
import com.plusultra.quirk.Achievements;
import com.plusultra.quirk.Quirk;
import com.plusultra.quirk.Quirks;
import com.plusultra.quirk.Skills;
import com.plusultra.quirk.Strain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu del quirk (tecla K o boton en el inventario). Minimalista: panel translucido, sin oscurecer el mundo.
 * Pestana Tecnicas: habilidades, requisitos (dominar otra tecnica) y teclas. Pestana Skills: pasivas generales y unicas.
 */
public class QuirkScreen extends Screen {
    private static final int PW = 360;
    private static final int PH = 214;
    private static final int ROWS = 4;
    private static final int SKILL_ROWS = 6;

    private static final int PANEL = 0xB0101018;
    private static final int LINE = 0xFF3A3F55;
    private static final int ACCENT = 0xFFFFC107;

    private int left;
    private int top;
    private int tab = 0;
    private int page = 0;
    private String lastSignature = "";

    public QuirkScreen() {
        super(Component.literal("Quirk"));
    }

    private PlayerData data() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? new PlayerData() : mc.player.getData(ModAttachments.PLAYER_DATA);
    }

    private static String signature(PlayerData d) {
        return d.getLoadout() + "|" + d.getSkills() + "|" + d.getSkillPoints() + "|" + d.getLevel()
                + "|" + d.isAwakened() + "|" + d.getQuirk() + "|" + d.getToggleMask() + "|" + d.getUsesList() + "|" + d.getAchievements();
    }

    private static ResourceLocation tex(String id) {
        return ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "textures/gui/quirk/" + id + ".png");
    }

    /** Skills visibles para el quirk actual: primero las unicas, luego las generales. */
    private static List<Skills.Skill> visibleSkills(PlayerData d) {
        List<Skills.Skill> list = new ArrayList<>();
        for (Skills.Skill s : Skills.ALL.values()) if (!s.quirk().isEmpty() && s.availableFor(d.getQuirk())) list.add(s);
        for (Skills.Skill s : Skills.ALL.values()) if (s.quirk().isEmpty() && (!s.awakenedOnly() || d.isAwakened())) list.add(s);
        return list;
    }

    // ---------------- Widgets ----------------

    @Override
    protected void init() {
        left = (width - PW) / 2;
        top = Math.max(4, (height - PH) / 2);
        PlayerData d = data();

        int ty = top + 44;
        addRenderableWidget(Button.builder(Component.literal(tab == 0 ? "> Tecnicas" : "Tecnicas"), b -> {
            tab = 0; page = 0; rebuildWidgets();
        }).bounds(left + 8, ty, 66, 14).build());
        addRenderableWidget(Button.builder(Component.literal(tab == 1 ? "> Skills" : "Skills"), b -> {
            tab = 1; page = 0; rebuildWidgets();
        }).bounds(left + 78, ty, 54, 14).build());
        if (d.canAwaken()) {
            addRenderableWidget(Button.builder(Component.literal("Despertar!"),
                    b -> PacketDistributor.sendToServer(new ActionPayload(ActionPayload.AWAKEN, 0, 0, "")))
                    .bounds(left + PW - 124, ty, 66, 14).build());
        }
        addRenderableWidget(Button.builder(Component.literal("X"), b -> onClose())
                .bounds(left + PW - 26, ty, 18, 14).build());

        Quirk q = Quirks.get(d.getQuirk());
        if (q != null) {
            if (tab == 0) initTechniques(q, d); else if (tab == 1) initSkills(d);
        }
        lastSignature = signature(d);
    }

    private int contentTop() { return top + 62; }

    private void pager(int pages) {
        if (pages <= 1) return;
        Button prev = Button.builder(Component.literal("<"), b -> { page--; rebuildWidgets(); })
                .bounds(left + PW / 2 - 40, top + PH - 18, 20, 13).build();
        prev.active = page > 0;
        Button next = Button.builder(Component.literal(">"), b -> { page++; rebuildWidgets(); })
                .bounds(left + PW / 2 + 20, top + PH - 18, 20, 13).build();
        next.active = page < pages - 1;
        addRenderableWidget(prev);
        addRenderableWidget(next);
    }

    private void initTechniques(Quirk q, PlayerData d) {
        List<Ability> list = q.abilities();
        int pages = Math.max(1, (list.size() + ROWS - 1) / ROWS);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int r = 0; r < ROWS; r++) {
            int i = page * ROWS + r;
            if (i >= list.size()) break;
            boolean unlocked = list.get(i).unlockedFor(d);
            int ry = contentTop() + r * 28;
            for (int j = 0; j < PlayerData.SLOTS; j++) {
                final int slot = j;
                final int idx = i;
                boolean here = d.loadoutAt(slot) == idx;
                String label = PlusUltraClient.keyLabel(slot);
                Button b = Button.builder(Component.literal(here ? "[" + label + "]" : label),
                        btn -> PacketDistributor.sendToServer(new ActionPayload(ActionPayload.EQUIP, slot, idx, "")))
                        .bounds(left + PW - 8 - (PlayerData.SLOTS - j) * 21, ry + 6, 20, 14).build();
                b.active = unlocked && !here;
                addRenderableWidget(b);
            }
        }
        pager(pages);
    }

    private void initSkills(PlayerData d) {
        List<Skills.Skill> list = visibleSkills(d);
        int pages = Math.max(1, (list.size() + SKILL_ROWS - 1) / SKILL_ROWS);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int r = 0; r < SKILL_ROWS; r++) {
            int i = page * SKILL_ROWS + r;
            if (i >= list.size()) break;
            Skills.Skill s = list.get(i);
            if (d.hasSkill(s.id())) continue;
            final String id = s.id();
            boolean preOk = s.requires().isEmpty() || d.hasSkill(s.requires());
            Button b = Button.builder(Component.literal("Comprar"),
                    btn -> PacketDistributor.sendToServer(new ActionPayload(ActionPayload.BUY_SKILL, 0, 0, id)))
                    .bounds(left + PW - 62, contentTop() + r * 21 + 2, 54, 15).build();
            b.active = preOk && d.getLevel() >= s.minLevel() && d.getSkillPoints() >= s.cost();
            addRenderableWidget(b);
        }
        pager(pages);
    }

    @Override
    public void tick() {
        if (Minecraft.getInstance().player == null) {
            onClose();
            return;
        }
        if (!signature(data()).equals(lastSignature)) rebuildWidgets();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    // ---------------- Dibujo ----------------

    /** Sin fondo: el mundo se sigue viendo. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) { }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(left, top, left + PW, top + PH, PANEL);
        GuiStyle.para(g, left, top, PW - 14, 3, 6, ACCENT);
        GuiStyle.para(g, left + PW - 10, top, 10, 3, 6, GuiStyle.CYAN);
        frame(g, left, top, PW, PH, LINE);

        PlayerData d = data();
        Quirk q = Quirks.get(d.getQuirk());
        drawHeader(g, q, d);

        if (tab == 2) {
            drawAchievements(g, d);
        } else if (q == null) {
            g.drawString(font, "Aun no tienes quirk. Cierra y pulsa K para elegir.", left + 10, top + 90, 0xFFFFFFFF, true);
        } else if (tab == 0) {
            drawTechniques(g, q, d);
        } else {
            drawSkills(g, d);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawHeader(GuiGraphics g, Quirk q, PlayerData d) {
        int ix = left + 8, iy = top + 7;
        if (q != null) {
            g.blit(tex(q.id()), ix, iy, 32, 32, 0, 0, 256, 256, 256, 256);
            frame(g, ix, iy, 32, 32, LINE);
        } else {
            g.fill(ix, iy, ix + 32, iy + 32, 0xFF14141E);
            frame(g, ix, iy, 32, 32, LINE);
        }
        int tx = ix + 40;
        int rank = 0xFF000000 | Titles.levelRankColor(d.getLevel());
        String name = q == null ? "Sin quirk" : q.name();
        GuiStyle.label(g, font, name.toUpperCase(), tx, top + 7, d.isAwakened() ? ACCENT : 0xFFFFFFFF);
        g.drawString(font, "Nv." + d.getLevel() + " " + Titles.levelRank(d.getLevel())
                + (d.isAwakened() ? "  [DESPERTADO]" : ""), tx, top + 18, rank, true);

        // Barras: XP y energia
        int bw = 120;
        int bx = left + PW - 8 - bw;
        double xpFrac = d.getLevel() >= d.getMaxLevel() ? 1 : Math.min(1, (double) d.getXp() / d.xpToNext());
        GuiStyle.bar(g, bx, top + 8, bw, 5, 3, xpFrac, 0xFFFFFFFF, 0xFFBBD7FF, 0xFF101820);
        g.drawString(font, "XP", bx - 14, top + 7, 0xFF9AA0B5, false);
        double maxE = Math.max(1, d.getMaxEnergy());
        double eFrac = Math.max(0, Math.min(1, d.getEnergy() / maxE));
        GuiStyle.bar(g, bx, top + 16, bw, 7, 4, eFrac, d.isAwakened() ? 0xFFFFE680 : 0xFFB8F23C,
                d.isAwakened() ? 0xFFE09A00 : 0xFF2E9E1A, 0xFF101820);
        GuiStyle.paraOutline(g, bx, top + 16, bw, 7, 4, 0xFF000000);
        g.drawString(font, "EN", bx - 14, top + 16, 0xFF9AA0B5, false);

        int karma = d.getKarma();
        String k = Titles.karmaTitle(karma);
        g.drawString(font, k, tx, top + 29, 0xFF000000 | Titles.karmaColor(karma), true);
        String pts = "Puntos: " + d.getSkillPoints();
        g.drawString(font, pts, bx + bw - font.width(pts), top + 28, d.getSkillPoints() > 0 ? 0xFFFFD700 : 0xFF8A8A8A, true);
        g.fill(left + 8, top + 41, left + PW - 8, top + 42, LINE);
    }

    private void drawTechniques(GuiGraphics g, Quirk q, PlayerData d) {
        legend(g, "* = despertar  MODO = on/off");
        List<Ability> list = q.abilities();
        int pages = Math.max(1, (list.size() + ROWS - 1) / ROWS);
        for (int r = 0; r < ROWS; r++) {
            int i = page * ROWS + r;
            if (i >= list.size()) break;
            Ability a = list.get(i);
            int ry = contentTop() + r * 28;
            boolean unlocked = a.unlockedFor(d);
            boolean equipped = d.getLoadout().contains(i);
            int rowRight = left + PW - 8 - PlayerData.SLOTS * 21 - 4;

            GuiStyle.para(g, left + 8, ry, PW - 21, 26, 5, unlocked ? 0xA0304668 : 0xA03A2020, unlocked ? 0xA0101828 : 0xA0180C0C);
            GuiStyle.para(g, left + 8, ry, 4, 26, 5, equipped ? ACCENT : (unlocked ? GuiStyle.CYAN : 0xFF8A3A3A));

            String title = a.name() + (a.isToggle() ? (d.isToggleActive(i) ? "  [ON]" : "  [MODO]") : "")
                    + (a.awakenedOnly() ? " *" : "");
            g.drawString(font, title, left + 14, ry + 3,
                    d.isToggleActive(i) ? 0xFF7CFC00 : (unlocked ? 0xFFFFFFFF : 0xFF998888), true);
            Strain st = a.effectiveStrain();
            if (st != Strain.NONE) {
                g.drawString(font, st.shortLabel, left + 18 + font.width(title), ry + 3, 0xFF000000 | st.color, true);
            }
            String req = a.requirement();
            g.drawString(font, req, rowRight - font.width(req), ry + 3, a.levelOk(d) ? 0xFF7CFC00 : 0xFFFF6666, true);

            String sub;
            int subColor = 0xFFBBBBBB;
            if (a.requires() >= 0 && d.getUses(a.requires()) < Ability.MASTERY_USES) {
                Ability pre = q.ability(a.requires());
                sub = "Dominar " + (pre == null ? "?" : pre.name()) + ": " + d.getUses(a.requires()) + "/" + Ability.MASTERY_USES;
                subColor = 0xFFFF8A65;
            } else {
                sub = a.description();
            }
            g.drawString(font, font.plainSubstrByWidth(sub, rowRight - left - 18), left + 14, ry + 14, subColor, false);
        }

        if (pages > 1) {
            String pg = (page + 1) + "/" + pages;
            g.drawString(font, pg, left + PW / 2 - font.width(pg) / 2, top + PH - 16, 0xFFFFFFFF, true);
        }
        sobrecarga(g, d);
    }

    private void sobrecarga(GuiGraphics g, PlayerData d) {
        int sx = left + 8;
        int sy = top + PH - 16;
        g.drawString(font, "Sobrecarga:", sx, sy, 0xFF9AA0B5, true);
        sx += font.width("Sobrecarga:") + 5;
        boolean any = false;
        for (Strain s : Strain.values()) {
            if (s == Strain.NONE) continue;
            double v = d.getStrain(s);
            if (v < 1) continue;
            any = true;
            String t = s.shortLabel + " " + (int) v + "%";
            g.drawString(font, t, sx, sy, 0xFF000000 | s.color, true);
            sx += font.width(t) + 6;
        }
        if (!any) g.drawString(font, "ninguna", sx, sy, 0xFF7CFC00, true);
    }

    private void legend(GuiGraphics g, String text) {
        g.drawString(font, text, left + PW - 8 - font.width(text), top + PH - 16, 0xFF6C7186, false);
    }

    private void drawAchievements(GuiGraphics g, PlayerData d) {
        List<Achievements.Achievement> list = new ArrayList<>(Achievements.ALL.values());
        int pages = Math.max(1, (list.size() + SKILL_ROWS - 1) / SKILL_ROWS);
        page = Math.max(0, Math.min(page, pages - 1));
        String count = d.getAchievements().size() + "/" + list.size();
        legend(g, "Logros " + count);
        for (int r = 0; r < SKILL_ROWS; r++) {
            int i = page * SKILL_ROWS + r;
            if (i >= list.size()) break;
            Achievements.Achievement a = list.get(i);
            boolean got = d.hasAchievement(a.id());
            int ry = contentTop() + r * 21;
            g.fill(left + 8, ry, left + PW - 8, ry + 19, got ? 0x80403A10 : 0x60181820);
            g.fill(left + 8, ry, left + 10, ry + 19, got ? ACCENT : 0xFF3A3F55);
            g.drawString(font, (got ? "* " : "? ") + a.name(), left + 14, ry + 1, got ? 0xFFFFD54F : 0xFF7A7F95, true);
            g.drawString(font, font.plainSubstrByWidth(a.description(), PW - 40), left + 14, ry + 10,
                    got ? 0xFFCCCCCC : 0xFF6C7186, false);
        }
        if (pages > 1) {
            String pg = (page + 1) + "/" + pages;
            g.drawString(font, pg, left + PW / 2 - font.width(pg) / 2, top + PH - 16, 0xFFFFFFFF, true);
        }
    }

    private void drawSkills(GuiGraphics g, PlayerData d) {
        List<Skills.Skill> list = visibleSkills(d);
        int pages = Math.max(1, (list.size() + SKILL_ROWS - 1) / SKILL_ROWS);
        legend(g, "UNICA = tu quirk");
        for (int r = 0; r < SKILL_ROWS; r++) {
            int i = page * SKILL_ROWS + r;
            if (i >= list.size()) break;
            Skills.Skill s = list.get(i);
            int ry = contentTop() + r * 21;
            boolean owned = d.hasSkill(s.id());
            boolean levelOk = d.getLevel() >= s.minLevel();
            boolean preOk = s.requires().isEmpty() || d.hasSkill(s.requires());
            boolean ok = levelOk && preOk;

            GuiStyle.para(g, left + 8, ry, PW - 19, 19, 4, owned ? 0xA0306830 : (ok ? 0xA0304668 : 0xA03A2020),
                    owned ? 0xA0102010 : (ok ? 0xA0101828 : 0xA0180C0C));
            GuiStyle.para(g, left + 8, ry, 4, 19, 4, owned ? 0xFF7CFC00 : (!s.quirk().isEmpty() ? ACCENT : GuiStyle.CYAN));

            String title = s.name() + (s.quirk().isEmpty() ? "" : "  UNICA");
            g.drawString(font, title, left + 14, ry + 1, owned ? 0xFF7CFC00 : 0xFFFFFFFF, true);

            String sub = s.description();
            int subColor = 0xFFBBBBBB;
            if (!owned && !preOk) {
                Skills.Skill pre = Skills.get(s.requires());
                sub = "Requiere: " + (pre == null ? s.requires() : pre.name());
                subColor = 0xFFFF8A65;
            }
            g.drawString(font, font.plainSubstrByWidth(sub, PW - 90), left + 14, ry + 10, subColor, false);

            if (owned) {
                String t = "Obtenida";
                g.drawString(font, t, left + PW - 10 - font.width(t), ry + 5, 0xFF7CFC00, true);
            } else {
                String t = s.cost() + "pt Nv." + s.minLevel();
                g.drawString(font, t, left + PW - 66 - font.width(t), ry + 5, levelOk ? 0xFFFFD700 : 0xFFFF6666, true);
            }
        }
        if (pages > 1) {
            String pg = (page + 1) + "/" + pages;
            g.drawString(font, pg, left + PW / 2 - font.width(pg) / 2, top + PH - 16, 0xFFFFFFFF, true);
        }
    }

    private static void frame(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }
}
