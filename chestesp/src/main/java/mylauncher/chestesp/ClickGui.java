package mylauncher.chestesp;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** ClickGUI в стиле Nursultan: тёмные панели по категориям, фиолетовый акцент, перетаскивание. */
public class ClickGui extends Screen {

    // ---- модель ----
    public static class Setting {
        public final String name; public boolean value;
        public boolean num; public int min, max, step, val; public String unit = ""; public String[] labels;
        Setting(String n, boolean v) { name = n; value = v; }
        Setting(String n, int min, int max, int step, int val, String unit) {
            name = n; num = true; this.min = min; this.max = max; this.step = step; this.val = val; this.unit = unit;
        }
        void setFrom(double frac) {
            frac = Math.max(0, Math.min(1, frac));
            int v = (int) Math.round((min + frac * (max - min)) / step) * step;
            val = Math.max(min, Math.min(max, v));
        }
    }
    public static class Module {
        public final String name; public boolean enabled; public boolean open;
        public int key = -1; // -1 = без бинда
        public float openAnim = 0f;
        public final List<Setting> settings = new ArrayList<>();
        Module(String n, boolean e) { name = n; enabled = e; }
        Module add(Setting s) { settings.add(s); return this; }
    }
    static class Panel {
        final String title; int x, y, scroll; boolean open = true;
        final List<Module> modules = new ArrayList<>();
        Panel(String t, int x, int y) { title = t; this.x = x; this.y = y; }
    }

    // ---- модули ----
    public static final Setting CHEST = new Setting("Сундуки", true);
    public static final Setting TRAPPED = new Setting("Ловушки", true);
    public static final Setting ENDER = new Setting("Эндер-сундуки", true);
    public static final Setting SHULKER = new Setting("Шалкеры", true);
    public static final Setting BARREL = new Setting("Бочки", true);
    public static final Module CHEST_ESP = new Module("ChestESP", true)
            .add(CHEST).add(TRAPPED).add(ENDER).add(SHULKER).add(BARREL);
    public static final Module WATERMARK = new Module("Watermark", true);
    public static final Module FULLBRIGHT = new Module("Fullbright", false);
    public static final Setting ME_HOSTILE = new Setting("Враждебные", true);
    public static final Setting ME_PASSIVE = new Setting("Мирные", false);
    public static final Module MOB_ESP = new Module("MobESP", false).add(ME_HOSTILE).add(ME_PASSIVE);
    public static final Setting TR_ZOMBIE = new Setting("Зомби", true);
    public static final Setting TR_SKELETON = new Setting("Скелет", true);
    public static final Setting TR_CREEPER = new Setting("Крипер", true);
    public static final Setting TR_SPIDER = new Setting("Паук", true);
    public static final Setting TR_ENDERMAN = new Setting("Эндермен", true);
    public static final Setting TR_WITCH = new Setting("Ведьма", true);
    public static final Setting TR_OTHER_HOSTILE = new Setting("Другие враждебные", true);
    public static final Setting TR_PASSIVE = new Setting("Мирные", false);
    public static final Setting TR_PLAYERS = new Setting("Игроки", false);
    public static final Module TRACERS = new Module("Tracers", false)
            .add(TR_ZOMBIE).add(TR_SKELETON).add(TR_CREEPER).add(TR_SPIDER).add(TR_ENDERMAN).add(TR_WITCH)
            .add(TR_OTHER_HOSTILE).add(TR_PASSIVE).add(TR_PLAYERS);
    public static final Module ARRAYLIST = new Module("ArrayList", true);
    public static final Setting CH_SIZE = new Setting("Размер", 2, 10, 1, 4, "");
    public static final Module CROSSHAIR = new Module("Crosshair", false).add(CH_SIZE);

