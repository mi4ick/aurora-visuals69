package dev.aurora;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.awt.Color;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Строка настроек в меню. Координаты клика даются относительно строки. */
public abstract class Row {
    public static final int WIDTH = 240;

    public int height() {
        return 16;
    }

    public abstract void draw(DrawContext ctx, int x, int y);

    public void click(double x, double y, int button) {
    }

    public void drag(double x, double y) {
        click(x, y, 0);
    }

    /** false для переключателей, чтобы они не мигали при перетаскивании. */
    public boolean draggable() {
        return true;
    }

    static void text(DrawContext ctx, String s, int x, int y) {
        ctx.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, s, x, y, 0xFFFFFFFF);
    }

    private static Row button(java.util.function.Supplier<String> label, IntConsumer action, BooleanSupplier lit) {
        return new Row() {
            public void draw(DrawContext ctx, int x, int y) {
                ctx.fill(x, y, x + WIDTH, y + 14, 0xD0181826);
                if (lit.getAsBoolean()) ctx.fill(x, y, x + 3, y + 14, 0xFF000000 | Config.color(0));
                text(ctx, label.get(), x + 8, y + 3);
            }

            public void click(double mx, double my, int button) {
                action.accept(button);
            }

            public boolean draggable() {
                return false;
            }
        };
    }

    public static Row action(String label, Runnable run) {
        return button(() -> label, b -> run.run(), () -> false);
    }

    public static Row toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
        return button(() -> label + ": " + (get.getAsBoolean() ? "вкл" : "выкл"),
                b -> set.accept(!get.getAsBoolean()), get);
    }

    /** ЛКМ листает вперёд, ПКМ назад. */
    public static Row cycle(String label, String[] names, IntSupplier get, IntConsumer set) {
        return button(() -> label + ": " + names[Math.floorMod(get.getAsInt(), names.length)],
                b -> set.accept(Math.floorMod(get.getAsInt() + (b == 1 ? -1 : 1), names.length)), () -> false);
    }

    public static Row slider(String label, double min, double max, double step, DoubleSupplier get, DoubleConsumer set) {
        return new Row() {
            public void draw(DrawContext ctx, int x, int y) {
                ctx.fill(x, y, x + WIDTH, y + 14, 0xD0181826);
                double part = Math.max(0, Math.min(1, (get.getAsDouble() - min) / (max - min)));
                ctx.fill(x, y + 12, x + (int) (WIDTH * part), y + 14, 0xFF000000 | Config.color(0));
                String value = step >= 1 ? String.valueOf((int) Math.round(get.getAsDouble()))
                        : String.format("%.1f", get.getAsDouble());
                text(ctx, label + ": " + value, x + 8, y + 2);
            }

            public void click(double mx, double my, int button) {
                double value = min + Math.max(0, Math.min(1, mx / WIDTH)) * (max - min);
                set.accept(Math.round(value / step) * step);
            }
        };
    }

    public static Row integer(String label, int min, int max, IntSupplier get, IntConsumer set) {
        return slider(label, min, max, 1, get::getAsInt, v -> set.accept((int) Math.round(v)));
    }

    public static Row decimal(String label, double min, double max, DoubleSupplier get, Consumer<Float> set) {
        return slider(label, min, max, 0.1, get, v -> set.accept((float) v));
    }

    /** Любой цвет: полоса оттенков и три ползунка RGB. */
    public static Row[] color(String label, IntSupplier get, IntConsumer set) {
        Row hue = new Row() {
            public void draw(DrawContext ctx, int x, int y) {
                text(ctx, label + String.format("  #%06X", get.getAsInt()), x, y + 3);
                ctx.fill(x + WIDTH - 40, y, x + WIDTH, y + 14, 0xFF000000 | get.getAsInt());
                for (int i = 0; i < WIDTH; i++) {
                    ctx.fill(x + i, y + 16, x + i + 1, y + 26, Color.HSBtoRGB(i / (float) WIDTH, 1f, 1f));
                }
            }

            public int height() {
                return 28;
            }

            public void click(double mx, double my, int button) {
                if (my < 16) return;
                float h = (float) Math.max(0, Math.min(1, mx / WIDTH));
                set.accept(Color.HSBtoRGB(h, 1f, 1f) & 0xFFFFFF);
            }
        };
        return new Row[]{hue,
                channel("Красный", 16, get, set), channel("Зелёный", 8, get, set), channel("Синий", 0, get, set)};
    }

    private static Row channel(String label, int shift, IntSupplier get, IntConsumer set) {
        return integer(label, 0, 255, () -> get.getAsInt() >> shift & 255,
                v -> set.accept(get.getAsInt() & ~(255 << shift) | v << shift));
    }

    /** Сетка 11x11 для своего прицела. ЛКМ рисует, ПКМ стирает. */
    public static Row pixels() {
        return new Row() {
            private static final int CELL = 10;
            private boolean paint = true;

            public int height() {
                return Crosshair.GRID * CELL + 4;
            }

            public void draw(DrawContext ctx, int x, int y) {
                for (int i = 0; i < Crosshair.GRID * Crosshair.GRID; i++) {
                    int px = x + i % Crosshair.GRID * CELL, py = y + i / Crosshair.GRID * CELL;
                    ctx.fill(px, py, px + CELL - 1, py + CELL - 1,
                            Crosshair.pixel(i) ? 0xFF000000 | Config.data.crossPaint.at(0) : 0xD0282838);
                }
                text(ctx, "ЛКМ: рисовать", x + 120, y + 30);
                text(ctx, "ПКМ: стирать", x + 120, y + 44);
            }

            public void click(double mx, double my, int button) {
                paint = button != 1;
                drag(mx, my);
            }

            public void drag(double mx, double my) {
                int col = (int) Math.floor(mx / CELL), row = (int) Math.floor(my / CELL);
                if (col >= 0 && row >= 0 && col < Crosshair.GRID && row < Crosshair.GRID) {
                    Crosshair.setPixel(row * Crosshair.GRID + col, paint);
                }
            }
        };
    }
}
