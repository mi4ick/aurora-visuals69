package dev.aurora;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Окно с вкладками. Двигается за заголовок, размер задаётся на вкладке «Меню». */
public class MenuScreen extends Screen {
    private static final String[] TABS = {"Модули", "Цвета", "Прицел", "Аура", "Прыжок", "Меню"};
    private static final int W = 340;
    private static final int H = 220;

    private static int tab = 0;
    private final List<Row> rows = new ArrayList<>();
    private int scroll = 0;
    private Row active;
    private int activeTop;
    private boolean moving;
    private double grabX, grabY;
    private float scale = 1f;

    public MenuScreen() {
        super(Text.literal("Aurora Visuals"));
    }

    @Override
    protected void init() {
        build();
        fitScale();
    }

    private void fitScale() {
        scale = Math.min(Config.data.menuScale, Math.min(width / (float) W, height / (float) H));
    }

    private float left() {
        return Math.max(0, Math.min(width - W * scale, (width - W * scale) / 2 + Config.data.menuX));
    }

    private float top() {
        return Math.max(0, Math.min(height - H * scale, (height - H * scale) / 2 + Config.data.menuY));
    }

    private void build() {
        rows.clear();
        Config c = Config.data;
        switch (tab) {
            case 0 -> {
                for (Module m : Module.values()) rows.add(Row.toggle(m.title, () -> Config.on(m), v -> Config.set(m, v)));
            }
            case 1 -> {
                rows.add(Row.cycle("Тема", Config.THEMES, () -> c.theme, v -> c.theme = v));
                Collections.addAll(rows, Row.color("Свой цвет 1", () -> c.color1, v -> {
                    c.color1 = v;
                    c.theme = 4;
                }));
                Collections.addAll(rows, Row.color("Свой цвет 2", () -> c.color2, v -> {
                    c.color2 = v;
                    c.theme = 4;
                }));
            }
            case 2 -> {
                rows.add(Row.cycle("Вид", Crosshair.STYLES, () -> c.crossStyle, v -> c.crossStyle = v));
                rows.add(Row.pixels());
                rows.add(Row.integer("Размер", 1, 20, () -> c.crossSize, v -> c.crossSize = v));
                rows.add(Row.integer("Зазор", 0, 12, () -> c.crossGap, v -> c.crossGap = v));
                rows.add(Row.integer("Толщина", 1, 5, () -> c.crossThickness, v -> c.crossThickness = v));
                rows.add(Row.integer("Сдвиг по X", -60, 60, () -> c.crossX, v -> c.crossX = v));
                rows.add(Row.integer("Сдвиг по Y", -60, 60, () -> c.crossY, v -> c.crossY = v));
                rows.add(Row.integer("Вращение", -5, 5, () -> c.crossSpin, v -> c.crossSpin = v));
                rows.add(Row.toggle("Расширяется после удара (выкл = статичный)",
                        () -> c.crossDynamic, v -> c.crossDynamic = v));
                rows.add(Row.toggle("Чёрная обводка", () -> c.crossOutline, v -> c.crossOutline = v));
                rows.add(Row.toggle("Менять цвет при наведении", () -> c.crossTargetColor, v -> c.crossTargetColor = v));
                Collections.addAll(rows, Row.color("Цвет при наведении", () -> c.crossHoverRgb, v -> c.crossHoverRgb = v));
                paint("прицела", c.crossPaint);
            }
            case 3 -> {
                rows.add(Row.toggle("Аура (кроме игроков)", () -> Config.on(Module.AURA), v -> Config.set(Module.AURA, v)));
                rows.add(Row.cycle("Вид", Effects.AURA_STYLES, () -> c.auraStyle, v -> c.auraStyle = v));
                rows.add(Row.integer("Количество точек", 4, 48, () -> c.auraPoints, v -> c.auraPoints = v));
                rows.add(Row.decimal("Радиус", 0.5, 3, () -> c.auraRadius, v -> c.auraRadius = v));
                rows.add(Row.decimal("Скорость", 0, 4, () -> c.auraSpeed, v -> c.auraSpeed = v));
                rows.add(Row.decimal("Размер точек", 0.3, 2, () -> c.auraSize, v -> c.auraSize = v));
                rows.add(Row.integer("Дальность, блоков", 3, 32, () -> c.auraRange, v -> c.auraRange = v));
                paint("ауры", c.auraPaint);
            }
            case 4 -> {
                rows.add(Row.cycle("Анимация", Effects.JUMP_STYLES, () -> c.jumpStyle, v -> c.jumpStyle = v));
                rows.add(Row.decimal("Радиус", 0.3, 3, () -> c.jumpRadius, v -> c.jumpRadius = v));
                rows.add(Row.integer("Длительность, тиков", 6, 40, () -> c.jumpLength, v -> c.jumpLength = v));
                rows.add(Row.decimal("Размер точек", 0.3, 2, () -> c.jumpSize, v -> c.jumpSize = v));
                paint("прыжка", c.jumpPaint);
            }
            default -> {
                rows.add(Row.action("Двигать и менять размер HUD", () -> client.setScreen(new HudEditorScreen(this))));
                rows.add(Row.action("Сбросить положение HUD", () -> c.hud.clear()));
                rows.add(Row.decimal("Размер меню (после отпускания)", 0.6, 2, () -> c.menuScale, v -> c.menuScale = v));
                rows.add(Row.integer("Прозрачность фона HUD, %", 0, 100, () -> c.bgOpacity, v -> c.bgOpacity = v));
                rows.add(Row.toggle("Цветная полоска на панелях", () -> c.accentLine, v -> c.accentLine = v));
                rows.add(Row.cycle("Время суток", Config.TIMES, () -> c.time, v -> c.time = v));
                rows.add(Row.decimal("Размер частиц (удар, след)", 0.3, 2, () -> c.particleSize, v -> c.particleSize = v));
                rows.add(Row.integer("Частиц при ударе", 4, 60, () -> c.hitCount, v -> c.hitCount = v));
                rows.add(Row.integer("Светлячки: раз в N тиков", 1, 10, () -> c.ambientRate, v -> c.ambientRate = v));
                rows.add(Row.integer("Размер маркера удара", 5, 16, () -> c.markerSize, v -> c.markerSize = v));
            }
        }
    }