    // Combat
    public static final Setting AS_SOUND = new Setting("Звук", 1, 4, 1, 1, "");
    public static final Setting AS_VOLUME = new Setting("Громкость", 10, 100, 10, 70, "%");
    public static final Setting AS_PITCH = new Setting("Тон", 50, 200, 10, 100, "%");
    public static final Module ATTACK_SOUND = new Module("AttackSound", false).add(AS_SOUND).add(AS_VOLUME).add(AS_PITCH);
    // Movement
    public static final Module AUTO_SPRINT = new Module("AutoSprint", false);
    // Render
    public static final Setting VM_X = new Setting("X", -20, 20, 1, 0, "");
    public static final Setting VM_Y = new Setting("Y", -20, 20, 1, 0, "");
    public static final Setting VM_Z = new Setting("Z", -20, 20, 1, 0, "");
    public static final Setting VM_SCALE = new Setting("Размер", 50, 150, 5, 100, "%");
    public static final Module VIEW_MODEL = new Module("ViewModel", false).add(VM_X).add(VM_Y).add(VM_Z).add(VM_SCALE);
    public static final Module SPAWNER_ESP = new Module("SpawnerESP", false);
    public static final Module CHINA_HAT = new Module("ChinaHat", false);
    public static final Module ARMOR_HUD = new Module("ArmorHUD", true);
    public static final Module POTION_HUD = new Module("Potions", true);
    public static final Module AUTO_WALK = new Module("AutoWalk", false);
    public static final Setting FR_GLOW = new Setting("Подсветка", true);
    public static final Setting FR_PROTECT = new Setting("Защита от удара", true);
    public static final Setting FR_MCF = new Setting("Добавлять СКМ", true);
    public static final Module FRIENDS = new Module("Friends", true).add(FR_GLOW).add(FR_PROTECT).add(FR_MCF);
    public static final Setting KA_PARTICLES = new Setting("Частицы", true);
    public static final Setting KA_SOUND = new Setting("Звук", true);
    public static final Module KILLAURA_IND = new Module("CritIndicator", true).add(KA_PARTICLES).add(KA_SOUND);
    public static final Setting ZM_FOV = new Setting("FOV прицела", 10, 70, 5, 30, "");
    public static final Module ZOOM = new Module("Zoom", true).add(ZM_FOV);
    public static final Module FPS_BOOST = new Module("FpsBoost", false);
    public static final Module SEARCH_MOD = new Module("Search", true);
    public static final java.util.Set<String> FRIEND_LIST = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    public static boolean isFriend(net.minecraft.entity.Entity e) {
        return e instanceof net.minecraft.entity.player.PlayerEntity pl
                && FRIEND_LIST.contains(pl.getGameProfile().getName());
    }
    public static final Module AUTO_MINER = new Module("AutoMiner", false);

    // ---------- сохранение настроек ----------
    private static final java.nio.file.Path CONFIG = net.fabricmc.loader.api.FabricLoader.getInstance()
            .getConfigDir().resolve("mylauncher-client.json");

    public static void save() {
        try {
            com.google.gson.JsonObject root = new com.google.gson.JsonObject();
            com.google.gson.JsonObject mods = new com.google.gson.JsonObject();
            for (Module m : all()) {
                com.google.gson.JsonObject o = new com.google.gson.JsonObject();
                o.addProperty("enabled", m.enabled);
                o.addProperty("key", m.key);
                com.google.gson.JsonObject st = new com.google.gson.JsonObject();
                for (Setting s : m.settings) {
                    if (s.num) st.addProperty(s.name, s.val); else st.addProperty(s.name, s.value);
                }
                o.add("settings", st);
                mods.add(m.name, o);
            }
            root.add("modules", mods);
            com.google.gson.JsonObject panels = new com.google.gson.JsonObject();
            for (Panel p : PANELS) {
                com.google.gson.JsonObject o = new com.google.gson.JsonObject();
                o.addProperty("x", p.x); o.addProperty("y", p.y); o.addProperty("open", p.open);
                panels.add(p.title, o);
            }
            root.add("panels", panels);
            com.google.gson.JsonObject hud = new com.google.gson.JsonObject();
            for (Visuals.Hud h : Visuals.ALL) {
                com.google.gson.JsonObject o = new com.google.gson.JsonObject();
                o.addProperty("x", h.cx); o.addProperty("y", h.cy);
                hud.add(h.id, o);
            }
            root.add("hud", hud);
            com.google.gson.JsonArray fr = new com.google.gson.JsonArray();
            for (String n : FRIEND_LIST) fr.add(n);
            root.add("friends", fr);
            java.nio.file.Files.writeString(CONFIG,
                    new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(root));
        } catch (Exception e) {
            System.err.println("[MyLauncher] Не удалось сохранить настройки: " + e);
        }
    }

