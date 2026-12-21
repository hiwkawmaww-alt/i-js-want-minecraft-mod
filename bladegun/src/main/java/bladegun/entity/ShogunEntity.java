package bladegun.entity;

import bladegun.ModEntities;
import bladegun.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;
import java.util.List;

/** Giant samurai boss: slow, heavy ground slam, calls robot reinforcements at half health. */
public class ShogunEntity extends HostileEntity {
    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.bladegun.shogun"), BossBar.Color.RED, BossBar.Style.NOTCHED_10);
    private boolean summoned = false;

    public ShogunEntity(EntityType<? extends ShogunEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 500;
        this.equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.KUSANAGI));
        this.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0f);
    }

    public static DefaultAttributeContainer.Builder createShogunAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 400.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.24)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 24.0)
                .add(EntityAttributes.GENERIC_ARMOR, 15.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new SwimGoal(this));
        this.goalSelector.add(2, new SlamGoal(this));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.6));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 12.0f));
        this.goalSelector.add(7, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        bossBar.setPercent(this.getHealth() / this.getMaxHealth());
        if (!summoned && this.getHealth() < this.getMaxHealth() / 2f) {
            summoned = true;
            EntityAttributeInstance speed = this.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(0.30);
            for (int i = 0; i < 3; i++) {
                RobotEntity r = ModEntities.ROBOT.create(getWorld());
                if (r != null) {
                    r.refreshPositionAndAngles(getX() + (i - 1) * 3, getY(), getZ() + 3, 0, 0);
                    getWorld().spawnEntity(r);
                }
            }
            getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_RAVAGER_ROAR,
                    SoundCategory.HOSTILE, 3.0f, 0.6f);
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.isIn(DamageTypeTags.IS_EXPLOSION)) amount *= 0.25f;
        return super.damage(source, amount);
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        if (!getWorld().isClient) {
            dropStack(new ItemStack(ModItems.KUSANAGI));
            dropStack(new ItemStack(ModItems.PLASMA_REPEATER));
            dropStack(new ItemStack(ModItems.PLANET_BREAKER));
        }
    }

    @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.addPlayer(player); }
    @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.removePlayer(player); }
    @Override public boolean canImmediatelyDespawn(double distanceSquared) { return false; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_RAVAGER_DEATH; }

    /** Walk up, wind up for 1.75s (dodge window), then smash everything within 6 blocks. */
    static class SlamGoal extends Goal {
        private final ShogunEntity boss;
        private int windup = -1;
        private int cooldown = 0;
        private int waveCd = 60;

        SlamGoal(ShogunEntity boss) {
            this.boss = boss;
            this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity t = boss.getTarget();
            return t != null && t.isAlive();
        }

        @Override public boolean shouldContinue() { return canStart(); }

        @Override
        public void tick() {
            LivingEntity t = boss.getTarget();
            if (t == null) return;
            boss.getLookControl().lookAt(t, 30f, 30f);
            double d = boss.squaredDistanceTo(t);

            if (windup < 0) {
                if (cooldown > 0) cooldown--;
                if (waveCd > 0) waveCd--;
                if (d > 64 && d < 400 && waveCd <= 0 && boss.getVisibilityCache().canSee(t)) {
                    wave(t);
                    waveCd = 100;
                }
                if (d > 16) boss.getNavigation().startMovingTo(t, 1.0);
                else boss.getNavigation().stop();
                if (d <= 25 && cooldown <= 0) {
                    windup = 35;
                    boss.getWorld().playSound(null, boss.getBlockPos(), SoundEvents.ENTITY_RAVAGER_ROAR,
                            SoundCategory.HOSTILE, 2.0f, 0.8f);
                }
            } else {
                boss.getNavigation().stop();
                if (windup > 0) {
                    windup--;
                    if (windup % 5 == 0 && boss.getWorld() instanceof ServerWorld sw) {
                        sw.spawnParticles(ParticleTypes.ANGRY_VILLAGER, boss.getX(), boss.getY() + 5.5,
                                boss.getZ(), 4, 0.6, 0.3, 0.6, 0);
                    }
                } else {
                    slam();
                    windup = -1;
                    cooldown = 70;
                }
            }
        }

        /** Ranged horizontal sword wave: 22 blocks long, hits everyone in the line. */
        private void wave(LivingEntity t) {
            boss.swingHand(Hand.MAIN_HAND);
            if (!(boss.getWorld() instanceof ServerWorld sw)) return;
            Vec3d from = boss.getPos().add(0, 2.0, 0);
            Vec3d dir = new Vec3d(t.getX() - boss.getX(), 0, t.getZ() - boss.getZ()).normalize();
            Box line = new Box(from, from.add(dir.multiply(22))).expand(1.8, 2.0, 1.8);
            for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, line,
                    x -> x != boss && !(x instanceof ShogunEntity) && !(x instanceof RobotEntity) && x.isAlive())) {
                e.damage(boss.getDamageSources().mobAttack(boss), 16.0f);
                e.takeKnockback(1.0, -dir.x, -dir.z);
            }
            for (double i = 1.5; i < 22; i += 1.5) {
                sw.spawnParticles(ParticleTypes.SWEEP_ATTACK, from.x + dir.x * i, boss.getY() + 1.0,
                        from.z + dir.z * i, 1, 0, 0, 0, 0);
            }
            sw.playSound(null, boss.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,
                    SoundCategory.HOSTILE, 2.0f, 0.5f);
        }

        private void slam() {
            boss.swingHand(Hand.MAIN_HAND);
            if (!(boss.getWorld() instanceof ServerWorld sw)) return;
            List<LivingEntity> hit = sw.getEntitiesByClass(LivingEntity.class,
                    boss.getBoundingBox().expand(6.0, 2.0, 6.0),
                    e -> e != boss && !(e instanceof ShogunEntity) && !(e instanceof RobotEntity) && e.isAlive());
            for (LivingEntity e : hit) {
                e.damage(boss.getDamageSources().mobAttack(boss), 26.0f);
                e.takeKnockback(1.6, boss.getX() - e.getX(), boss.getZ() - e.getZ());
            }
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6;
                sw.spawnParticles(ParticleTypes.EXPLOSION, boss.getX() + Math.cos(a) * 4, boss.getY() + 0.2,
                        boss.getZ() + Math.sin(a) * 4, 1, 0, 0, 0, 0);
            }
            sw.playSound(null, boss.getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(),
                    SoundCategory.HOSTILE, 2.0f, 0.7f);
        }
    }
}
