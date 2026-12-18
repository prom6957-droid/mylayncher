# -*- coding: utf-8 -*-
# MyLauncher — лаунчер Minecraft: офлайн-ник, версии, Vanilla/Forge/Fabric,
# RAM, путь к Java, новости, аккаунты-профили, оптимизация одной кнопкой.
# Зависимости: pip install minecraft-launcher-lib

import json, os, subprocess, sys, threading, time, urllib.request, urllib.parse, uuid
import tkinter as tk
from tkinter import ttk, filedialog, messagebox
import minecraft_launcher_lib as mll

# ====== НАСТРОЙКИ ДИЗАЙНА ======
LAUNCHER_NAME = "MyLauncher"
BG      = "#15151f"   # фон окна
PANEL   = "#1c1c29"   # карточки/поля
PANEL2  = "#242436"   # карточки при наведении
ACCENT  = "#22c55e"   # основной акцент (зелёная тема, как в моде)
ACCENT2 = "#9be52e"
TEXT    = "#eef0f5"
SUBTEXT = "#8d93a8"
DANGER  = "#ff5d5d"
# ================================

MC_DIR = os.path.join(os.getenv("APPDATA", os.path.expanduser("~")), "." + LAUNCHER_NAME.lower())
CFG = os.path.join(MC_DIR, "launcher_settings.json")
os.makedirs(MC_DIR, exist_ok=True)


def res(name):
    base = getattr(sys, "_MEIPASS", os.path.dirname(os.path.abspath(__file__)))
    return os.path.join(base, name)


DEFAULT_CFG = {
    "profiles": [{"name": "Player", "nick": "Player", "version": "", "loader": "Vanilla",
                  "ram": 4, "java": ""}],
    "active": 0,
    "snapshots": False,
}


def load_cfg():
    try:
        with open(CFG, encoding="utf-8") as f:
            c = json.load(f)
        if "profiles" not in c:  # миграция со старого формата настроек
            c = {"profiles": [{"name": c.get("nick", "Player"), "nick": c.get("nick", "Player"),
                                "version": c.get("version", ""), "loader": c.get("loader", "Vanilla"),
                                "ram": c.get("ram", 4), "java": c.get("java", "")}],
                 "active": 0, "snapshots": c.get("snapshots", False)}
        return c
    except Exception:
        return json.loads(json.dumps(DEFAULT_CFG))


def save_cfg(c):
    with open(CFG, "w", encoding="utf-8") as f:
        json.dump(c, f, ensure_ascii=False, indent=2)