    public static void load() {
        try {
            if (!java.nio.file.Files.exists(CONFIG)) return;
            com.google.gson.JsonObject root = com.google.gson.JsonParser
                    .parseString(java.nio.file.Files.readString(CONFIG)).getAsJsonObject();
            if (root.has("modules")) {
                com.google.gson.JsonObject mods = root.getAsJsonObject("modules");
                for (Module m : all()) {
                    if (!mods.has(m.name)) continue;
                    com.google.gson.JsonObject o = mods.getAsJsonObject(m.name);
                    if (o.has("enabled")) m.enabled = o.get("enabled").getAsBoolean();
                    if (o.has("key")) m.key = o.get("key").getAsInt();
                    if (!o.has("settings")) continue;
                    com.google.gson.JsonObject st = o.getAsJsonObject("settings");
                    for (Setting s : m.settings) {
                        if (!st.has(s.name)) continue;
                        if (s.num) s.val = Math.max(s.min, Math.min(s.max, st.get(s.name).getAsInt()));
                        else s.value = st.get(s.name).getAsBoolean();
                    }
                }
            }
            if (root.has("panels")) {
                com.google.gson.JsonObject panels = root.getAsJsonObject("panels");
                for (Panel p : PANELS) {
                    if (!panels.has(p.title)) continue;
                    com.google.gson.JsonObject o = panels.getAsJsonObject(p.title);
                    p.x = o.get("x").getAsInt(); p.y = o.get("y").getAsInt(); p.open = o.get("open").getAsBoolean();
                }
            }
            if (root.has("friends")) {
                FRIEND_LIST.clear();
                for (com.google.gson.JsonElement el : root.getAsJsonArray("friends")) FRIEND_LIST.add(el.getAsString());
            }
            if (root.has("hud")) {
                com.google.gson.JsonObject hud = root.getAsJsonObject("hud");
                for (Visuals.Hud h : Visuals.ALL) {
                    if (!hud.has(h.id)) continue;
                    com.google.gson.JsonObject o = hud.getAsJsonObject(h.id);
                    h.cx = o.get("x").getAsInt(); h.cy = o.get("y").getAsInt();
                }
            }
        } catch (Exception e) {
            System.err.println("[MyLauncher] Не удалось загрузить настройки: " + e);
        }
    }

    @Override
    public void removed() { Visuals.editing = false; save(); super.removed(); }

    // ---------- темы ----------
    public static final String[] THEME_NAMES = {"Зелёная", "Фиолет", "Красная", "Бирюза", "Розовая", "Золото"};
    private static final int[][] THEMES = {
            {0xFF22C55E, 0xFF9BE52E}, {0xFF8A4BFF, 0xFF4B7BFF}, {0xFFFF3B3B, 0xFFFF9A2E},
            {0xFF1ED6C8, 0xFF2E7BFF}, {0xFFFF4FB3, 0xFF9B4BFF}, {0xFFFFC21E, 0xFFFF7A1E}};
    public static final Setting THEME = new Setting("Тема", 1, THEMES.length, 1, 1, "");
    static { THEME.labels = THEME_NAMES; }
    public static final Module THEME_MOD = new Module("Theme", true).add(THEME);
    public static int acc1() { return THEMES[Math.max(0, Math.min(THEMES.length - 1, THEME.val - 1))][0]; }
    public static int acc2() { return THEMES[Math.max(0, Math.min(THEMES.length - 1, THEME.val - 1))][1]; }

