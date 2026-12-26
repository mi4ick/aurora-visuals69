package dev.aurora;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Config {
    public static final String[] THEMES = {"Аврора", "Закат", "Лёд", "Мята", "Свой", "Радуга"};
    private static final int[][] PRESETS = {
            {0x8B5CF6, 0x22D3EE}, {0xF97316, 0xEC4899}, {0x60A5FA, 0xE0F2FE}, {0x34D399, 0xA7F3D0}};
    public static final String[] TIMES = {"как на сервере", "утро", "день", "закат", "ночь"};
    private static final long[] TIME_VALUES = {-1, 1000, 6000, 12500, 18000};

    /** Цвет отдельного эффекта: из темы или свой. */
    public static final class Paint {
        public boolean own = false;
        public int rgb = 0xFFFFFF;

        public int at(float t) {
            return own ? rgb : color(t);
        }
    }

    /** Положение HUD-элемента в долях экрана и его масштаб. */
    public static final class Pos {
        public float x, y, scale = 1f;

        public Pos() {
        }

        public Pos(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }

    public Map<String, Boolean> modules = new LinkedHashMap<>();
    public Map<String, Pos> hud = new LinkedHashMap<>();

    public int theme = 0;
    public int color1 = 0xFF3B81, color2 = 0x3BD5FF;
    public int time = 0;

    public int bgOpacity = 70;
    public boolean accentLine = true;
    public float menuScale = 1f;
    public int menuX = 0, menuY = 0;

    public int crossStyle = 0, crossSize = 5, crossGap = 2, crossThickness = 1;
    public int crossX = 0, crossY = 0, crossSpin = 0;
    public boolean crossDynamic = true, crossOutline = true, crossTargetColor = true;
    public Paint crossPaint = new Paint();
    public int crossHoverRgb = 0xFF4040;
    public String crossPixels = "";

    public int auraStyle = 0, auraPoints = 16, auraRange = 12;
    public float auraRadius = 1f, auraSpeed = 1f, auraSize = 0.7f;
    public Paint auraPaint = new Paint();

    public int jumpStyle = 0, jumpLength = 12;
    public float jumpRadius = 1f, jumpSize = 0.7f;
    public Paint jumpPaint = new Paint();

    public float particleSize = 1f;
    public int hitCount = 20, ambientRate = 3, markerSize = 8;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aurora_visuals.json");

    public static Config data = load();

    private static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null && c.modules != null && c.hud != null) return c;
            }
        } catch (Exception e) {
            System.err.println("[Aurora] config read failed: " + e);
        }
        return new Config();
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(data));
        } catch (Exception e) {
            System.err.println("[Aurora] config write failed: " + e);
        }
    }

    public static boolean on(Module m) {
        return data.modules.getOrDefault(m.name(), true);
    }

    public static void set(Module m, boolean value) {
        data.modules.put(m.name(), value);
    }

    /** Цвет темы без альфа-канала, t от 0 до 1. */
    public static int color(float t) {
        if (data.theme == 5) {
            float hue = (System.currentTimeMillis() % 4000) / 4000f + t * 0.5f;
            return Color.HSBtoRGB(hue, 0.75f, 1f) & 0xFFFFFF;
        }
        int a, b;
        if (data.theme == 4) {
            a = data.color1;
            b = data.color2;
        } else {
            int[] p = PRESETS[Math.floorMod(data.theme, PRESETS.length)];
            a = p[0];
            b = p[1];
        }
        return lerp(a >> 16 & 255, b >> 16 & 255, t) << 16
                | lerp(a >> 8 & 255, b >> 8 & 255, t) << 8
                | lerp(a & 255, b & 255, t);
    }

    private static int lerp(int a, int b, float t) {
        return (int) (a + (b - a) * t);
    }

    public static long forcedTime() {
        return TIME_VALUES[Math.floorMod(data.time, TIME_VALUES.length)];
    }
}
