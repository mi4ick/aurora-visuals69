package dev.aurora;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public final class Effects {
    public static final String[] JUMP_STYLES = {"Кольцо", "Двойная волна", "Спираль", "Всплеск", "Звезда"};
    public static final String[] AURA_STYLES = {"Кольца", "Спираль", "Сфера", "Корона", "Вихрь"};

    private static final Random RANDOM = new Random();
    private static final List<Jump> JUMPS = new ArrayList<>();

    public static LivingEntity target;
    public static LivingEntity hovered;
    public static int targetTicks;
    public static int hitTicks;

    private static boolean wasOnGround = true;
    private static int age;

    private static final class Jump {
        final double x, y, z;
        int age;

        Jump(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public static void onHit(LivingEntity entity) {
        target = entity;
        targetTicks = 80;
        hitTicks = 8;
        ClientWorld world = MinecraftClient.getInstance().world;
        if (world == null || !Config.on(Module.HIT_PARTICLES)) return;
        for (int i = 0; i < Config.data.hitCount; i++) {
            dot(world, Config.color(RANDOM.nextFloat()), Config.data.particleSize,
                    entity.getX() + (RANDOM.nextDouble() - 0.5) * 1.2,
                    entity.getY() + RANDOM.nextDouble() * entity.getHeight(),
                    entity.getZ() + (RANDOM.nextDouble() - 0.5) * 1.2);
        }
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        ClientWorld world = client.world;
        if (player == null || world == null) {
            JUMPS.clear();
            target = null;
            hovered = null;
            return;
        }
        if (client.isPaused()) return;
        age++;
        if (hitTicks > 0) hitTicks--;
        if (targetTicks > 0) targetTicks--;
        if (target != null && (targetTicks == 0 || !target.isAlive())) target = null;

        boolean onGround = player.isOnGround();
        if (Config.on(Module.JUMP_CIRCLE) && wasOnGround && !onGround && player.getVelocity().y > 0) {
            JUMPS.add(new Jump(player.getX(), player.getY() + 0.05, player.getZ()));
        }
        wasOnGround = onGround;
        JUMPS.removeIf(j -> ++j.age > Config.data.jumpLength);
        for (Jump jump : JUMPS) jump(world, jump);

        boolean moving = player.getVelocity().horizontalLengthSquared() > 0.005;
        if (Config.on(Module.TRAIL) && moving && !client.options.getPerspective().isFirstPerson()) {
            dot(world, Config.color((age % 40) / 40f), Config.data.particleSize,
                    player.getX(), player.getY() + 0.2, player.getZ());
        }

        if (Config.on(Module.TARGET_RING) && target != null) {
            double radius = target.getWidth() * 0.9;
            double y = target.getY() + target.getHeight() * (0.5 + 0.5 * Math.sin(age * 0.2));
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16 + age * 0.1;
                dot(world, Config.color(i / 16f), 0.5f,
                        target.getX() + Math.cos(a) * radius, y, target.getZ() + Math.sin(a) * radius);
            }
        }

        hovered = findHovered(player, world);
        // На игроков аура не действует
        if (Config.on(Module.AURA) && hovered != null && !(hovered instanceof PlayerEntity)) aura(world, hovered);

        if (Config.on(Module.AMBIENT) && age % Math.max(1, Config.data.ambientRate) == 0) {
            world.addParticleClient(ParticleTypes.END_ROD,
                    player.getX() + (RANDOM.nextDouble() - 0.5) * 16,
                    player.getY() + RANDOM.nextDouble() * 6,
                    player.getZ() + (RANDOM.nextDouble() - 0.5) * 16,
                    0, 0.01, 0);
        }
    }

    /** Ближайшее видимое живое существо под прицелом. */
    private static LivingEntity findHovered(ClientPlayerEntity player, ClientWorld world) {
        Vec3d start = player.getCameraPosVec(1f);
        Vec3d end = start.add(player.getRotationVec(1f).multiply(Config.data.auraRange));
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity entity : world.getEntities()) {
            if (entity == player || !(entity instanceof LivingEntity living) || !living.isAlive() || living.isInvisible()) continue;
            Optional<Vec3d> hit = living.getBoundingBox().expand(0.1).raycast(start, end);
            if (hit.isEmpty()) continue;
            double distance = start.squaredDistanceTo(hit.get());
            if (distance < bestDistance && player.canSee(living)) {
                best = living;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static void aura(ClientWorld world, LivingEntity e) {
        Config c = Config.data;
        int n = c.auraPoints;
        double r = (e.getWidth() * 0.8 + 0.15) * c.auraRadius;
        double h = e.getHeight();
        double spin = age * 0.15 * c.auraSpeed;
        for (int i = 0; i < n; i++) {
            float t = i / (float) n;
            double a = Math.PI * 2 * t + spin;
            double radius = r;
            double y;
            switch (c.auraStyle) {
                case 1 -> { // спираль
                    a = Math.PI * 4 * t + spin;
                    y = h * t;
                }
                case 2 -> { // сфера
                    double v = 1 - 2 * (i + 0.5) / n;
                    a = i * 2.39996 + spin;
                    radius = Math.sqrt(1 - v * v) * Math.max(r, h * 0.6);
                    y = h / 2 + v * h * 0.6;
                }
                case 3 -> y = h + 0.25 + (i % 2) * 0.15; // корона
                case 4 -> { // вихрь
                    double v = (t + age * 0.02 * c.auraSpeed) % 1;
                    a = Math.PI * 6 * t + spin;
                    radius = r * (0.4 + v);
                    y = h * v;
                }
                default -> y = (i % 2 == 0) ? 0.1 : h * 0.6 + Math.sin(spin) * h * 0.3; // кольца
            }
            dot(world, c.auraPaint.at(t), c.auraSize,
                    e.getX() + Math.cos(a) * radius, e.getY() + y, e.getZ() + Math.sin(a) * radius);
        }
    }

    private static void jump(ClientWorld world, Jump j) {
        Config c = Config.data;
        double p = j.age / (double) c.jumpLength;
        double spread = (0.3 + p * 1.6) * c.jumpRadius;
        switch (c.jumpStyle) {
            case 1 -> { // двойная волна
                ring(world, j, spread, 0, 32);
                if (p > 0.3) ring(world, j, spread * 0.6, 0.05, 24);
            }
            case 2 -> { // спираль
                for (int k = 0; k < 3; k++) {
                    double a = Math.PI * 2 * k / 3 + p * Math.PI * 3;
                    point(world, j, a, 0.8 * c.jumpRadius, p * 1.6, k / 3f);
                }
            }
            case 3 -> { // всплеск
                for (int k = 0; k < 16; k++) {
                    point(world, j, Math.PI * 2 * k / 16, spread * 0.8, Math.sin(p * Math.PI) * 0.8, k / 16f);
                }
            }
            case 4 -> { // звезда
                for (int k = 0; k < 40; k++) {
                    double wave = 1 - Math.abs((k % 8) - 4) / 4.0;
                    point(world, j, Math.PI * 2 * k / 40 + p, spread * (0.5 + 0.7 * wave), 0, k / 40f);
                }
            }
            default -> ring(world, j, spread, 0, 32);
        }
    }

    private static void ring(ClientWorld world, Jump j, double radius, double height, int n) {
        for (int i = 0; i < n; i++) point(world, j, Math.PI * 2 * i / n, radius, height, i / (float) n);
    }

    private static void point(ClientWorld world, Jump j, double a, double radius, double height, float t) {
        dot(world, Config.data.jumpPaint.at(t), Config.data.jumpSize,
                j.x + Math.cos(a) * radius, j.y + height, j.z + Math.sin(a) * radius);
    }

    private static void dot(ClientWorld world, int rgb, float size, double x, double y, double z) {
        world.addParticleClient(new DustParticleEffect(rgb, size), x, y, z, 0, 0, 0);
    }
}