class RoundButton(tk.Canvas):
    """Кнопка со скруглёнными углами иhover-подсветкой."""
    def __init__(self, parent, text, command, bg=ACCENT, fg="white", w=220, h=44, radius=12, font=("Segoe UI", 13, "bold")):
        super().__init__(parent, width=w, height=h, bg=parent["bg"], highlightthickness=0)
        self.bg0, self.command, self.w, self.h, self.radius = bg, command, w, h, radius
        self._draw(bg)
        self.text_id = self.create_text(w // 2, h // 2, text=text, fill=fg, font=font)
        self.bind("<Button-1>", lambda e: self.command() if self["state"] != "disabled" else None)
        self.bind("<Enter>", lambda e: self._draw(self._lighten(bg)))
        self.bind("<Leave>", lambda e: self._draw(bg))
        self["state"] = "normal"

    def _lighten(self, hexcol, amt=18):
        hexcol = hexcol.lstrip("#")
        r, g, b = (min(255, int(hexcol[i:i + 2], 16) + amt) for i in (0, 2, 4))
        return f"#{r:02x}{g:02x}{b:02x}"

    def _draw(self, color):
        self.delete("bg")
        r = self.radius
        self.create_polygon(
            [r, 0, self.w - r, 0, self.w, 0, self.w, r, self.w, self.h - r, self.w, self.h,
             self.w - r, self.h, r, self.h, 0, self.h, 0, self.h - r, 0, r, 0, 0],
            fill=color, outline=color, smooth=True, tags="bg")
        self.tag_lower("bg")

    def set_enabled(self, ok):
        self["state"] = "normal" if ok else "disabled"
        self._draw(self.bg0 if ok else "#3a3a46")

    def set_text(self, t):
        self.itemconfig(self.text_id, text=t)


class Launcher(tk.Tk):
    def __init__(self):
        super().__init__()
        self.cfg = load_cfg()
        self.title(LAUNCHER_NAME)
        self.geometry("860x600")
        self.minsize(860, 600)
        self.configure(bg=BG)
        try:
            self.iconbitmap(res("icon.ico"))
        except Exception:
            pass
        self._style()
        self._ui()
        threading.Thread(target=self._load_versions, daemon=True).start()
        threading.Thread(target=self._load_news, daemon=True).start()

    # ---------- общий стиль ----------
    def _style(self):
        s = ttk.Style(self)
        s.theme_use("clam")
        s.configure("TCombobox", fieldbackground=PANEL, background=PANEL, foreground=TEXT,
                     arrowcolor=TEXT, bordercolor=PANEL, lightcolor=PANEL, darkcolor=PANEL)
        s.map("TCombobox", fieldbackground=[("readonly", PANEL)])
        s.configure("Horizontal.TProgressbar", background=ACCENT, troughcolor=PANEL, bordercolor=PANEL, lightcolor=ACCENT, darkcolor=ACCENT)

    def _label(self, parent, text, size=10, color=TEXT, bold=False, bg=None):
        return tk.Label(parent, text=text, bg=bg or parent["bg"], fg=color,
                         font=("Segoe UI", size, "bold" if bold else "normal"))

    def _entry(self, parent, w=24):
        e = tk.Entry(parent, bg=PANEL, fg=TEXT, insertbackground=TEXT, relief="flat", width=w,
                      highlightthickness=1, highlightbackground="#2c2c3c", highlightcolor=ACCENT)
        return e

    # ---------- раскладка ----------
    def _ui(self):
        root = tk.Frame(self, bg=BG)
        root.pack(fill="both", expand=True)

        # ---- боковая панель ----
        side = tk.Frame(root, bg=PANEL, width=190)
        side.pack(side="left", fill="y")
        side.pack_propagate(False)
        try:
            self.logo_img = tk.PhotoImage(file=res("logo.png")).subsample(2, 2)
            tk.Label(side, image=self.logo_img, bg=PANEL).pack(pady=(26, 6))
        except Exception:
            pass
        self._label(side, LAUNCHER_NAME, 15, ACCENT, True, bg=PANEL).pack()
        self._label(side, "Minecraft Launcher", 8, SUBTEXT, bg=PANEL).pack(pady=(0, 20))

        self.profile_box = tk.Listbox(side, bg=BG, fg=TEXT, selectbackground=ACCENT, selectforeground="white",
                                       relief="flat", highlightthickness=0, font=("Segoe UI", 10), height=5)
        self.profile_box.pack(fill="x", padx=14)
        self.profile_box.bind("<<ListboxSelect>>", self._on_profile_select)
        pbtns = tk.Frame(side, bg=PANEL)
        pbtns.pack(fill="x", padx=14, pady=6)
        tk.Button(pbtns, text="+", bg=BG, fg=ACCENT, relief="flat", width=3, command=self._add_profile).pack(side="left")
        tk.Button(pbtns, text="−", bg=BG, fg=DANGER, relief="flat", width=3, command=self._del_profile).pack(side="left", padx=4)
        self._refresh_profiles()

        tk.Frame(side, bg="#2a2a38", height=1).pack(fill="x", padx=14, pady=16)
        tk.Button(side, text="📁 Папка игры", bg=PANEL, fg=SUBTEXT, relief="flat", anchor="w",
                  command=lambda: os.startfile(MC_DIR)).pack(fill="x", padx=14)
        tk.Button(side, text="🌐 Сайт Minecraft", bg=PANEL, fg=SUBTEXT, relief="flat", anchor="w",
                  command=lambda: __import__("webbrowser").open("https://minecraft.net")).pack(fill="x", padx=14, pady=4)

        # ---- главная колонка ----
        main = tk.Frame(root, bg=BG)
        main.pack(side="left", fill="both", expand=True, padx=28, pady=22)

        card = tk.Frame(main, bg=PANEL)
        card.pack(fill="x")
        inner = tk.Frame(card, bg=PANEL, padx=20, pady=16)
        inner.pack(fill="x")
        inner.columnconfigure(1, weight=1)

        self._label(inner, "Ник", bg=PANEL).grid(row=0, column=0, sticky="w", pady=4)
        self.nick = self._entry(inner, 30)
        self.nick.grid(row=0, column=1, sticky="ew", pady=4)

        self._label(inner, "Версия", bg=PANEL).grid(row=1, column=0, sticky="w", pady=4)
        vf = tk.Frame(inner, bg=PANEL)
        vf.grid(row=1, column=1, sticky="ew", pady=4)
        self.version = ttk.Combobox(vf, state="readonly", width=24)
        self.version.pack(side="left")
        self.snap = tk.BooleanVar()
        tk.Checkbutton(vf, text="снапшоты", variable=self.snap, bg=PANEL, fg=SUBTEXT, selectcolor=BG,
                       activebackground=PANEL, command=self._fill_versions).pack(side="left", padx=10)

        self._label(inner, "Загрузчик", bg=PANEL).grid(row=2, column=0, sticky="w", pady=4)
        self.loader = ttk.Combobox(inner, state="readonly", values=["Vanilla", "Forge", "Fabric"], width=27)
        self.loader.grid(row=2, column=1, sticky="w", pady=4)

        self._label(inner, "RAM", bg=PANEL).grid(row=3, column=0, sticky="w", pady=4)
        rf = tk.Frame(inner, bg=PANEL)
        rf.grid(row=3, column=1, sticky="ew", pady=4)
        self.ram = tk.Scale(rf, from_=1, to=16, orient="horizontal", bg=PANEL, fg=TEXT, troughcolor=BG,
                            highlightthickness=0, length=230, showvalue=0, command=lambda v: self.ram_lbl.config(text=f"{v} ГБ"))
        self.ram.pack(side="left")
        self.ram_lbl = self._label(rf, "4 ГБ", bg=PANEL, color=SUBTEXT)
        self.ram_lbl.pack(side="left", padx=10)

        self._label(inner, "Java", bg=PANEL).grid(row=4, column=0, sticky="w", pady=4)
        jf = tk.Frame(inner, bg=PANEL)
        jf.grid(row=4, column=1, sticky="ew", pady=4)
        self.java = self._entry(jf, 22)
        self.java.pack(side="left")
        tk.Button(jf, text="Обзор", bg=BG, fg=TEXT, relief="flat", command=self._pick_java).pack(side="left", padx=6)
        self._label(inner, "Пусто — Java скачается автоматически", 8, SUBTEXT, bg=PANEL).grid(row=5, column=1, sticky="w")

        # ---- новости ----
        news_card = tk.Frame(main, bg=PANEL)
        news_card.pack(fill="both", expand=True, pady=(16, 0))
        nh = tk.Frame(news_card, bg=PANEL)
        nh.pack(fill="x", padx=16, pady=(12, 4))
        self._label(nh, "Новости", 11, TEXT, True, bg=PANEL).pack(side="left")
        self.news_list = tk.Frame(news_card, bg=PANEL)
        self.news_list.pack(fill="both", expand=True, padx=16, pady=(0, 12))
        self._label(self.news_list, "Загрузка новостей...", 9, SUBTEXT, bg=PANEL).pack(anchor="w")

        # ---- статус + кнопки ----
        bottom = tk.Frame(main, bg=BG)
        bottom.pack(fill="x", pady=(14, 0))
        self.status = self._label(bottom, "Загрузка версий...", 9, SUBTEXT)
        self.status.pack(anchor="w")
        self.bar = ttk.Progressbar(bottom, length=100, mode="determinate")
        self.bar.pack(fill="x", pady=(4, 10))

        btns = tk.Frame(bottom, bg=BG)
        btns.pack(fill="x")
        self.play = RoundButton(btns, "▶  ИГРАТЬ", self._start, bg=ACCENT, w=220, h=46)
        self.play.pack(side="left")
        self.opt = RoundButton(btns, "⚡ Оптимизировать", self._optimize, bg=PANEL2, fg=TEXT, w=190, h=46)
        self.opt.pack(side="left", padx=10)

        self._load_active_profile()

    # ---------- профили ----------
    def _refresh_profiles(self):
        self.profile_box.delete(0, "end")
        for p in self.cfg["profiles"]:
            self.profile_box.insert("end", "  " + p["name"])
        self.profile_box.selection_clear(0, "end")
        self.profile_box.selection_set(self.cfg["active"])

    def _save_current_profile(self):
        if not hasattr(self, "nick"):
            return
        p = self.cfg["profiles"][self.cfg["active"]]
        p.update(nick=self.nick.get().strip(), version=self.version.get(), loader=self.loader.get(),
                  ram=int(self.ram.get()), java=self.java.get().strip())
        self.cfg["snapshots"] = self.snap.get()
        save_cfg(self.cfg)

    def _load_active_profile(self):
        p = self.cfg["profiles"][self.cfg["active"]]
        self.nick.delete(0, "end"); self.nick.insert(0, p["nick"])
        self.loader.set(p["loader"])
        self.ram.set(p["ram"]); self.ram_lbl.config(text=f"{p['ram']} ГБ")
        self.java.delete(0, "end"); self.java.insert(0, p["java"])
        self.snap.set(self.cfg.get("snapshots", False))
        self._wanted_version = p["version"]
        self._fill_versions()

    def _on_profile_select(self, _evt=None):
        sel = self.profile_box.curselection()
        if not sel or sel[0] == self.cfg["active"]:
            return
        self._save_current_profile()
        self.cfg["active"] = sel[0]
        self._load_active_profile()

    def _add_profile(self):
        self._save_current_profile()
        name = f"Профиль {len(self.cfg['profiles']) + 1}"
        self.cfg["profiles"].append({"name": name, "nick": "Player", "version": self.version.get(),
                                      "loader": "Vanilla", "ram": 4, "java": ""})
        self.cfg["active"] = len(self.cfg["profiles"]) - 1
        save_cfg(self.cfg)
        self._refresh_profiles()
        self._load_active_profile()

    def _del_profile(self):
        if len(self.cfg["profiles"]) <= 1:
            messagebox.showinfo(LAUNCHER_NAME, "Должен остаться хотя бы один профиль")
            return
        i = self.cfg["active"]
        if not messagebox.askyesno(LAUNCHER_NAME, f"Удалить профиль «{self.cfg['profiles'][i]['name']}»?"):
            return
        del self.cfg["profiles"][i]
        self.cfg["active"] = max(0, i - 1)
        save_cfg(self.cfg)
        self._refresh_profiles()
        self._load_active_profile()

    # ---------- java ----------
    def _pick_java(self):
        p = filedialog.askopenfilename(title="Выберите java.exe / javaw.exe",
                                        filetypes=[("Java", "java*.exe"), ("Все", "*.*")])
        if p:
            self.java.delete(0, "end")
            self.java.insert(0, p)

    # ---------- версии ----------
    def _load_versions(self):
        try:
            self.all_versions = mll.utils.get_version_list()
            self.after(0, self._fill_versions)
            self.after(0, lambda: self._set_status("Готово"))
        except Exception as e:
            self.after(0, lambda: self._set_status(f"Нет интернета? {e}"))

    def _fill_versions(self):
        if not hasattr(self, "all_versions"):
            return
        types = ("release", "snapshot") if self.snap.get() else ("release",)
        ids = [v["id"] for v in self.all_versions if v["type"] in types]
        self.version["values"] = ids
        want = getattr(self, "_wanted_version", "")
        self.version.set(want if want in ids else (ids[0] if ids else ""))

    # ---------- новости ----------
    def _load_news(self):
        try:
            req = urllib.request.Request(
                "https://launchercontent.mojang.com/v2/news.json",
                headers={"User-Agent": f"{LAUNCHER_NAME}/1.0"})
            with urllib.request.urlopen(req, timeout=10) as r:
                data = json.load(r)
            items = data.get("entries", [])[:5]
            self.after(0, lambda: self._render_news(items))
        except Exception:
            self.after(0, lambda: self._render_news(None))

    def _render_news(self, items):
        for w in self.news_list.winfo_children():
            w.destroy()
        if not items:
            self._label(self.news_list, "Новости недоступны (нет интернета)", 9, SUBTEXT, bg=PANEL).pack(anchor="w")
            return
        for it in items:
            row = tk.Frame(self.news_list, bg=PANEL)
            row.pack(fill="x", pady=4)
            tk.Frame(row, bg=ACCENT, width=3).pack(side="left", fill="y")
            txt = tk.Frame(row, bg=PANEL)
            txt.pack(side="left", fill="x", expand=True, padx=8)
            self._label(txt, it.get("title", ""), 10, TEXT, True, bg=PANEL).pack(anchor="w")
            self._label(txt, (it.get("text", "") or "")[:90], 8, SUBTEXT, bg=PANEL).pack(anchor="w")

    # ---------- запуск ----------
    def _set_status(self, t):
        self.status.config(text=t)

    def _cb(self):
        return {
            "setStatus": lambda t: self.after(0, self._set_status, t),
            "setProgress": lambda v: self.after(0, lambda: self.bar.configure(value=v)),
            "setMax": lambda m: self.after(0, lambda: self.bar.configure(maximum=max(m, 1))),
        }

    def _start(self):
        nick = self.nick.get().strip()
        if not (3 <= len(nick) <= 16):
            messagebox.showwarning(LAUNCHER_NAME, "Ник должен быть от 3 до 16 символов")
            return
        self._save_current_profile()
        self.play.set_enabled(False)
        self.play.set_text("ЗАПУСК...")
        threading.Thread(target=self._run, daemon=True).start()

    def _run(self):
        c = self.cfg["profiles"][self.cfg["active"]]
        mc, cb = c["version"], self._cb()
        try:
            if c["loader"] == "Forge":
                fv = mll.forge.find_forge_version(mc)
                if not fv:
                    raise RuntimeError(f"Forge для {mc} не найден")
                run_id = mll.forge.forge_to_installed_version(fv)
                if not os.path.isdir(os.path.join(MC_DIR, "versions", run_id)):
                    mll.forge.install_forge_version(fv, MC_DIR, callback=cb)
            elif c["loader"] == "Fabric":
                lv = mll.fabric.get_latest_loader_version()
                run_id = f"fabric-loader-{lv}-{mc}"
                if not os.path.isdir(os.path.join(MC_DIR, "versions", run_id)):
                    mll.fabric.install_fabric(mc, MC_DIR, loader_version=lv, callback=cb)
            else:
                run_id = mc
                mll.install.install_minecraft_version(mc, MC_DIR, callback=cb)

            opts = {
                "username": c["nick"],
                "uuid": str(uuid.uuid3(uuid.NAMESPACE_DNS, "OfflinePlayer:" + c["nick"])),
                "token": "0",
                "jvmArguments": [f"-Xmx{c['ram']}G", f"-Xms{min(2, c['ram'])}G",
                                 "-XX:+UseG1GC", "-XX:+ParallelRefProcEnabled", "-XX:MaxGCPauseMillis=200",
                                 "-XX:+UnlockExperimentalVMOptions", "-XX:+DisableExplicitGC",
                                 "-XX:G1NewSizePercent=30", "-XX:G1ReservePercent=20"],
                "launcherName": LAUNCHER_NAME,
            }
            if c["java"]:
                opts["executablePath"] = c["java"]

            cmd = mll.command.get_minecraft_command(run_id, MC_DIR, opts)
            self.after(0, self._set_status, "Игра запущена!")
            subprocess.Popen(cmd, cwd=MC_DIR, creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        except Exception as e:
            self.after(0, lambda: messagebox.showerror(LAUNCHER_NAME, str(e)))
            self.after(0, self._set_status, "Ошибка")
        finally:
            self.after(0, lambda: self.play.set_enabled(True))
            self.after(0, lambda: self.play.set_text("▶  ИГРАТЬ"))

    # ---------- оптимизация ----------
    OPT_MODS = ["fabric-api", "sodium", "lithium", "ferrite-core", "entityculling", "immediatelyfast"]
    OPT_OPTIONS = {
        "graphicsMode": "0", "renderDistance": "8", "simulationDistance": "6", "particles": "2",
        "entityShadows": "false", "renderClouds": '"false"', "maxFps": "260", "enableVsync": "false",
        "biomeBlendRadius": "0", "mipmapLevels": "0", "ao": "false", "entityDistanceScaling": "0.75",
    }

    def _optimize(self):
        mc = self.version.get()
        if not mc:
            return
        if not messagebox.askyesno(LAUNCHER_NAME,
                f"Оптимизировать Minecraft {mc}?\n\n"
                "• Скачаю Sodium, Lithium, FerriteCore, EntityCulling, ImmediatelyFast и Fabric API\n"
                "• Поставлю быстрые настройки графики\n"
                "• Загрузчик переключится на Fabric"):
            return
        self.opt.set_enabled(False)
        threading.Thread(target=self._opt_run, args=(mc,), daemon=True).start()

    def _opt_run(self, mc):
        done, skipped = [], []
        try:
            path = os.path.join(MC_DIR, "options.txt")
            opts = {}
            if os.path.exists(path):
                with open(path, encoding="utf-8") as f:
                    for line in f:
                        if ":" in line:
                            k, v = line.rstrip("\n").split(":", 1)
                            opts[k] = v
            opts.update(self.OPT_OPTIONS)
            with open(path, "w", encoding="utf-8") as f:
                f.write("".join(f"{k}:{v}\n" for k, v in opts.items()))

            mods = os.path.join(MC_DIR, "mods")
            os.makedirs(mods, exist_ok=True)
            q = urllib.parse.urlencode({"loaders": '["fabric"]', "game_versions": f'["{mc}"]'})
            for i, slug in enumerate(self.OPT_MODS):
                self.after(0, self._set_status, f"Скачиваю {slug} ({i + 1}/{len(self.OPT_MODS)})...")
                req = urllib.request.Request(f"https://api.modrinth.com/v2/project/{slug}/version?{q}",
                                              headers={"User-Agent": f"{LAUNCHER_NAME}/1.0"})
                with urllib.request.urlopen(req, timeout=20) as r:
                    versions = json.load(r)
                if not versions:
                    skipped.append(slug)
                    continue
                files = versions[0]["files"]
                fl = next((x for x in files if x.get("primary")), files[0])
                dest = os.path.join(mods, fl["filename"])
                if not os.path.exists(dest):
                    dl = urllib.request.Request(fl["url"], headers={"User-Agent": f"{LAUNCHER_NAME}/1.0"})
                    with urllib.request.urlopen(dl, timeout=60) as r, open(dest, "wb") as out:
                        out.write(r.read())
                done.append(slug)

            self.after(0, lambda: self.loader.set("Fabric"))
            msg = "Готово! Установлено: " + ", ".join(done)
            if skipped:
                msg += "\nНет для этой версии: " + ", ".join(skipped)
            self.after(0, lambda: messagebox.showinfo(LAUNCHER_NAME, msg))
            self.after(0, self._set_status, "Оптимизация завершена")
        except Exception as e:
            self.after(0, lambda: messagebox.showerror(LAUNCHER_NAME, f"Ошибка оптимизации: {e}"))
            self.after(0, self._set_status, "Ошибка")
        finally:
            self.after(0, lambda: self.opt.set_enabled(True))


if __name__ == "__main__":
    Launcher().mainloop()
