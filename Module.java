package dev.aurora;

public enum Module {
    WATERMARK("Водяной знак, FPS, пинг"),
    COORDS("Координаты"),
    KEYSTROKES("Клавиши WASD"),
    ARMOR("Броня и прочность"),
    POTIONS("Эффекты зелий"),
    TOTEMS("Счётчик тотемов"),
    TARGET_HUD("Панель цели"),
    CROSSHAIR("Свой прицел"),
    HIT_MARKER("Маркер удара"),
    HIT_PARTICLES("Частицы удара"),
    JUMP_CIRCLE("Анимация прыжка"),
    TRAIL("След за игроком"),
    TARGET_RING("Кольцо вокруг цели"),
    AMBIENT("Светлячки вокруг"),
    AURA("Аура на мобах");

    public final String title;

    Module(String title) {
        this.title = title;
    }
}
