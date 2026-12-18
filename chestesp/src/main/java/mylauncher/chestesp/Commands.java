package mylauncher.chestesp;

import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

/** Команды в чате с префиксом "." — не отправляются на сервер. */
public final class Commands {
    public static final String PREFIX = ".";

    public static void init() {
        ClientSendMessageEvents.ALLOW_CHAT.register(msg -> {
            if (!msg.startsWith(PREFIX) || msg.length() < 2) return true;
            try { run(msg.substring(PREFIX.length()).trim().split("\\s+")); }
            catch (Exception e) { say("§cОшибка: " + e.getMessage()); }
            return false; // не отправлять в чат сервера
        });
    }

    private static void say(String s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("§2[Maksimka] §f" + s), false);
    }

    private static ClickGui.Module find(String name) {
        for (ClickGui.Module m : ClickGui.all()) if (m.name.equalsIgnoreCase(name)) return m;
        return null;
    }

    private static void run(String[] a) {
        String cmd = a[0].toLowerCase();
        switch (cmd) {
            case "help", "h" -> {
                say("§aКоманды:");
                say(".friend add/remove <ник> | .friend list | .friend clear");
                say(".toggle <модуль> | .bind <модуль> <клавиша|none> | .binds");
                say(".modules | .theme <1-" + ClickGui.THEME_NAMES.length + "> | .reset");
            }
            case "friend", "f" -> {
                String sub = a.length > 1 ? a[1].toLowerCase() : "list";
                switch (sub) {
                    case "add" -> { need(a, 3); ClickGui.FRIEND_LIST.add(a[2]); ClickGui.save(); say("§a+ Друг: " + a[2]); }
                    case "remove", "del" -> {
                        need(a, 3);
                        say(ClickGui.FRIEND_LIST.remove(a[2]) ? "§c- Убран: " + a[2] : "§7Нет в списке: " + a[2]);
                        ClickGui.save();
                    }
                    case "clear" -> { ClickGui.FRIEND_LIST.clear(); ClickGui.save(); say("Список друзей очищен"); }
                    default -> say(ClickGui.FRIEND_LIST.isEmpty() ? "§7Друзей нет"
                            : "Друзья (" + ClickGui.FRIEND_LIST.size() + "): §a" + String.join(", ", ClickGui.FRIEND_LIST));
                }
            }
            case "toggle", "t" -> {
                need(a, 2);
                ClickGui.Module m = module(a[1]);
                m.enabled = !m.enabled; ClickGui.save();
                say(m.name + ": " + (m.enabled ? "§aвкл" : "§cвыкл"));
            }
            case "bind", "b" -> {
                need(a, 3);
                ClickGui.Module m = module(a[1]);
                String k = a[2].toLowerCase();
                if (k.equals("none") || k.equals("del")) { m.key = -1; say(m.name + ": бинд снят"); }
                else {
                    InputUtil.Key key = InputUtil.fromTranslationKey("key.keyboard." + k);
                    if (key == InputUtil.UNKNOWN_KEY) throw new IllegalArgumentException("неизвестная клавиша " + a[2]);
                    m.key = key.getCode();
                    say(m.name + " → §a[" + ClickGui.keyName(m.key) + "]");
                }
                ClickGui.save();
            }
            case "binds" -> {
                StringBuilder sb = new StringBuilder();
                for (ClickGui.Module m : ClickGui.all())
                    if (m.key >= 0) sb.append(m.name).append(" §a[").append(ClickGui.keyName(m.key)).append("]§f  ");
                say(sb.length() == 0 ? "§7Биндов нет" : sb.toString());
            }
            case "modules", "list" -> {
                StringBuilder sb = new StringBuilder();
                for (ClickGui.Module m : ClickGui.all()) sb.append(m.enabled ? "§a" : "§7").append(m.name).append(" ");
                say(sb.toString());
            }
            case "theme" -> {
                need(a, 2);
                int n = Integer.parseInt(a[1]);
                if (n < 1 || n > ClickGui.THEME_NAMES.length) throw new IllegalArgumentException("тема 1-" + ClickGui.THEME_NAMES.length);
                ClickGui.THEME.val = n; ClickGui.save();
                say("Тема: " + ClickGui.THEME_NAMES[n - 1]);
            }
            case "reset" -> {
                for (Visuals.Hud h : Visuals.ALL) { h.cx = -1; h.cy = -1; }
                ClickGui.save();
                say("Позиции визуалов сброшены");
            }
            default -> say("§cНеизвестная команда. §fНапиши §a.help");
        }
    }

    private static void need(String[] a, int n) {
        if (a.length < n) throw new IllegalArgumentException("не хватает аргументов, см. .help");
    }

    private static ClickGui.Module module(String name) {
        ClickGui.Module m = find(name);
        if (m == null) throw new IllegalArgumentException("нет модуля " + name + " (список: .modules)");
        return m;
    }
}