    public static List<Module> all() {
        List<Module> l = new ArrayList<>();
        for (Panel p : PANELS) l.addAll(p.modules);
        return l;
    }

    public static final Setting AA_COOLDOWN = new Setting("Ждать заряд", true);
    public static final Setting AA_HOSTILE = new Setting("Враждебные", true);
    public static final Setting AA_DELAY = new Setting("Задержка", 50, 1000, 50, 250, " мс");
    public static final Setting AA_PASSIVE = new Setting("Мирные", false);
    public static final Setting AA_TAMED = new Setting("Бить питомцев", false);
    public static final Setting AA_NAMED = new Setting("Бить с именем", false);
    public static final Setting AA_BABY = new Setting("Бить малышей", false);
    public static final Setting AA_VILLAGER = new Setting("Бить жителей", false);
    public static final Setting AA_CRIT = new Setting("Только криты", false);
    public static final Setting AA_WEAPON = new Setting("Только оружием", false);
    public static final Setting AA_SWITCH = new Setting("Авто-оружие", false);
    public static final Setting AA_EAT = new Setting("Пауза при еде", true);
    public static final Setting AA_SWING = new Setting("Взмах рукой", true);
    public static final Setting AA_SERVERS = new Setting("На серверах", false);
    public static final Setting AA_MINHP = new Setting("Мин. моё HP", 0, 20, 1, 0, "");
    public static final Setting AA_MAXHP = new Setting("Макс. HP цели", 1, 100, 1, 100, "");
    public static final Module AUTO_ATTACK = new Module("AutoAttack", false)
            .add(AA_DELAY).add(AA_COOLDOWN).add(AA_CRIT)
            .add(AA_HOSTILE).add(AA_PASSIVE).add(AA_TAMED).add(AA_NAMED).add(AA_BABY).add(AA_VILLAGER)
            .add(AA_MAXHP).add(AA_WEAPON).add(AA_SWITCH).add(AA_EAT).add(AA_MINHP).add(AA_SWING).add(AA_SERVERS);

    private static final List<Panel> PANELS = new ArrayList<>();
    static {
        String[] cats = {"Combat", "Movement", "Render", "Player", "Misc"};
        for (int i = 0; i < cats.length; i++) PANELS.add(new Panel(cats[i], 20 + i * 125, 30));
        PANELS.get(0).modules.add(AUTO_ATTACK);
        PANELS.get(0).modules.add(ATTACK_SOUND);
        PANELS.get(1).modules.add(AUTO_SPRINT);
        PANELS.get(2).modules.add(VIEW_MODEL);
        PANELS.get(2).modules.add(KILLAURA_IND);
        PANELS.get(2).modules.add(ZOOM);
        PANELS.get(2).modules.add(FPS_BOOST);
        PANELS.get(4).modules.add(SEARCH_MOD);
        PANELS.get(2).modules.add(SPAWNER_ESP);
        PANELS.get(2).modules.add(CHINA_HAT);
        PANELS.get(2).modules.add(ARMOR_HUD);
        PANELS.get(2).modules.add(POTION_HUD);
        PANELS.get(1).modules.add(AUTO_WALK);
        PANELS.get(4).modules.add(THEME_MOD);
        PANELS.get(4).modules.add(FRIENDS);
        PANELS.get(3).modules.add(AUTO_MINER);
        PANELS.get(2).modules.add(CHEST_ESP);
        PANELS.get(2).modules.add(WATERMARK);
        PANELS.get(2).modules.add(FULLBRIGHT);
        PANELS.get(2).modules.add(MOB_ESP);
        PANELS.get(2).modules.add(TRACERS);
        PANELS.get(2).modules.add(ARRAYLIST);
        PANELS.get(2).modules.add(CROSSHAIR);
    }

