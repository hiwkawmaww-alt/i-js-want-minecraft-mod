package bladegun.item;

import bladegun.Cutscene;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Kusanagi: ONE sword, three stances (the blade changes colour), a combo system,
 * a spirit gauge and a cutscene ultimate.
 *
 *  Right-click            : skill of the current stance
 *  Shift + right-click    : switch stance  (WIND -> BLOOD -> THUNDER)
 *  Shift + right-click while looking DOWN with a full gauge : ULTIMATE (cutscene)
 *  5 hits within 2s       : lightning finisher
 */
public class KusanagiItem extends SwordItem {
    private static final String[] STANCE_NAMES = {"\u00a7bWIND \u98a8", "\u00a74BLOOD \u8840", "\u00a7eTHUNDER \u96f7"};

    private static final class State {
        int gauge, combo;
        long lastHit;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State state(PlayerEntity p) {
        return STATES.computeIfAbsent(p.getUuid(), k -> new State());
    }

    public KusanagiItem(LegendaryMaterial material, int baseDamage, float speed, Settings settings) {
        super(material, settings.attributeModifiers(SwordItem.createAttributeModifiers(material, baseDamage, speed)));
    }

    // ---------------------------------------------------------------- stance (stored on the item)
    private static int stance(ItemStack stack) {
        CustomModelDataComponent c = stack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
        return c == null ? 0 : Math.floorMod(c.value(), 3);
    }

    private static void setStance(ItemStack stack, int v) {
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(v));
    }

    // ---------------------------------------------------------------- HUD / gauge
    private static void hud(PlayerEntity p, ItemStack stack, String extra) {
        State s = state(p);
        int filled = s.gauge / 10;
        String bar = "\u25ae".repeat(filled) + "\u25af".repeat(10 - filled);
        String line = STANCE_NAMES[stance(stack)] + " \u00a77| \u00a76" + bar + " \u00a77" + extra;
        if (s.gauge >= 100) line += " \u00a7c\u00a7lULTIMATE READY (Shift+Click looking down)";
        p.sendMessage(Text.literal(line), true);
    }

    private static void gain(PlayerEntity p, int amount) {
        State s = state(p);
        s.gauge = Math.min(100, s.gauge + amount);
    }

    // ---------------------------------------------------------------- combat / passives
    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        int st = stance(stack);
        if (attacker instanceof PlayerEntity p && !p.getWorld().isClient) combo(p, stack, target);

