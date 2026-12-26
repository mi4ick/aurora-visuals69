package dev.aurora;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Перетаскивание элементов мышью, колесо меняет размер, ПКМ сбрасывает. */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private Hud.Element dragged;
    private double grabX, grabY;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("Редактор HUD"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x50000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "Тяните мышью. Колесо: размер. ПКМ: сброс. Esc: назад",
                width / 2, 30, 0xFFFFFFFF);
        for (Hud.Element e : Hud.Element.values()) {
            if (!Config.on(e.module)) continue;
            Hud.draw(ctx, e, true);
            Config.Pos p = e.pos();
            int x = (int) (p.x * width), y = (int) (p.y * height);
            int w = (int) (e.width * p.scale), h = (int) (e.height * p.scale);
            int color = over(e, mouseX, mouseY) || e == dragged ? 0xFF000000 | Config.color(0) : 0x60FFFFFF;
            ctx.fill(x - 1, y - 1, x + w + 1, y, color);
            ctx.fill(x - 1, y + h, x + w + 1, y + h + 1, color);
            ctx.fill(x - 1, y, x, y + h, color);
            ctx.fill(x + w, y, x + w + 1, y + h, color);
        }
    }

    private boolean over(Hud.Element e, double mouseX, double mouseY) {
        Config.Pos p = e.pos();
        double x = p.x * width, y = p.y * height;
        return mouseX >= x && mouseX < x + e.width * p.scale && mouseY >= y && mouseY < y + e.height * p.scale;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (Hud.Element e : Hud.Element.values()) {
            if (!Config.on(e.module) || !over(e, click.x(), click.y())) continue;
            if (click.button() == 1) {
                Config.data.hud.remove(e.name());
            } else {
                dragged = e;
                grabX = click.x() - e.pos().x * width;
                grabY = click.y() - e.pos().y * height;
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragged == null) return false;
        Config.Pos p = dragged.pos();
        p.x = (float) Math.max(0, Math.min(0.98, (click.x() - grabX) / width));
        p.y = (float) Math.max(0, Math.min(0.97, (click.y() - grabY) / height));
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragged = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        for (Hud.Element e : Hud.Element.values()) {
            if (!Config.on(e.module) || !over(e, mouseX, mouseY)) continue;
            Config.Pos p = e.pos();
            p.scale = (float) Math.max(0.5, Math.min(3.0, p.scale + Math.signum(vertical) * 0.1));
            return true;
        }
        return false;
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
