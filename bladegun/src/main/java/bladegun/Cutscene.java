package bladegun;

import bladegun.net.CutscenePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Ultimate move cutscene (about 5.5 seconds). The player and enemies are frozen, a hidden camera
 * entity flies around the player (the client looks through it), then a barrage of slashes hits everything nearby.
 */
public class Cutscene {
    private static final List<Cutscene> ACTIVE = new ArrayList<>();
    private static final Set<UUID> CAM_IDS = new HashSet<>();
    private static final int LENGTH = 110;

    private final ServerPlayerEntity player;
    private final ServerWorld world;
    private final Vec3d center;
    private final double baseAngle;
    private final ArmorStandEntity cam;
    private final List<LivingEntity> victims = new ArrayList<>();
    private final List<MobEntity> frozen = new ArrayList<>();
    private final boolean wasInvulnerable;
    private int tick = 0;

    public static boolean isActive(PlayerEntity p) {
        for (Cutscene c : ACTIVE) if (c.player == p) return true;
        return false;
    }

    public static boolean owns(Entity e) { return CAM_IDS.contains(e.getUuid()); }

    public static void start(ServerPlayerEntity p, ServerWorld w) { ACTIVE.add(new Cutscene(p, w)); }

    public static void tickAll() { ACTIVE.removeIf(Cutscene::tick); }

    private Cutscene(ServerPlayerEntity p, ServerWorld w) {
        this.player = p;
        this.world = w;
        this.center = p.getPos();
        double yaw = Math.toRadians(p.getYaw());
        this.baseAngle = Math.atan2(Math.cos(yaw), -Math.sin(yaw));

        for (LivingEntity t : w.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(16.0),
                x -> x != p && x.isAlive() && !(x instanceof PlayerEntity)
                        && !(x instanceof PassiveEntity) && !(x instanceof ArmorStandEntity))) {
            victims.add(t);
            if (t instanceof MobEntity m) {
                m.setAiDisabled(true);
                frozen.add(m);
            }
            t.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, LENGTH + 10, 10));
        }

        cam = new ArmorStandEntity(w, center.x, center.y, center.z);
        cam.setInvisible(true);
        cam.setNoGravity(true);
        cam.setInvulnerable(true);
        cam.setSilent(true);
        cam.addCommandTag("bladegun_cam");
        CAM_IDS.add(cam.getUuid());
        w.spawnEntity(cam);

        wasInvulnerable = p.isInvulnerable();
        p.setInvulnerable(true);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, LENGTH + 10, 7));

        p.networkHandler.sendPacket(new TitleFadeS2CPacket(5, 45, 15));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal("\u00a7eULTIMATE \u2014 AMATERASU")));
        p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("\u00a7c\u00a7l\u5929\u7167\u30fb\u5343\u5203\u5d50")));
        ServerPlayNetworking.send(p, new CutscenePayload(cam.getId(), true));
        w.playSound(null, p.getBlockPos(), SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 2.0f, 1.0f);
    }

    /** @return true when the cutscene is over. */
    private boolean tick() {
        if (player.isRemoved() || !player.isAlive()) {
            finish();
            return true;
        }
        tick++;
        moveCamera();
        effects();
        if (tick >= LENGTH) {
            finish();
            return true;
        }
        return false;
    }

    private static double lerp(double a, double b, double q) { return a + (b - a) * q; }

    private void moveCamera() {
        double th, r, h, ty;
        if (tick <= 35) {                       // 1) sweeping orbit that closes in
            double q = tick / 35.0;
            th = baseAngle + q * 1.6; r = lerp(9, 4.5, q); h = lerp(2.5, 1.4, q); ty = 1.4;
        } else if (tick <= 70) {                // 2) low hero angle looking up
            double q = (tick - 35) / 35.0;
            th = baseAngle + 1.6 + q * 1.2; r = lerp(4, 5, q); h = 0.2; ty = 1.9;
        } else {                                // 3) pull back to a wide shot
            double q = (tick - 70) / 40.0;
            th = baseAngle + 2.8 + q * 0.8; r = lerp(5, 16, q); h = lerp(1.5, 9, q); ty = 1.0;
        }
        double cx = center.x + Math.cos(th) * r;
        double cz = center.z + Math.sin(th) * r;
        double cy = center.y + h;
        double dx = center.x - cx, dz = center.z - cz, dy = center.y + ty - cy;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        cam.refreshPositionAndAngles(cx, cy - 1.7, cz, yaw, pitch);
    }

    private void effects() {
        Vec3d c = center;
        if (tick <= 35) {                       // rising ring of light
            for (int k = 0; k < 4; k++) {
                double a = tick * 0.5 + k * Math.PI / 2;
                world.spawnParticles(ParticleTypes.END_ROD, c.x + Math.cos(a) * 1.3, c.y + tick * 0.06,
                        c.z + Math.sin(a) * 1.3, 1, 0, 0, 0, 0);
            }
        }
        if (tick == 35) {
            world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.PLAYERS, 2.0f, 0.8f);
            world.spawnParticles(ParticleTypes.FLAME, c.x, c.y + 1, c.z, 80, 0.4, 0.8, 0.4, 0.15);
        }
        if (tick > 35 && tick <= 70 && tick % 3 == 0) {   // expanding shockwave ring
            double rr = (tick - 35) * 0.35;
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI * 2 / 24;
                world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x + Math.cos(a) * rr, c.y + 0.1,
                        c.z + Math.sin(a) * rr, 1, 0, 0, 0, 0);
            }
        }
        if (tick == 70) {
            world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 3.0f, 1.0f);
        }
        DamageSource src = world.getDamageSources().playerAttack(player);
        if (tick >= 70 && tick < 100) {         // thousand-blade barrage
            for (LivingEntity v : victims) {
                if (!v.isAlive()) continue;
                for (int j = 0; j < 2; j++) {
                    world.spawnParticles(ParticleTypes.SWEEP_ATTACK, v.getX() + (world.random.nextDouble() - 0.5) * 3,
                            v.getY() + world.random.nextDouble() * 2, v.getZ() + (world.random.nextDouble() - 0.5) * 3,
                            1, 0, 0, 0, 0);
                }
                if (tick % 5 == 0) {
                    v.timeUntilRegen = 0;
                    v.damage(src, 12.0f);
                    world.playSound(null, v.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,
                            SoundCategory.PLAYERS, 1.0f, 0.6f + world.random.nextFloat() * 0.8f);
                }
            }
        }
        if (tick == 100) {                      // finale
            for (LivingEntity v : victims) {
                if (!v.isAlive()) continue;
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
                if (bolt != null) {
                    bolt.refreshPositionAfterTeleport(v.getPos());
                    bolt.setCosmetic(true);
                    world.spawnEntity(bolt);
                }
                v.timeUntilRegen = 0;
                v.damage(src, 40.0f);
                world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, v.getX(), v.getY() + 1, v.getZ(), 1, 0, 0, 0, 0);
            }
            world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 3.0f, 0.6f);
        }
    }

    private void finish() {
        for (MobEntity m : frozen) m.setAiDisabled(false);
        player.setInvulnerable(wasInvulnerable);
        player.removeStatusEffect(StatusEffects.SLOWNESS);
        try {
            ServerPlayNetworking.send(player, new CutscenePayload(-1, false));
        } catch (Exception ignored) {
        }
        CAM_IDS.remove(cam.getUuid());
        cam.discard();
    }
}