        switch (st) {
            case 0 -> attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 1));
            case 1 -> {
                attacker.heal(3.0f);
                if (!target.isAlive()) {
                    attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 200, 1));
                }
            }
            default -> {
                if (attacker.getWorld() instanceof ServerWorld sw) {
                    List<LivingEntity> near = sw.getEntitiesByClass(LivingEntity.class, target.getBoundingBox().expand(5.0),
                            e -> e != target && e != attacker && e.isAlive());
                    int n = 0;
                    for (LivingEntity e : near) {
                        if (n++ >= 2) break;
                        e.damage(sw.getDamageSources().mobAttack(attacker), 6.0f);
                        arc(sw, target.getPos().add(0, 1, 0), e.getPos().add(0, 1, 0));
                    }
                }
            }
        }
        return super.postHit(stack, target, attacker);
    }

    private void combo(PlayerEntity p, ItemStack stack, LivingEntity target) {
        State s = state(p);
        long now = p.getWorld().getTime();
        if (now - s.lastHit > 40) s.combo = 0;
        s.combo++;
        s.lastHit = now;
        gain(p, 8);

        if (s.combo % 5 == 0 && p.getWorld() instanceof ServerWorld sw) {
            gain(p, 20);
            target.timeUntilRegen = 0;
            target.damage(sw.getDamageSources().playerAttack(p), 10.0f);
            LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw);
            if (bolt != null) {
                bolt.refreshPositionAfterTeleport(target.getPos());
                bolt.setCosmetic(true);
                sw.spawnEntity(bolt);
            }
            sw.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1, target.getZ(), 30, 0.5, 0.5, 0.5, 0.4);
            hud(p, stack, "\u00a7c\u00a7lFINISHER!");
        } else {
            hud(p, stack, "\u00a76COMBO x" + s.combo);
        }
    }

    // ---------------------------------------------------------------- active skills
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (world.isClient || !(player instanceof ServerPlayerEntity sp)) {
            return TypedActionResult.success(stack, world.isClient);
        }
        if (Cutscene.isActive(sp)) return TypedActionResult.fail(stack);

        ServerWorld sw = (ServerWorld) world;
        State s = state(sp);

        if (sp.isSneaking()) {
            if (s.gauge >= 100 && sp.getPitch() > 60.0f) {
                s.gauge = 0;
                sp.getItemCooldownManager().set(this, 40);
                Cutscene.start(sp, sw);
            } else {
                int next = (stance(stack) + 1) % 3;
                setStance(stack, next);
                sw.playSound(null, sp.getBlockPos(), SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE.value(), SoundCategory.PLAYERS, 1.0f, 1.2f);
                hud(sp, stack, "\u00a77stance changed");
            }
            return TypedActionResult.success(stack, false);
        }

        switch (stance(stack)) {
            case 0 -> { dash(sw, sp); sp.getItemCooldownManager().set(this, 50); }
            case 1 -> { wave(sw, sp, 20f, true); sp.getItemCooldownManager().set(this, 45); }
            default -> { strike(sw, sp); sp.getItemCooldownManager().set(this, 80); }
        }
        gain(sp, 5);
        hud(sp, stack, "");
        stack.damage(2, sp, net.minecraft.entity.EquipmentSlot.MAINHAND);
        return TypedActionResult.success(stack, false);
    }

    private void wave(ServerWorld sw, PlayerEntity p, float dmg, boolean heal) {
        Vec3d look = p.getRotationVec(1.0f);
        Box box = p.getBoundingBox().stretch(look.multiply(10)).expand(2.0);
        int n = 0;
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, box, t -> t != p && t.isAlive())) {
            e.damage(sw.getDamageSources().playerAttack(p), dmg);
            e.takeKnockback(1.2, -look.x, -look.z);
            if (heal && n++ < 3) p.heal(4.0f);
        }
        for (int i = 1; i <= 10; i++) {
            sw.spawnParticles(heal ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.SWEEP_ATTACK,
                    p.getX() + look.x * i, p.getEyeY() - 0.4 + look.y * i, p.getZ() + look.z * i, 3, 0.2, 0.2, 0.2, 0.02);
            sw.spawnParticles(ParticleTypes.SWEEP_ATTACK,
                    p.getX() + look.x * i, p.getEyeY() - 0.4 + look.y * i, p.getZ() + look.z * i, 1, 0, 0, 0, 0);
        }
        sw.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.2f, 0.7f);
    }

    private void dash(ServerWorld sw, PlayerEntity p) {
        Vec3d look = p.getRotationVec(1.0f);
        Vec3d dir = new Vec3d(look.x, 0, look.z).normalize();
        Box box = p.getBoundingBox().stretch(dir.multiply(7)).expand(1.5);
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, box, t -> t != p && t.isAlive())) {
            e.damage(sw.getDamageSources().playerAttack(p), 12.0f);
            e.takeKnockback(0.8, -dir.x, -dir.z);
        }
        p.setVelocity(dir.x * 2.4, 0.15, dir.z * 2.4);
        p.velocityModified = true;
        p.fallDistance = 0;
        for (int i = 0; i < 8; i++) {
            sw.spawnParticles(ParticleTypes.CLOUD, p.getX() + dir.x * i, p.getY() + 0.5, p.getZ() + dir.z * i,
                    2, 0.2, 0.2, 0.2, 0.02);
        }
        sw.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.5f, 1.4f);
    }

    private void strike(ServerWorld sw, PlayerEntity p) {
        Vec3d start = p.getEyePos();
        Vec3d end = start.add(p.getRotationVec(1.0f).multiply(40));
        BlockHitResult hit = sw.raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, p));
        Vec3d pt = hit.getPos();
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(pt);
            bolt.setCosmetic(true);
            sw.spawnEntity(bolt);
        }
        Box area = new Box(pt, pt).expand(4.0);
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, area, t -> t != p && t.isAlive())) {
            e.damage(sw.getDamageSources().playerAttack(p), 18.0f);
            e.takeKnockback(1.0, pt.x - e.getX(), pt.z - e.getZ());
        }
        sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y + 0.5, pt.z, 50, 1.5, 0.5, 1.5, 0.3);
    }

    private static void arc(ServerWorld sw, Vec3d a, Vec3d b) {
        Vec3d d = b.subtract(a);
        double len = d.length();
        d = d.normalize();
        for (double t = 0; t < len; t += 0.4) {
            sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, a.x + d.x * t, a.y + d.y * t, a.z + d.z * t, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    // ---------------------------------------------------------------- aura + tooltip
    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, world, entity, slot, selected);
        if (world.isClient && selected && world.random.nextInt(3) == 0) {
            ParticleEffect fx = switch (stance(stack)) {
                case 0 -> ParticleTypes.SOUL_FIRE_FLAME;
                case 1 -> ParticleTypes.CRIMSON_SPORE;
                default -> ParticleTypes.ELECTRIC_SPARK;
            };
            world.addParticle(fx, entity.getX() + (world.random.nextDouble() - 0.5),
                    entity.getY() + 0.5 + world.random.nextDouble() * 1.2,
                    entity.getZ() + (world.random.nextDouble() - 0.5), 0, 0.02, 0);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.literal("\u00a77\u0e04\u0e25\u0e34\u0e01\u0e02\u0e27\u0e32 = \u0e2a\u0e01\u0e34\u0e25\u0e02\u0e2d\u0e07\u0e17\u0e48\u0e32\u0e1b\u0e31\u0e08\u0e08\u0e38\u0e1a\u0e31\u0e19"));
        tooltip.add(Text.literal("\u00a77Shift + \u0e04\u0e25\u0e34\u0e01\u0e02\u0e27\u0e32 = \u0e40\u0e1b\u0e25\u0e35\u0e48\u0e22\u0e19\u0e17\u0e48\u0e32 (\u0e25\u0e21 / \u0e40\u0e25\u0e37\u0e2d\u0e14 / \u0e2a\u0e32\u0e22\u0e1f\u0e49\u0e32)"));
        tooltip.add(Text.literal("\u00a76\u0e2b\u0e25\u0e2d\u0e14\u0e08\u0e34\u0e15\u0e40\u0e15\u0e47\u0e21 + Shift + \u0e04\u0e25\u0e34\u0e01\u0e02\u0e27\u0e32 + \u0e01\u0e49\u0e21\u0e21\u0e2d\u0e07\u0e25\u0e07\u0e1e\u0e37\u0e49\u0e19 = \u0e2d\u0e31\u0e25\u0e15\u0e34\u0e40\u0e21\u0e17"));
    }
}
