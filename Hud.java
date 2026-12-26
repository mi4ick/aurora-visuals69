package dev.aurora;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class Hud {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Передвигаемые элементы: положение по умолчанию в долях экрана и примерный размер. */
    public enum Element {
        WATERMARK(Module.WATERMARK, 0.01f, 0.02f, 160, 15),
        KEYSTROKES(Module.KEYSTROKES, 0.01f, 0.08f, 64, 64),
        POTIONS(Module.POTIONS, 0.01f, 0.40f, 110, 32),
        COORDS(Module.COORDS, 0.01f, 0.93f, 110, 15),
        TOTEMS(Module.TOTEMS, 0.28f, 0.93f, 34, 16),
        ARMOR_ROW(Module.ARMOR, 0.66f, 0.93f, 70, 16),
        TARGET(Module.TARGET_HUD, 0.54f, 0.56f, 120, 34);

        public final Module module;
        final float x, y;
        public final int width, height;

        Element(Module module, float x, float y, int width, int height) {
            this.module = module;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        public Config.Pos pos() {
            return Config.data.hud.computeIfAbsent(name(), k -> new Config.Pos(x, y));
        }
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.options.hudHidden) return;
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();

        if (!(mc.currentScreen instanceof HudEditorScreen)) {
            for (Element e : Element.values()) {
                if (Config.on(e.module)) draw(ctx, e, false);
            }
        }

        float cx = w / 2f, cy = h / 2f;
        if (Config.on(Module.CROSSHAIR) && mc.options.getPerspective().isFirstPerson()) {
            Crosshair.draw(ctx, cx, cy, player.getAttackCooldownProgress(0), Effects.hovered != null);
        }
        if (Config.on(Module.HIT_MARKER) && Effects.hitTicks > 0) {
            int color = 0xFF000000 | Config.color(1);
            int x0 = w / 2, y0 = h / 2;
            for (int i = Config.data.markerSize - 3; i <= Config.data.markerSize; i++) {
                for (int sx = -1; sx <= 1; sx += 2)
                    for (int sy = -1; sy <= 1; sy += 2)
                        ctx.fill(x0 + sx * i, y0 + sy * i, x0 + sx * i + 1, y0 + sy * i + 1, color);
            }
        }
    }

    /** preview = true в редакторе: пустые элементы показываются с примером. */
    public static void draw(DrawContext ctx, Element e, boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null) return;
        Config.Pos pos = e.pos();
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(pos.x * ctx.getScaledWindowWidth(), pos.y * ctx.getScaledWindowHeight());
        ctx.getMatrices().scale(pos.scale, pos.scale);

        switch (e) {
            case WATERMARK -> {
                int ping = 0;
                if (mc.getNetworkHandler() != null) {
                    PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
                    if (entry != null) ping = entry.getLatency();
                }
                panel(ctx, 0, 0, "Aurora  |  " + mc.getCurrentFps() + " FPS  |  " + ping + " ms");
            }
            case COORDS -> panel(ctx, 0, 0, String.format("XYZ  %d  %d  %d",
                    player.getBlockX(), player.getBlockY(), player.getBlockZ()));
            case KEYSTROKES -> {
                key(ctx, mc.options.forwardKey, "W", 22, 0, 20);
                key(ctx, mc.options.leftKey, "A", 0, 22, 20);
                key(ctx, mc.options.backKey, "S", 22, 22, 20);
                key(ctx, mc.options.rightKey, "D", 44, 22, 20);
                key(ctx, mc.options.jumpKey, "___", 0, 44, 64);
            }
            case POTIONS -> {
                int y = 0;
                for (StatusEffectInstance effect : player.getStatusEffects()) {
                    String name = effect.getEffectType().value().getName().getString();
                    int seconds = effect.getDuration() / 20;
                    String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
                    panel(ctx, 0, y, name + " " + (effect.getAmplifier() + 1) + "  " + time);
                    y += 17;
                }
                if (y == 0 && preview) panel(ctx, 0, 0, "Эффект 1  1:00");
            }
            case TOTEMS -> {
                int count = 0;
                for (int i = 0; i < player.getInventory().size(); i++) {
                    ItemStack stack = player.getInventory().getStack(i);
                    if (stack.isOf(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
                }
                if (count > 0 || preview) {
                    ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), 0, 0);
                    ctx.drawTextWithShadow(mc.textRenderer, "x" + count, 18, 5, 0xFFFFFFFF);
                }
            }
            case ARMOR_ROW -> {
                int x = 0;
                for (EquipmentSlot slot : ARMOR) {
                    ItemStack stack = player.getEquippedStack(slot);
                    if (stack.isEmpty()) continue;
                    ctx.drawItem(stack, x, 0);
                    ctx.drawStackOverlay(mc.textRenderer, stack, x, 0);
                    x += 18;
                }
                if (x == 0 && preview) panel(ctx, 0, 0, "Броня");
            }
            case TARGET -> {
                LivingEntity target = Effects.target != null ? Effects.target : (preview ? player : null);
                if (target != null) {
                    ctx.fill(0, 0, 120, 34, background());
                    ctx.drawTextWithShadow(mc.textRenderer, target.getName(), 6, 5, 0xFFFFFFFF);
                    String hp = String.format("%.1f HP", target.getHealth() + target.getAbsorptionAmount());
                    ctx.drawTextWithShadow(mc.textRenderer, hp, 6, 16, 0xFFBBBBCC);
                    float part = Math.max(0, Math.min(1, target.getHealth() / target.getMaxHealth()));
                    ctx.fill(6, 28, 114, 30, 0xFF2A2A36);
                    gradient(ctx, 6, 28, (int) (108 * part), 2);
                }
            }
        }
        ctx.getMatrices().popMatrix();
    }

    private static int background() {
        return (Config.data.bgOpacity * 255 / 100) << 24 | 0x101018;
    }

    private static void panel(DrawContext ctx, int x, int y, String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int width = mc.textRenderer.getWidth(text) + 12;
        ctx.fill(x, y, x + width, y + 15, background());
        if (Config.data.accentLine) gradient(ctx, x, y, width, 1);
        ctx.drawTextWithShadow(mc.textRenderer, text, x + 6, y + 4, 0xFFFFFFFF);
    }

    private static void key(DrawContext ctx, KeyBinding key, String label, int x, int y, int width) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ctx.fill(x, y, x + width, y + 20, key.isPressed() ? 0xD0000000 | Config.color(0) : background());
        int textX = x + (width - mc.textRenderer.getWidth(label)) / 2;
        ctx.drawTextWithShadow(mc.textRenderer, label, textX, y + 6, 0xFFFFFFFF);
    }

    static void gradient(DrawContext ctx, int x, int y, int width, int height) {
        for (int i = 0; i < width; i++) {
            ctx.fill(x + i, y, x + i + 1, y + height, 0xFF000000 | Config.color(i / (float) width));
        }
    }
}
