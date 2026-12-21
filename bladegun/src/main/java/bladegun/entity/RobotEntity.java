package bladegun.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;

public class RobotEntity extends HostileEntity {
    public RobotEntity(EntityType<? extends RobotEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 10;
    }

    public static DefaultAttributeContainer.Builder createRobotAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.28)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
                .add(EntityAttributes.GENERIC_ARMOR, 8.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new SwimGoal(this));
        this.goalSelector.add(2, new LaserGoal(this));
        this.goalSelector.add(3, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        this.goalSelector.add(7, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        if (!getWorld().isClient) {
            dropStack(new ItemStack(Items.IRON_INGOT, 1 + this.random.nextInt(3)));
        }
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_IRON_GOLEM_DEATH; }

    /** Ranged laser: fires every ~2.5 seconds when the target is 5 to 18 blocks away. */
    static class LaserGoal extends Goal {
        private final RobotEntity robot;
        private int cooldown;

        LaserGoal(RobotEntity robot) {
            this.robot = robot;
            this.setControls(EnumSet.of(Control.LOOK));
        }

        @Override
        public boolean canStart() {
            var t = robot.getTarget();
            if (t == null || !t.isAlive()) return false;
            double d = robot.squaredDistanceTo(t);
            return d > 25 && d < 324 && robot.getVisibilityCache().canSee(t);
        }

        @Override public boolean shouldContinue() { return canStart(); }
        @Override public void start() { cooldown = 30; }

        @Override
        public void tick() {
            var t = robot.getTarget();
            if (t == null) return;
            robot.getLookControl().lookAt(t, 30f, 30f);
            if (--cooldown > 0) return;
            cooldown = 50;
            if (robot.getWorld() instanceof ServerWorld sw) {
                Vec3d from = robot.getEyePos();
                Vec3d to = t.getEyePos();
                Vec3d dir = to.subtract(from);
                double len = dir.length();
                dir = dir.normalize();
                for (double d = 0.5; d < len; d += 0.6) {
                    sw.spawnParticles(ParticleTypes.CRIT, from.x + dir.x * d, from.y + dir.y * d,
                            from.z + dir.z * d, 1, 0, 0, 0, 0);
                }
                t.damage(robot.getDamageSources().mobAttack(robot), 5.0f);
                sw.playSound(null, robot.getBlockPos(), SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST,
                        SoundCategory.HOSTILE, 1.0f, 1.6f);
                robot.swingHand(Hand.MAIN_HAND);
            }
        }
    }
}
