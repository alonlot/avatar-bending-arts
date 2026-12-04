package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityCategory;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.AbilityLoadout;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.LoadoutRules;
import com.avatarbending.network.CAssignSlotPacket;
import com.avatarbending.network.Net;
import com.avatarbending.primitive.TextCase;
import com.avatarbending.primitive.BendingBarMath;
import com.avatarbending.primitive.BendingBarMath.Rect;
import com.avatarbending.primitive.KeyHintLines;
import com.avatarbending.primitive.LoadoutLayout;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The bending loadout: ability cards grouped by category (with search and a details panel) and the
 * five bar slots of the shown element. Drag a learned card onto a slot, or click it and then a
 * slot; right-click a slot to clear it. Does not pause the game. Client only; layout and hit
 * testing are the pure {@link LoadoutLayout}.
 */
public final class LoadoutScreen extends Screen {
    private static final AbilityCategory[] ORDER = {AbilityCategory.ATTACK, AbilityCategory.DEFENCE,
            AbilityCategory.MOBILITY, AbilityCategory.UTILITY, AbilityCategory.MASTER};
    private static final int PANEL_BG = 0xDD0C0C10;
    private static final int PANEL_EDGE = 0xFF3A3A44;
    private static final int CARD_BG = 0xFF1C1C24;
    private static final int CARD_HOVER = 0xFF2A2A36;
    private static final int GREY = 0xFFB8B8B8;
    private static final int DIM = 0xFF7A7A7A;
    private static final int RED = 0xFFFF6A5A;
    private static final long NOTE_MS = 1600L;

    private record Card(Ability root, String name, AbilityCategory category, boolean learned) {}

    private final List<Element> tabs = new ArrayList<>();
    private Element tab = Element.NONE;
    private EditBox search;
    private String query = "";
    private List<List<Card>> groups = List.of();
    private LoadoutLayout.Flow flow = LoadoutLayout.flow(200, new int[0]);
    private final List<Card> flat = new ArrayList<>();
    private int scroll;

    private int selected = -1;            // index into flat (learned cards only)
    private String selectedId = "";
    private int pressCard = -1;           // index into flat while the button is down on a card
    private double pressX, pressY;
    private boolean dragging;
    private String dragId = "";
    private long noteUntil;
    private boolean noteIsLocked;

    /** Dev only (UiShotDriver): a fixed cursor position used instead of the real mouse. */
    public static int shotMouseX = Integer.MIN_VALUE;
    public static int shotMouseY = Integer.MIN_VALUE;

    /** Dev only: GUI coordinates of the centre of card {@code index} (or null when there is none). */
    public int[] shotCardCentre(int index) {
        if (flow == null || index < 0 || index >= flow.cells().size()) return null;
        Rect list = LoadoutLayout.listRect(panel());
        LoadoutLayout.Cell c = flow.cells().get(index);
        return new int[] {list.x() + c.x() + c.w() / 2, list.y() + c.y() - scroll + c.h() / 2};
    }

    /** Dev only: number of cards in the current tab. */
    public int shotCardCount() { return flow == null ? 0 : flow.cells().size(); }