    // ---- стиль ----
    private static final int W = 115, HEAD = 18, ROW = 15;
    private static final int BG = 0xF0151520, BG2 = 0xF01C1C2A, TXT = 0xFFE6E6F0, SUB = 0xFF8A8AA0;

    private Panel dragging; private int dx, dy;
    private Setting sliding; private int slideX;
    private Module binding;
    private Visuals.Hud hudDrag; private int hdx, hdy;
    private String search = "";

    public static String keyName(int key) {
        String n = net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
        return n.length() > 6 ? n.substring(0, 6) : n;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) { // Esc: сначала чистит поиск, второе нажатие закрывает меню
            if (SEARCH_MOD.enabled && !search.isEmpty() && binding == null) { search = ""; return true; }
            close();
            return true;
        }
        if (SEARCH_MOD.enabled && binding == null) {
            if (key == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        }
        if (binding != null) {
            // Esc, Delete или Backspace — снять бинд
            binding.key = (key == 256 || key == 261 || key == 259) ? -1 : key;
            binding = null;
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char chr, int mods) {
        if (SEARCH_MOD.enabled && binding == null && (Character.isLetterOrDigit(chr) || chr == ' ')) {
            search += chr;
            return true;
        }
        return super.charTyped(chr, mods);
    }
    private float anim;

    public ClickGui() { super(Text.literal("ClickGUI")); }

    private boolean matches(Module m) {
        return search.isEmpty() || m.name.toLowerCase().contains(search.toLowerCase());
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float d) {
        c.fill(0, 0, width, height, 0x88000000);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        anim = Math.min(1f, anim + delta * 0.12f);
        Visuals.editing = true;
        Visuals.hud(c);
        for (Visuals.Hud h : Visuals.ALL) if (h.w > 0)
            c.drawBorder(h.x - 2, h.y - 2, h.w + 4, h.h + 4, hudDrag == h ? ClickGui.acc1() : 0x90FFFFFF);
        int off = (int) ((1f - anim) * 20);

        for (Panel p : PANELS) {
            int x = p.x, y = p.y - off;
            int full = bodyHeight(p), vis = Math.min(full, MAX_BODY);
            p.scroll = Math.max(0, Math.min(p.scroll, full - vis));
            int h = HEAD + (p.open ? vis + R : 0);

            // мягкая тень
            for (int i = 6; i >= 1; i--)
                round(c, x - i, y - i + 3, x + W + i, y + h + i + 3, R + i, (0x14 << 24), true, true);

            // корпус панели
            round(c, x, y, x + W, y + h, R, BG, true, true);
            // шапка с градиентом и закруглёнными верхними углами
            roundGrad(c, x, y, x + W, y + HEAD, R, acc1(), acc2(), !p.open);
            c.drawText(textRenderer, p.title, x + 6, y + 5, 0xFFFFFFFF, true);
            c.drawText(textRenderer, p.open ? "-" : "+", x + W - 10, y + 5, 0xFFFFFFFF, true);
            if (!p.open) continue;

            int top = y + HEAD, bottom = top + vis;
            c.enableScissor(x, top, x + W, bottom);
            int cy = top - p.scroll;
            boolean shownAny = false;
            for (Module m : p.modules) {
                if (!matches(m)) continue;
                shownAny = true;
                m.openAnim += (m.open ? 1 : 0 - m.openAnim) * 0.3f;
                if (in(mx, my, x, cy, W, ROW)) round(c, x + 2, cy + 1, x + W - 2, cy + ROW - 1, 3, BG2, true, true);
                if (m.enabled) round(c, x + 2, cy + 3, x + 4, cy + ROW - 3, 1, acc1(), true, true);
                if (binding == m) {
                    c.drawText(textRenderer, "Клавиша...", x + 7, cy + 4, 0xFFFFD84B, false);
                } else {
                    c.drawText(textRenderer, m.name, x + 7, cy + 4, m.enabled ? acc1() : TXT, false);
                    if (m.key >= 0) {
                        String k = "[" + keyName(m.key) + "]";
                        c.drawText(textRenderer, k, x + W - 13 - textRenderer.getWidth(k), cy + 4, SUB, false);
                    }
                }
                if (!m.settings.isEmpty())
                    c.drawText(textRenderer, m.open ? "v" : ">", x + W - 10, cy + 4, SUB, false);
                cy += ROW;
                if (!m.open && m.openAnim < 0.02f) continue;
                for (Setting st : m.settings) {
                    if (st.num) {
                        String v = st.labels != null ? st.labels[st.val - st.min] : st.val + st.unit;
                        c.drawText(textRenderer, st.name, x + 10, cy + 1, SUB, false);
                        c.drawText(textRenderer, v, x + W - 6 - textRenderer.getWidth(v), cy + 1, TXT, false);
                        int bx1 = x + 10, bx2 = x + W - 6, by = cy + 11;
                        float f = (float) (st.val - st.min) / (st.max - st.min);
                        int fx = bx1 + (int) ((bx2 - bx1) * f);
                        round(c, bx1, by, bx2, by + 3, 1, 0xFF3A3A4A, true, true);
                        round(c, bx1, by, Math.max(bx1 + 2, fx), by + 3, 1, acc1(), true, true);
                        round(c, fx - 2, by - 1, fx + 3, by + 4, 2, 0xFFFFFFFF, true, true);
                        cy += ROW;
                        continue;
                    }
                    c.drawText(textRenderer, st.name, x + 10, cy + 4, SUB, false);
                    int sx = x + W - 22, sy = cy + 4;
                    round(c, sx, sy, sx + 16, sy + 8, 4, st.value ? acc1() : 0xFF3A3A4A, true, true);
                    int k = st.value ? sx + 9 : sx + 1;
                    round(c, k, sy + 1, k + 6, sy + 7, 3, 0xFFFFFFFF, true, true);
                    cy += ROW;
                }
            }
            if (!shownAny) c.drawText(textRenderer, "Ничего не найдено", x + 6, cy + 4, SUB, false);
            c.disableScissor();
            if (full > vis) { // полоса прокрутки
                int bh = Math.max(12, vis * vis / full);
                int by = top + (vis - bh) * p.scroll / (full - vis);
                round(c, x + W - 3, by, x + W - 1, by + bh, 1, acc1(), true, true);
            }
        }
        if (SEARCH_MOD.enabled) {
            String s = search.isEmpty() ? "Поиск модулей..." : search;
            round(c, 6, 4, 130, 16, 3, 0xE0151520, true, true);
            c.drawText(textRenderer, s, 10, 6, search.isEmpty() ? SUB : TXT, false);
        }
        if (FRIENDS.open && !FRIEND_LIST.isEmpty()) {
            String fl = "Друзья: " + String.join(", ", FRIEND_LIST);
            c.drawText(textRenderer, fl, 6, height - 24, acc1(), false);
        }
        c.drawText(textRenderer, "ЛКМ вкл | ПКМ настройки | СКМ бинд | Визуалы: тащи ЛКМ, ПКМ — сброс",
                6, height - 12, SUB, false);
    }

    private static final int R = 5;
    private static final int MAX_BODY = 195; // макс. высота списка, дальше — прокрутка

    private int bodyHeight(Panel p) {
        int n = 0;
        for (Module m : p.modules) if (matches(m)) n += 1 + (m.open ? m.settings.size() : 0);
        if (n == 0) n = 1;
        return n * ROW;
    }

    /** Отступ строки от края для закругления радиусом r. */
    private static int inset(int r, int i) {
        double d = r - i - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - d * d)));
    }

    /** Прямоугольник с закруглёнными углами. */
    static void round(DrawContext c, int x1, int y1, int x2, int y2, int r, int col, boolean top, boolean bot) {
        r = Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2));
        for (int y = y1; y < y2; y++) {
            int in = 0;
            if (top && y - y1 < r) in = inset(r, y - y1);
            else if (bot && y2 - 1 - y < r) in = inset(r, y2 - 1 - y);
            c.fill(x1 + in, y, x2 - in, y + 1, col);
        }
    }

    /** Горизонтальный градиент с закруглёнными верхними углами. */
    static void roundGrad(DrawContext c, int x1, int y1, int x2, int y2, int r, int a, int b, boolean bot) {
        for (int y = y1; y < y2; y++) {
            int in = 0;
            if (y - y1 < r) in = inset(r, y - y1);
            else if (bot && y2 - 1 - y < r) in = inset(r, y2 - 1 - y);
            for (int x = x1 + in; x < x2 - in; x += 2) {
                float t = (float) (x - x1) / (x2 - x1);
                c.fill(x, y, Math.min(x + 2, x2 - in), y + 1, lerp(a, b, t));
            }
        }
    }

    private static int lerp(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) + ((((b >> 16) & 255) - ((a >> 16) & 255)) * t));
        int g = (int) (((a >> 8) & 255) + ((((b >> 8) & 255) - ((a >> 8) & 255)) * t));
        int bl = (int) ((a & 255) + (((b & 255) - (a & 255)) * t));
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        for (Panel p : PANELS) {
            if (in(mx, my, p.x, p.y, W, HEAD)) {
                if (btn == 0) { dragging = p; dx = (int) mx - p.x; dy = (int) my - p.y; }
                else if (btn == 1) p.open = !p.open;
                return true;
            }
            if (!p.open) continue;
            if (my > p.y + HEAD + Math.min(bodyHeight(p), MAX_BODY)) continue;
            boolean anyShown = false;
            for (Module m : p.modules) if (matches(m)) { anyShown = true; break; }
            int cy = p.y + HEAD - p.scroll + (anyShown ? 0 : ROW);
            for (Module m : p.modules) {
                if (!matches(m)) continue;
                if (in(mx, my, p.x, cy, W, ROW)) {
                    if (btn == 0) m.enabled = !m.enabled;
                    else if (btn == 1) m.open = !m.open;
                    else if (btn == 2) binding = (binding == m) ? null : m;
                    return true;
                }
                cy += ROW;
                if (m.open) for (Setting s : m.settings) {
                    if (in(mx, my, p.x, cy, W, ROW)) {
                        if (s.num) { sliding = s; slideX = p.x; s.setFrom((mx - p.x - 10) / (W - 16.0)); }
                        else s.value = !s.value;
                        return true;
                    }
                    cy += ROW;
                }
            }
        }
        for (Visuals.Hud h : Visuals.ALL) if (h.w > 0 && in(mx, my, h.x, h.y, h.w, h.h)) {
            if (btn == 0) { hudDrag = h; hdx = (int) mx - h.x; hdy = (int) my - h.y; }
            else if (btn == 1) { h.cx = -1; h.cy = -1; }
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        for (Panel p : PANELS) {
            if (!p.open) continue;
            int full = bodyHeight(p), vis = Math.min(full, MAX_BODY);
            if (in(mx, my, p.x, p.y, W, HEAD + vis)) {
                p.scroll = Math.max(0, Math.min(full - vis, p.scroll - (int) (vAmount * ROW * 2)));
                return true;
            }
        }
        return super.mouseScrolled(mx, my, hAmount, vAmount);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double ddx, double ddy) {
        if (hudDrag != null) { hudDrag.cx = (int) mx - hdx; hudDrag.cy = (int) my - hdy; return true; }
        if (sliding != null) { sliding.setFrom((mx - slideX - 10) / (W - 16.0)); return true; }
        if (dragging != null) { dragging.x = (int) mx - dx; dragging.y = (int) my - dy; return true; }
        return super.mouseDragged(mx, my, btn, ddx, ddy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        dragging = null; sliding = null; hudDrag = null;
        return super.mouseReleased(mx, my, btn);
    }

    @Override protected void init() { anim = 0; }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
