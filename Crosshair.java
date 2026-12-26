package dev.aurora;

import net.minecraft.client.gui.DrawContext;

public final class Crosshair {
    public static final String[] STYLES = {"Крест", "Точка", "Крест с точкой", "Круг", "Квадрат",
            "Т-образный", "Галочка", "Икс", "Ромб", "Свой пиксельный"};
    public static final int GRID = 11;

    public static boolean pixel(int i) {
        String s = Config.data.crossPixels;
        return i < s.length() && s.charAt(i) == '1';
    }

    public static void setPixel(int i, boolean value) {
        StringBuilder s = new StringBuilder(Config.data.crossPixels);
        while (s.length() < GRID * GRID) s.append('0');
        s.setCharAt(i, value ? '1' : '0');
        Config.data.crossPixels = s.toString();
    }

    public static void draw(DrawContext ctx, float cx, float cy, float cooldown, boolean onTarget) {
        Config c = Config.data;
        int rgb = onTarget && c.crossTargetColor ? c.crossHoverRgb : c.crossPaint.at(0);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cx + c.crossX, cy + c.crossY);
        if (c.crossSpin != 0) {
            float turn = (System.currentTimeMillis() % 360000) / 1000f;
            ctx.getMatrices().rotate(turn * c.crossSpin);
        }
        int gap = c.crossGap + (c.crossDynamic ? (int) ((1 - cooldown) * 5) : 0);
        if (c.crossOutline) shape(ctx, gap, 1, 0xFF000000);
        shape(ctx, gap, 0, 0xFF000000 | rgb);
        ctx.getMatrices().popMatrix();
    }

    private static void shape(DrawContext ctx, int gap, int grow, int color) {
        Config c = Config.data;
        int len = c.crossSize;
        int th = c.crossThickness;
        int a = -(th / 2), b = a + th;
        int r = gap + len;
        switch (c.crossStyle) {
            case 1 -> rect(ctx, a, a, b, b, grow, color);
            case 3 -> {
                for (int i = 0; i < 48; i++) {
                    double t = Math.PI * 2 * i / 48;
                    int x = (int) Math.round(Math.cos(t) * r), y = (int) Math.round(Math.sin(t) * r);
                    rect(ctx, x + a, y + a, x + b, y + b, grow, color);
                }
            }
            case 4 -> {
                rect(ctx, -r, -r, r + 1, -r + th, grow, color);
                rect(ctx, -r, r + 1 - th, r + 1, r + 1, grow, color);
                rect(ctx, -r, -r, -r + th, r + 1, grow, color);
                rect(ctx, r + 1 - th, -r, r + 1, r + 1, grow, color);
            }
            case 6, 7, 8 -> {
                for (int i = 0; i <= (c.crossStyle == 8 ? r : len); i++) {
                    if (c.crossStyle == 8) { // ромб
                        for (int sx = -1; sx <= 1; sx += 2)
                            for (int sy = -1; sy <= 1; sy += 2)
                                rect(ctx, sx * i + a, sy * (r - i) + a, sx * i + b, sy * (r - i) + b, grow, color);
                    } else {
                        int d = gap + i;
                        for (int sx = -1; sx <= 1; sx += 2) {
                            rect(ctx, sx * d + a, d + a, sx * d + b, d + b, grow, color);
                            if (c.crossStyle == 7) rect(ctx, sx * d + a, -d + a, sx * d + b, -d + b, grow, color);
                        }
                    }
                }
            }
            case 9 -> {
                for (int i = 0; i < GRID * GRID; i++) {
                    if (!pixel(i)) continue;
                    int x = (i % GRID - GRID / 2) * th, y = (i / GRID - GRID / 2) * th;
                    rect(ctx, x, y, x + th, y + th, grow, color);
                }
            }
            default -> { // крест, крест с точкой, Т-образный
                rect(ctx, -r, a, -gap, b, grow, color);
                rect(ctx, gap + 1, a, r + 1, b, grow, color);
                if (c.crossStyle != 5) rect(ctx, a, -r, b, -gap, grow, color);
                rect(ctx, a, gap + 1, b, r + 1, grow, color);
                if (c.crossStyle == 2) rect(ctx, a, a, b, b, grow, color);
            }
        }
    }

    private static void rect(DrawContext ctx, int x1, int y1, int x2, int y2, int grow, int color) {
        ctx.fill(x1 - grow, y1 - grow, x2 + grow, y2 + grow, color);
    }
}