    public LoadoutScreen() {
        super(Component.translatable("gui.avatarbending.loadout.title"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private BenderState state() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? null : BenderData.of(mc.player).resolve().map(BenderData::state).orElse(null);
    }

    private Rect panel() { return LoadoutLayout.panel(width, height); }

    @Override
    protected void init() {
        BenderState state = state();
        tabs.clear();
        if (state != null) {
            for (Element e : new Element[] {Element.FIRE, Element.WATER, Element.EARTH, Element.AIR}) {
                if (state.bends(e)) tabs.add(e);
            }
            if (tab == Element.NONE || !tabs.contains(tab)) tab = state.effectiveBarElement();
            if (!tabs.contains(tab) && !tabs.isEmpty()) tab = tabs.get(0);
        }
        Rect s = LoadoutLayout.searchRect(panel());
        String keep = search == null ? query : search.getValue();
        search = new EditBox(font, s.x(), s.y(), s.w(), s.h(), Component.translatable("gui.avatarbending.loadout.search"));
        search.setHint(Component.translatable("gui.avatarbending.loadout.search"));
        search.setMaxLength(32);
        search.setValue(keep);
        search.setResponder(v -> {
            query = v;
            scroll = 0;
            rebuild();
        });
        addRenderableWidget(search);
        rebuild();
    }

    /** Rebuilds the card groups for the current tab and filter. */
    private void rebuild() {
        BenderState state = state();
        groups = new ArrayList<>();
        flat.clear();
        for (int i = 0; i < ORDER.length; i++) groups.add(new ArrayList<>());
        List<Card> all = new ArrayList<>();
        if (state != null && tab.isBender()) {
            for (Ability root : Abilities.REGISTRY.familyRoots(tab)) {
                String name = I18n.get("ability.avatarbending." + root.translationKey());
                all.add(new Card(root, name, AbilityCategory.forAbility(root), state.hasLearned(root.id())));
            }
        }
        List<String> names = new ArrayList<>();
        for (Card c : all) names.add(c.name());
        for (int idx : LoadoutLayout.filter(names, query)) {
            Card c = all.get(idx);
            groups.get(c.category().ordinal()).add(c);
        }
        for (List<Card> g : groups) {
            // learned first, keeping registration order inside each half
            List<Card> sorted = new ArrayList<>();
            for (Card c : g) if (c.learned()) sorted.add(c);
            for (Card c : g) if (!c.learned()) sorted.add(c);
            g.clear();
            g.addAll(sorted);
            flat.addAll(g);
        }
        int[] counts = new int[ORDER.length];
        for (int i = 0; i < counts.length; i++) counts[i] = groups.get(i).size();
        Rect list = LoadoutLayout.listRect(panel());
        flow = LoadoutLayout.flow(list.w(), counts);
        scroll = LoadoutLayout.clampScroll(scroll, flow.contentHeight(), list.h());
        selected = -1;
        for (int i = 0; i < flat.size(); i++) {
            if (flat.get(i).root().id().equals(selectedId)) selected = i;
        }
        if (selected < 0) selectedId = "";
    }

    /** The flat index of a flow cell: cells are emitted group by group in the same order as {@link #flat}. */
    private Card cardOf(int flatIndex) { return flat.get(flatIndex); }

    private int cardAt(double mx, double my) {
        return LoadoutLayout.cellAt(flow, LoadoutLayout.listRect(panel()), scroll, mx, my);
    }

    // ---------------------------------------------------------------- rendering

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (shotMouseX != Integer.MIN_VALUE) { mx = shotMouseX; my = shotMouseY; }
        renderBackground(g);
        Rect p = panel();
        BenderState state = state();
        g.fill(p.x() - 1, p.y() - 1, p.x() + p.w() + 1, p.y() + p.h() + 1, PANEL_EDGE);
        g.fill(p.x(), p.y(), p.x() + p.w(), p.y() + p.h(), PANEL_BG);
        g.drawString(font, title, p.x() + 6, p.y() + 4, 0xFFFFFFFF, true);
        if (state == null) { super.render(g, mx, my, pt); return; }

        drawTabs(g, p, state, mx, my);
        super.render(g, mx, my, pt); // the search box

        Rect list = LoadoutLayout.listRect(p);
        int hoverCard = dragging ? -1 : cardAt(mx, my);
        drawList(g, list, state, mx, my, hoverCard);
        int hoverSlot = LoadoutLayout.slotAt(p, mx, my);
        drawSlots(g, p, state, hoverSlot);

        Ability shown = null;
        boolean shownLearned = true;
        if (hoverCard >= 0) {
            Card c = cardOf(hoverCard);
            shown = c.root();
            shownLearned = c.learned();
        } else if (hoverSlot >= 0 && !state.loadout().get(tab, hoverSlot).isEmpty()) {
            shown = Abilities.REGISTRY.get(state.loadout().get(tab, hoverSlot)).orElse(null);
        } else if (selected >= 0 && selected < flat.size()) {
            shown = flat.get(selected).root();
        }
        drawDetails(g, LoadoutLayout.detailsRect(p), state, shown, shownLearned);
        drawNote(g, p);

        if (dragging && !dragId.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            RenderSystem.enableBlend();
            g.setColor(1f, 1f, 1f, 0.85f);
            g.blit(icon(dragId), mx - 10, my - 10, 20, 20, 0, 0, 32, 32, 32, 32);
            g.setColor(1f, 1f, 1f, 1f);
            g.pose().popPose();
        }
    }

    private void drawTabs(GuiGraphics g, Rect p, BenderState state, int mx, int my) {
        for (int i = 0; i < tabs.size(); i++) {
            Element e = tabs.get(i);
            Rect r = LoadoutLayout.tabRect(p, i);
            int color = BendingBarMath.elementColor(e);
            boolean on = e == tab;
            boolean hover = LoadoutLayout.contains(r, mx, my);
            g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), on ? withAlpha(color, 0x66) : hover ? 0x44FFFFFF : 0x33000000);
            g.fill(r.x(), r.y() + r.h() - 2, r.x() + r.w(), r.y() + r.h(), on ? color : withAlpha(color, 0x55));
            String name = I18n.get("element.avatarbending." + e.getSerializedName());
            g.drawString(font, name, r.x() + (r.w() - font.width(name)) / 2, r.y() + 3,
                    on ? 0xFFFFFFFF : color, false);
        }
    }

    private void drawList(GuiGraphics g, Rect list, BenderState state, int mx, int my, int hoverCard) {
        g.fill(list.x(), list.y(), list.x() + list.w(), list.y() + list.h(), 0x44000000);
        g.enableScissor(list.x(), list.y(), list.x() + list.w(), list.y() + list.h());
        if (flat.isEmpty()) {
            g.drawString(font, Component.translatable("gui.avatarbending.loadout.no_results"),
                    list.x() + 6, list.y() + 6, DIM, false);
        }
        int accent = BendingBarMath.elementColor(tab);
        for (LoadoutLayout.Header h : flow.headers()) {
            int y = list.y() + h.y() - scroll;
            if (y + LoadoutLayout.HEADER_H < list.y() || y > list.y() + list.h()) continue;
            Component label = Component.translatable(ORDER[h.group()].langKey());
            g.drawString(font, label, list.x() + 2, y + 3, accent, false);
            int lx = list.x() + 6 + font.width(label);
            g.fill(lx, y + 7, list.x() + list.w() - LoadoutLayout.SCROLLBAR_W - 2, y + 8, withAlpha(accent, 0x55));
        }
        for (int i = 0; i < flow.cells().size(); i++) {
            LoadoutLayout.Cell c = flow.cells().get(i);
            int x = list.x() + c.x();
            int y = list.y() + c.y() - scroll;
            if (y + c.h() < list.y() || y > list.y() + list.h()) continue;
            drawCard(g, state, cardOf(i), x, y, c.w(), c.h(), i == hoverCard, i == selected, accent);
        }
        g.disableScissor();
        int max = LoadoutLayout.maxScroll(flow.contentHeight(), list.h());
        if (max > 0) {
            int sx = list.x() + list.w() - LoadoutLayout.SCROLLBAR_W;
            g.fill(sx, list.y(), sx + LoadoutLayout.SCROLLBAR_W - 1, list.y() + list.h(), 0x33FFFFFF);
            int th = Math.max(12, list.h() * list.h() / flow.contentHeight());
            int ty = list.y() + (list.h() - th) * scroll / max;
            g.fill(sx, ty, sx + LoadoutLayout.SCROLLBAR_W - 1, ty + th, 0xAAFFFFFF);
        }
    }

    private void drawCard(GuiGraphics g, BenderState state, Card c, int x, int y, int w, int h,
                          boolean hover, boolean sel, int accent) {
        g.fill(x, y, x + w, y + h, hover ? CARD_HOVER : CARD_BG);
        if (sel) {
            g.fill(x, y, x + w, y + h, withAlpha(accent, 0x44));
            frame(g, x, y, w, h, accent);
        } else if (hover) {
            frame(g, x, y, w, h, withAlpha(accent, 0x88));
        }
        int iy = y + (h - 20) / 2;
        if (!c.learned()) g.setColor(0.35f, 0.35f, 0.35f, 1f);
        g.blit(icon(c.root().id()), x + 4, iy, 20, 20, 0, 0, 32, 32, 32, 32);
        g.setColor(1f, 1f, 1f, 1f);
        int tx = x + 28;
        int tw = w - 30;
        g.drawString(font, font.plainSubstrByWidth(c.name(), tw), tx, y + 5, c.learned() ? 0xFFFFFFFF : DIM, false);
        if (!c.learned()) {
            drawLock(g, tx, y + 16);
            String tier = I18n.get("tier.avatarbending." + c.root().requiredTier().getSerializedName());
            g.drawString(font, font.plainSubstrByWidth(tier, tw - 10), tx + 9, y + 16, RED, false);
        } else {
            int slot = state.loadout().indexOf(tab, c.root().id());
            if (slot >= 0) {
                g.drawString(font, I18n.get("gui.avatarbending.loadout.in_slot", slot + 1), tx, y + 16, accent, false);
            }
        }
    }

    private static void drawLock(GuiGraphics g, int x, int y) {
        int body = 0xFFC8C8C8;
        g.fill(x + 1, y + 3, x + 7, y + 8, body);
        g.fill(x + 2, y, x + 3, y + 3, body);
        g.fill(x + 5, y, x + 6, y + 3, body);
        g.fill(x + 2, y, x + 6, y + 1, body);
    }

    private void drawSlots(GuiGraphics g, Rect p, BenderState state, int hoverSlot) {
        AbilityLoadout lo = state.loadout();
        int accent = BendingBarMath.elementColor(tab);
        for (int i = 0; i < LoadoutLayout.SLOTS; i++) {
            Rect r = LoadoutLayout.slotRect(p, i);
            String id = lo.get(tab, i);
            boolean active = tab == state.effectiveBarElement() && i == lo.activeSlot() && !id.isEmpty();
            g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), hoverSlot == i ? CARD_HOVER : 0xFF101014);
            if (active) {
                g.fill(r.x() - 1, r.y() - 1, r.x() + r.w() + 1, r.y() + r.h() + 1, withAlpha(accent, 0x55));
                g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), 0xFF101014);
                frame(g, r.x(), r.y(), r.w(), r.h(), accent);
            } else {
                frame(g, r.x(), r.y(), r.w(), r.h(), hoverSlot == i && (dragging || selected >= 0) ? accent : PANEL_EDGE);
            }
            if (!id.isEmpty()) {
                g.blit(icon(id), r.x() + 2, r.y() + 2, 20, 20, 0, 0, 32, 32, 32, 32);
            }
            g.pose().pushPose();
            g.pose().translate(r.x() + 2, r.y() + 2, 0);
            g.pose().scale(0.6f, 0.6f, 1f);
            g.drawString(font, Integer.toString(i + 1), 0, 0, 0xAAFFFFFF, true);
            g.pose().popPose();
        }
        Rect last = LoadoutLayout.slotRect(p, LoadoutLayout.SLOTS - 1);
        int hx = last.x() + last.w() + 10;
        int hw = p.x() + p.w() - 6 - hx;
        if (hw > 40) {
            int y = last.y() + 2;
            for (FormattedCharSequence line : font.split(Component.translatable("gui.avatarbending.loadout.hint"), hw)) {
                if (y > last.y() + last.h()) break;
                g.drawString(font, line, hx, y, DIM, false);
                y += 9;
            }
        }
    }

    private void drawDetails(GuiGraphics g, Rect r, BenderState state, Ability a, boolean learned) {
        g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), 0x55000000);
        if (a == null) return;
        g.enableScissor(r.x(), r.y(), r.x() + r.w(), r.y() + r.h());
        int x = r.x() + 4;
        int w = r.w() - 8;
        int y = r.y() + 4;
        y = drawWrapped(g, I18n.get("ability.avatarbending." + a.translationKey()),
                x, y, w, BendingBarMath.elementColor(a.element()));
        String desc = hintOrDesc(a);
        if (!desc.isEmpty()) y = drawWrapped(g, desc, x, y + 1, w, GREY);
        if (!learned) {
            String tier = I18n.get("tier.avatarbending." + a.requiredTier().getSerializedName());
            y = drawWrapped(g, I18n.get("gui.avatarbending.loadout.locked", tier), x, y + 3, w, RED);
            drawWrapped(g, I18n.get("gui.avatarbending.loadout.unlock"), x, y, w, DIM);
            g.disableScissor();
            return;
        }
        y += 3;
        for (KeyHintLines.Line line : inputLines(a)) {
            y = drawWrapped(g, line.plain(), x, y, w, 0xFFE8E8E8);
        }
        y = drawWrapped(g, I18n.get("gui.avatarbending.loadout.cost",
                String.format(Locale.ROOT, "%.1f", a.cooldownTicks() / 20.0),
                String.format(Locale.ROOT, "%.0f", a.chiCost())), x, y + 3, w, GREY);
        g.disableScissor();
    }

    private int drawWrapped(GuiGraphics g, String text, int x, int y, int w, int color) {
        for (FormattedCharSequence line : font.split(FormattedText.of(text), w)) {
            g.drawString(font, line, x, y, color, false);
            y += 9;
        }
        return y;
    }

    private void drawNote(GuiGraphics g, Rect p) {
        if (System.currentTimeMillis() > noteUntil) return;
        String text = I18n.get(noteIsLocked ? "gui.avatarbending.loadout.locked_note" : "gui.avatarbending.loadout.pick_first");
        Rect last = LoadoutLayout.slotRect(p, LoadoutLayout.SLOTS - 1);
        int x = last.x() + last.w() + 10;
        g.fill(x - 3, last.y() - 1, x + font.width(text) + 3, last.y() + 10, 0xCC000000);
        g.drawString(font, text, x, last.y(), RED, false);
    }

    // ---------------------------------------------------------------- abilities text

    private static String hintOrDesc(Ability a) {
        String hint = "hint.avatarbending." + a.translationKey();
        if (I18n.exists(hint)) return TextCase.capitalizeFirst(I18n.get(hint));
        String desc = "ability.avatarbending." + a.translationKey() + ".desc";
        if (!I18n.exists(desc)) return "";
        String text = I18n.get(desc).strip();
        int dot = text.indexOf(". ");
        return TextCase.capitalizeFirst(dot > 0 ? text.substring(0, dot + 1) : text);
    }

    private static String hint(String translationKey, boolean charged) {
        String key = "hint.avatarbending." + translationKey + (charged ? ".charged" : "");
        return I18n.exists(key) ? TextCase.capitalizeFirst(I18n.get(key)) : "";
    }

    private static String keyName(KeyMapping m) { return m.getTranslatedKeyMessage().getString(); }

    private static KeyHintLines.Variant variant(Ability root, AbilityVariant which) {
        String id = Abilities.REGISTRY.resolve(root.id(), which);
        if (id.equals(root.id())) return null;
        return Abilities.REGISTRY.get(id).map(v -> {
            String key = v.translationKey();
            String name = I18n.exists("ability.avatarbending." + key)
                    ? KeyHintLines.variantName(I18n.get("ability.avatarbending." + key)) : "";
            return new KeyHintLines.Variant(name, hint(key, false));
        }).orElse(null);
    }

    private List<KeyHintLines.Line> inputLines(Ability root) {
        KeyHintLines.Keys keys = new KeyHintLines.Keys(keyName(KeyBinds.BEND), keyName(KeyBinds.MODIFIER),
                keyName(Minecraft.getInstance().options.keyShift));
        return KeyHintLines.build(keys, hint(root.translationKey(), false), root.usesCharge(),
                root.usesCharge() ? hint(root.translationKey(), true) : "",
                variant(root, AbilityVariant.MODIFIER), variant(root, AbilityVariant.SHIFT));
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        search.setFocused(false);
        setFocused(null);
        Rect p = panel();
        BenderState state = state();
        if (state == null) return false;

        int t = LoadoutLayout.tabAt(p, tabs.size(), mx, my);
        if (t >= 0 && button == 0) {
            Element e = tabs.get(t);
            if (e != tab) {
                tab = e;
                scroll = 0;
                rebuild();
                if (state.bends(e) && e != state.effectiveBarElement()) LoadoutClient.selectBarElement(e);
            }
            return true;
        }
        int slot = LoadoutLayout.slotAt(p, mx, my);
        if (slot >= 0) {
            if (button == 1) {
                assign(slot, "");
            } else if (button == 0) {
                if (selected >= 0 && selected < flat.size()) assign(slot, selectedId);
                else if (!state.loadout().get(tab, slot).isEmpty()) {
                    // pick the slot's ability up: select its card when the card is shown
                    selectById(state.loadout().get(tab, slot));
                } else {
                    flashLocked(false);
                }
            }
            return true;
        }
        if (button == 0) {
            int c = cardAt(mx, my);
            if (c >= 0) {
                pressCard = c;
                pressX = mx;
                pressY = my;
                dragging = false;
                if (!cardOf(c).learned()) flashLocked(true);
                return true;
            }
        }
        return false;
    }

    private void selectById(String id) {
        for (int i = 0; i < flat.size(); i++) {
            if (flat.get(i).root().id().equals(id)) {
                selected = i;
                selectedId = id;
                return;
            }
        }
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (pressCard >= 0 && button == 0) {
            if (!dragging && LoadoutLayout.isDrag(pressX, pressY, mx, my) && pressCard < flat.size()
                    && flat.get(pressCard).learned()) {
                dragging = true;
                dragId = flat.get(pressCard).root().id();
                selected = pressCard;
                selectedId = dragId;
            }
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0 && pressCard >= 0) {
            int card = pressCard;
            boolean wasDrag = dragging;
            pressCard = -1;
            dragging = false;
            if (wasDrag) {
                int slot = LoadoutLayout.slotAt(panel(), mx, my);
                if (slot >= 0) assign(slot, dragId);
            } else if (card < flat.size() && flat.get(card).learned() && cardAt(mx, my) == card) {
                selected = card;
                selectedId = flat.get(card).root().id();
            }
            dragId = "";
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        Rect list = LoadoutLayout.listRect(panel());
        if (LoadoutLayout.contains(list, mx, my)) {
            scroll = LoadoutLayout.clampScroll(scroll - (int) Math.signum(delta) * 18, flow.contentHeight(), list.h());
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (!search.isFocused() && key != 256 && KeyBinds.LOADOUT.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private void flashLocked(boolean locked) {
        noteIsLocked = locked;
        noteUntil = System.currentTimeMillis() + NOTE_MS;
    }

    /** Applies the assignment locally (same rule as the server) and sends it; "" clears the slot. */
    private void assign(int slot, String familyId) {
        BenderState state = state();
        if (state == null || !tab.isBender()) return;
        if (!familyId.isEmpty()) {
            Ability a = Abilities.REGISTRY.get(familyId).orElse(null);
            if (a == null) return;
            if (!state.hasLearned(familyId)) { flashLocked(true); return; }
            var r = LoadoutRules.assign(state, tab, slot, familyId, Abilities.REGISTRY.isFamilyRoot(familyId), a.element());
            if (r != LoadoutRules.AssignResult.OK) return;
        } else {
            if (LoadoutRules.assign(state, tab, slot, "", true, tab) != LoadoutRules.AssignResult.OK) return;
        }
        Net.sendToServer(new CAssignSlotPacket(tab.getSerializedName(), slot, familyId));
        rebuild(); // refreshes the "in slot" marks
    }

    // ---------------------------------------------------------------- helpers

    private static ResourceLocation icon(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        return new ResourceLocation(AvatarBending.MODID, "textures/gui/abilities/" + path + ".png");
    }

    private static int withAlpha(int argb, int alpha) { return (argb & 0xFFFFFF) | (alpha << 24); }

    private static void frame(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }
}