    private void paint(String what, Config.Paint p) {
        rows.add(Row.toggle("Свой цвет " + what + " (выкл = тема)", () -> p.own, v -> p.own = v));
        Collections.addAll(rows, Row.color("Цвет " + what, () -> p.rgb, v -> {
            p.rgb = v;
            p.own = true;
        }));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(left(), top());
        ctx.getMatrices().scale(scale, scale);
        ctx.fill(0, 0, W, H, 0xF00E0E16);
        Hud.gradient(ctx, 0, 0, W, 2);
        Row.text(ctx, "Aurora Visuals 1.3  (тяните за заголовок)", 8, 8);
        for (int i = 0; i < TABS.length; i++) {
            int y = 26 + i * 18;
            ctx.fill(6, y, 84, y + 16, i == tab ? 0x80000000 | Config.color(0) : 0xD0181826);
            Row.text(ctx, TABS[i], 12, y + 4);
        }
        int y = 26;
        for (int i = scroll; i < rows.size() && y + rows.get(i).height() <= H - 4; i++) {
            rows.get(i).draw(ctx, 92, y);
            y += rows.get(i).height() + 2;
        }
        if (scroll > 0 || y > H - 40) Row.text(ctx, "колесо", 12, H - 14);
        ctx.getMatrices().popMatrix();

        if (tab == 2) {
            // Предпросмотр прицела рядом с окном
            float px = left() + W * scale + 30 < width ? left() + W * scale + 20 : width - 24;
            Crosshair.draw(ctx, px - Config.data.crossX, top() + 30 - Config.data.crossY, 1f, false);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double x = (click.x() - left()) / scale;
        double y = (click.y() - top()) / scale;
        if (x >= 0 && x < W && y >= 0 && y < 22) {
            moving = true;
            grabX = click.x() - left();
            grabY = click.y() - top();
            return true;
        }
        for (int i = 0; i < TABS.length; i++) {
            int top = 26 + i * 18;
            if (x >= 6 && x < 84 && y >= top && y < top + 16) {
                tab = i;
                scroll = 0;
                build();
                return true;
            }
        }
        int rowTop = 26;
        for (int i = scroll; i < rows.size() && rowTop + rows.get(i).height() <= H - 4; i++) {
            Row row = rows.get(i);
            if (x >= 92 && x < 92 + Row.WIDTH && y >= rowTop && y < rowTop + row.height()) {
                if (row.draggable()) {
                    active = row;
                    activeTop = rowTop;
                }
                row.click(x - 92, y - rowTop, click.button());
                return true;
            }
            rowTop += row.height() + 2;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (moving) {
            Config.data.menuX = (int) (click.x() - grabX - (width - W * scale) / 2);
            Config.data.menuY = (int) (click.y() - grabY - (height - H * scale) / 2);
            return true;
        }
        if (active == null) return false;
        active.drag((click.x() - left()) / scale - 92, (click.y() - top()) / scale - activeTop);
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        moving = false;
        active = null;
        fitScale();
        Config.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(rows.size() - 1, scroll - (int) Math.signum(vertical)));
        return true;
    }

    @Override
    public void close() {
        Config.save();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
