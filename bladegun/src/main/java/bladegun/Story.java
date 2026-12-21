package bladegun;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/**
 * Hinomori Village story. Progress is stored as player command tags (they persist in the save):
 * bg_q1 (quest taken), bg_k1..bg_k5 (robot kills), bg_altar (seal unlocked), bg_sword (sword claimed),
 * bg_bell (bell given), bg_boss (Shogun defeated).
 */
public final class Story {
    private static final String[] KILL_TAGS = {"bg_k1", "bg_k2", "bg_k3", "bg_k4", "bg_k5"};
    private static final String ELDER = "\u0e1c\u0e39\u0e49\u0e40\u0e12\u0e48\u0e32\u0e17\u0e32\u0e40\u0e01\u0e30\u0e14\u0e30";
    private static final String SMITH = "\u0e0a\u0e48\u0e32\u0e07\u0e40\u0e01\u0e19\u0e42\u0e0b";

    private Story() {}

    private static boolean has(PlayerEntity p, String t) { return p.getCommandTags().contains(t); }

    private static int kills(PlayerEntity p) {
        int n = 0;
        for (String k : KILL_TAGS) if (has(p, k)) n++;
        return n;
    }

    private static void say(ServerPlayerEntity p, String who, String msg) {
        p.sendMessage(Text.literal("\u00a7e[" + who + "] \u00a7f" + msg), false);
    }

    private static void ding(ServerPlayerEntity p) {
        p.getWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);
    }

    // ------------------------------------------------------------ Elder
    public static void talkElder(ServerPlayerEntity p) {
        if (!has(p, "bg_q1")) {
            say(p, ELDER, "\u0e22\u0e34\u0e19\u0e14\u0e35\u0e15\u0e49\u0e2d\u0e19\u0e23\u0e31\u0e1a\u0e2a\u0e39\u0e48\u0e2b\u0e21\u0e39\u0e48\u0e1a\u0e49\u0e32\u0e19\u0e2e\u0e34\u0e42\u0e19\u0e42\u0e21\u0e23\u0e34 \u0e19\u0e31\u0e01\u0e40\u0e14\u0e34\u0e19\u0e17\u0e32\u0e07");
            say(p, ELDER, "\u0e28\u0e32\u0e25\u0e40\u0e08\u0e49\u0e32\u0e02\u0e2d\u0e07\u0e40\u0e23\u0e32\u0e40\u0e04\u0e22\u0e1c\u0e19\u0e36\u0e01\u0e14\u0e32\u0e1a\u0e43\u0e19\u0e15\u0e33\u0e19\u0e32\u0e19 '\u0e04\u0e38\u0e0b\u0e32\u0e19\u0e32\u0e04\u0e34' \u0e44\u0e27\u0e49 \u0e08\u0e19\u0e42\u0e0a\u0e01\u0e38\u0e19\u0e22\u0e31\u0e01\u0e29\u0e4c\u0e15\u0e37\u0e48\u0e19\u0e08\u0e32\u0e01\u0e1b\u0e49\u0e2d\u0e21\u0e40\u0e07\u0e32");
            say(p, ELDER, "\u0e21\u0e31\u0e19\u0e2a\u0e48\u0e07 '\u0e42\u0e2d\u0e19\u0e34\u0e40\u0e2b\u0e25\u0e47\u0e01' \u0e2d\u0e2d\u0e01\u0e21\u0e32\u0e40\u0e01\u0e47\u0e1a\u0e40\u0e01\u0e35\u0e48\u0e22\u0e27\u0e1a\u0e49\u0e32\u0e19\u0e40\u0e23\u0e32 \u0e1c\u0e19\u0e36\u0e01\u0e43\u0e01\u0e25\u0e49\u0e41\u0e15\u0e01\u0e41\u0e25\u0e49\u0e27");
            say(p, ELDER, "\u0e14\u0e32\u0e1a\u0e40\u0e25\u0e37\u0e2d\u0e01\u0e40\u0e08\u0e49\u0e32\u0e02\u0e2d\u0e07\u0e40\u0e2d\u0e07 \u0e1e\u0e34\u0e2a\u0e39\u0e08\u0e19\u0e4c\u0e43\u0e08\u0e17\u0e48\u0e32\u0e19\u0e40\u0e2a\u0e35\u0e22\u0e01\u0e48\u0e2d\u0e19 \u2014 \u0e42\u0e04\u0e48\u0e19\u0e42\u0e2d\u0e19\u0e34\u0e40\u0e2b\u0e25\u0e47\u0e01\u0e43\u0e2b\u0e49\u0e44\u0e14\u0e49 5 \u0e15\u0e31\u0e27 (\u0e2b\u0e38\u0e48\u0e19\u0e22\u0e19\u0e15\u0e4c\u0e40\u0e2b\u0e25\u0e47\u0e01\u0e43\u0e19\u0e1b\u0e48\u0e32) \u0e41\u0e25\u0e49\u0e27\u0e01\u0e25\u0e31\u0e1a\u0e21\u0e32\u0e2b\u0e32\u0e02\u0e49\u0e32");
            p.addCommandTag("bg_q1");
            p.sendMessage(Text.literal("\u00a76\u0e20\u0e32\u0e23\u0e01\u0e34\u0e08: \u0e42\u0e04\u0e48\u0e19\u0e42\u0e2d\u0e19\u0e34\u0e40\u0e2b\u0e25\u0e47\u0e01 0/5"), true);
            ding(p);
        } else if (!has(p, "bg_altar")) {
            int k = kills(p);
            if (k < 5) {
                say(p, ELDER, "\u0e22\u0e31\u0e07\u0e40\u0e2b\u0e25\u0e37\u0e2d\u0e42\u0e2d\u0e19\u0e34\u0e40\u0e2b\u0e25\u0e47\u0e01\u0e2d\u0e35\u0e01 " + (5 - k) + " \u0e15\u0e31\u0e27 \u0e21\u0e31\u0e19\u0e40\u0e14\u0e34\u0e19\u0e2d\u0e22\u0e39\u0e48\u0e43\u0e19\u0e1b\u0e48\u0e32 \u0e23\u0e30\u0e27\u0e31\u0e07\u0e41\u0e2a\u0e07\u0e40\u0e25\u0e40\u0e0b\u0e2d\u0e23\u0e4c\u0e02\u0e2d\u0e07\u0e21\u0e31\u0e19");
            } else {
                say(p, ELDER, "\u0e17\u0e48\u0e32\u0e19\u0e1e\u0e34\u0e2a\u0e39\u0e08\u0e19\u0e4c\u0e43\u0e08\u0e41\u0e25\u0e49\u0e27! \u0e1c\u0e19\u0e36\u0e01\u0e08\u0e30\u0e15\u0e2d\u0e1a\u0e23\u0e31\u0e1a\u0e17\u0e48\u0e32\u0e19");
                say(p, ELDER, "\u0e44\u0e1b\u0e17\u0e35\u0e48\u0e41\u0e17\u0e48\u0e19\u0e1a\u0e39\u0e0a\u0e32\u0e43\u0e19\u0e28\u0e32\u0e25\u0e40\u0e08\u0e49\u0e32 (\u0e17\u0e32\u0e07\u0e40\u0e2b\u0e19\u0e37\u0e2d\u0e2a\u0e38\u0e14\u0e02\u0e2d\u0e07\u0e2b\u0e21\u0e39\u0e48\u0e1a\u0e49\u0e32\u0e19) \u0e41\u0e25\u0e49\u0e27\u0e41\u0e15\u0e30\u0e21\u0e31\u0e19");
                p.getInventory().offerOrDrop(new ItemStack(Items.GOLDEN_APPLE, 2));
                p.addCommandTag("bg_altar");
                p.sendMessage(Text.literal("\u00a76\u0e20\u0e32\u0e23\u0e01\u0e34\u0e08\u0e43\u0e2b\u0e21\u0e48: \u0e41\u0e15\u0e30\u0e41\u0e17\u0e48\u0e19\u0e1a\u0e39\u0e0a\u0e32\u0e43\u0e19\u0e28\u0e32\u0e25\u0e40\u0e08\u0e49\u0e32"), true);
                ding(p);
            }
        } else if (!has(p, "bg_sword")) {
            say(p, ELDER, "\u0e41\u0e17\u0e48\u0e19\u0e1a\u0e39\u0e0a\u0e32\u0e2d\u0e22\u0e39\u0e48\u0e43\u0e19\u0e28\u0e32\u0e25\u0e40\u0e08\u0e49\u0e32\u0e2b\u0e25\u0e31\u0e07\u0e43\u0e2b\u0e0d\u0e48\u0e17\u0e32\u0e07\u0e40\u0e2b\u0e19\u0e37\u0e2d \u0e40\u0e14\u0e34\u0e19\u0e1c\u0e48\u0e32\u0e19\u0e1b\u0e23\u0e30\u0e15\u0e39\u0e42\u0e17\u0e23\u0e34\u0e2d\u0e34\u0e2a\u0e35\u0e41\u0e14\u0e07\u0e44\u0e1b\u0e15\u0e32\u0e21\u0e17\u0e32\u0e07\u0e40\u0e14\u0e34\u0e19");
        } else if (!has(p, "bg_bell")) {
            say(p, ELDER, "\u0e14\u0e32\u0e1a\u0e15\u0e37\u0e48\u0e19\u0e41\u0e25\u0e49\u0e27 \u0e40\u0e2b\u0e47\u0e19\u0e41\u0e2a\u0e07\u0e43\u0e1a\u0e14\u0e32\u0e1a\u0e2b\u0e23\u0e37\u0e2d\u0e44\u0e21\u0e48 \u0e21\u0e31\u0e19\u0e21\u0e35\u0e2a\u0e32\u0e21\u0e17\u0e48\u0e32: \u0e25\u0e21 \u0e40\u0e25\u0e37\u0e2d\u0e14 \u0e2a\u0e32\u0e22\u0e1f\u0e49\u0e32 (Shift + \u0e04\u0e25\u0e34\u0e01\u0e02\u0e27\u0e32\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e40\u0e1b\u0e25\u0e35\u0e48\u0e22\u0e19)");
            say(p, ELDER, "\u0e40\u0e21\u0e37\u0e48\u0e2d\u0e2b\u0e25\u0e2d\u0e14\u0e08\u0e34\u0e15\u0e40\u0e15\u0e47\u0e21 \u0e01\u0e49\u0e21\u0e21\u0e2d\u0e07\u0e1e\u0e37\u0e49\u0e19 \u0e41\u0e25\u0e49\u0e27 Shift + \u0e04\u0e25\u0e34\u0e01\u0e02\u0e27\u0e32 \u0e19\u0e31\u0e48\u0e19\u0e41\u0e2b\u0e25\u0e30\u0e2d\u0e31\u0e25\u0e15\u0e34\u0e40\u0e21\u0e17\u0e02\u0e2d\u0e07\u0e04\u0e38\u0e0b\u0e32\u0e19\u0e32\u0e04\u0e34");
            say(p, ELDER, "\u0e19\u0e35\u0e48\u0e04\u0e37\u0e2d\u0e23\u0e30\u0e06\u0e31\u0e07\u0e28\u0e36\u0e01 \u0e15\u0e35\u0e21\u0e31\u0e19\u0e40\u0e21\u0e37\u0e48\u0e2d\u0e1e\u0e23\u0e49\u0e2d\u0e21 \u0e42\u0e0a\u0e01\u0e38\u0e19\u0e22\u0e31\u0e01\u0e29\u0e4c\u0e08\u0e30\u0e15\u0e37\u0e48\u0e19\u0e41\u0e25\u0e30\u0e21\u0e32\u0e2b\u0e32\u0e17\u0e48\u0e32\u0e19 \u0e1a\u0e49\u0e32\u0e19\u0e02\u0e2d\u0e07\u0e40\u0e23\u0e32\u0e1d\u0e32\u0e01\u0e17\u0e48\u0e32\u0e19\u0e14\u0e49\u0e27\u0e22");
            p.getInventory().offerOrDrop(new ItemStack(ModItems.WAR_BELL));
            p.addCommandTag("bg_bell");
            ding(p);
        } else if (!has(p, "bg_boss")) {
            say(p, ELDER, "\u0e44\u0e21\u0e48\u0e15\u0e49\u0e2d\u0e07\u0e23\u0e35\u0e1a\u0e23\u0e49\u0e2d\u0e19 \u0e40\u0e15\u0e23\u0e35\u0e22\u0e21\u0e2d\u0e32\u0e27\u0e38\u0e18 \u0e2d\u0e32\u0e2b\u0e32\u0e23 \u0e41\u0e25\u0e30\u0e2a\u0e19\u0e32\u0e21\u0e23\u0e1a\u0e43\u0e2b\u0e49\u0e1e\u0e23\u0e49\u0e2d\u0e21 \u0e41\u0e25\u0e49\u0e27\u0e04\u0e48\u0e2d\u0e22\u0e15\u0e35\u0e23\u0e30\u0e06\u0e31\u0e07\u0e28\u0e36\u0e01 \u0e40\u0e17\u0e1e\u0e04\u0e38\u0e49\u0e21\u0e04\u0e23\u0e2d\u0e07\u0e17\u0e48\u0e32\u0e19");
        } else {
            say(p, ELDER, "\u0e17\u0e48\u0e32\u0e19\u0e04\u0e37\u0e2d\u0e27\u0e35\u0e23\u0e1a\u0e38\u0e23\u0e38\u0e29\u0e41\u0e2b\u0e48\u0e07\u0e2e\u0e34\u0e42\u0e19\u0e42\u0e21\u0e23\u0e34 \u0e2b\u0e21\u0e39\u0e48\u0e1a\u0e49\u0e32\u0e19\u0e19\u0e35\u0e49\u0e08\u0e30\u0e08\u0e14\u0e08\u0e33\u0e0a\u0e37\u0e48\u0e2d\u0e17\u0e48\u0e32\u0e19\u0e44\u0e27\u0e49\u0e15\u0e25\u0e2d\u0e14\u0e44\u0e1b");
        }
    }

    // ------------------------------------------------------------ Smith
    public static void talkSmith(ServerPlayerEntity p) {
        say(p, SMITH, "\u0e04\u0e38\u0e0b\u0e32\u0e19\u0e32\u0e04\u0e34\u0e40\u0e1b\u0e25\u0e35\u0e48\u0e22\u0e19\u0e17\u0e48\u0e32\u0e44\u0e14\u0e49: \u0e25\u0e21 (\u0e1f\u0e49\u0e32) \u0e1e\u0e38\u0e48\u0e07\u0e1f\u0e31\u0e19 / \u0e40\u0e25\u0e37\u0e2d\u0e14 (\u0e41\u0e14\u0e07) \u0e04\u0e25\u0e37\u0e48\u0e19\u0e14\u0e32\u0e1a\u0e14\u0e39\u0e14\u0e40\u0e25\u0e37\u0e2d\u0e14 / \u0e2a\u0e32\u0e22\u0e1f\u0e49\u0e32 (\u0e40\u0e2b\u0e25\u0e37\u0e2d\u0e07) \u0e40\u0e23\u0e35\u0e22\u0e01\u0e1f\u0e49\u0e32\u0e1c\u0e48\u0e32");
        say(p, SMITH, "\u0e15\u0e35\u0e15\u0e48\u0e2d\u0e40\u0e19\u0e37\u0e48\u0e2d\u0e07\u0e04\u0e23\u0e1a 5 \u0e04\u0e23\u0e31\u0e49\u0e07\u0e43\u0e19 2 \u0e27\u0e34\u0e19\u0e32\u0e17\u0e35 \u0e44\u0e14\u0e49\u0e17\u0e48\u0e32\u0e1b\u0e34\u0e14\u0e08\u0e1a\u0e1f\u0e49\u0e32\u0e1c\u0e48\u0e32 \u0e41\u0e25\u0e30\u0e2d\u0e22\u0e48\u0e32\u0e25\u0e37\u0e21\u0e1b\u0e37\u0e19\u0e1e\u0e25\u0e32\u0e2a\u0e21\u0e32\u0e44\u0e27\u0e49\u0e1b\u0e31\u0e14\u0e2a\u0e1a\u0e32\u0e22\u0e45 \u0e2a\u0e48\u0e07\u0e23\u0e30\u0e22\u0e30\u0e44\u0e01\u0e25\u0e41\u0e04\u0e48\u0e17\u0e30\u0e25\u0e38\u0e41\u0e1e\u0e25\u0e19\u0e19\u0e31\u0e01\u0e40\u0e25\u0e22");
    }

    // ------------------------------------------------------------ altar
    public static void touchAltar(ServerPlayerEntity p, ServerWorld w, BlockPos pos) {
        if (!has(p, "bg_altar")) {
            p.sendMessage(Text.literal("\u00a77\u0e1c\u0e19\u0e36\u0e01\u0e44\u0e21\u0e48\u0e15\u0e2d\u0e1a\u0e2a\u0e19\u0e2d\u0e07... \u0e25\u0e2d\u0e07\u0e04\u0e38\u0e22\u0e01\u0e31\u0e1a\u0e1c\u0e39\u0e49\u0e40\u0e12\u0e48\u0e32\u0e43\u0e19\u0e2b\u0e21\u0e39\u0e48\u0e1a\u0e49\u0e32\u0e19\u0e01\u0e48\u0e2d\u0e19"), true);
            w.playSound(null, pos, SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.BLOCKS, 1.0f, 1.0f);
            return;
        }
        for (int i = 0; i < p.getInventory().size(); i++) {
            if (p.getInventory().getStack(i).isOf(ModItems.KUSANAGI)) {
                p.sendMessage(Text.literal("\u00a77\u0e17\u0e48\u0e32\u0e19\u0e16\u0e37\u0e2d\u0e04\u0e38\u0e0b\u0e32\u0e19\u0e32\u0e04\u0e34\u0e2d\u0e22\u0e39\u0e48\u0e41\u0e25\u0e49\u0e27"), true);
                return;
            }
        }
        p.getInventory().offerOrDrop(new ItemStack(ModItems.KUSANAGI));
        boolean first = !has(p, "bg_sword");
        p.addCommandTag("bg_sword");

        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            bolt.setCosmetic(true);
            w.spawnEntity(bolt);
        }
        w.playSound(null, pos, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 2.0f, 1.2f);
        if (first) {
            p.networkHandler.sendPacket(new TitleFadeS2CPacket(5, 50, 15));
            p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal("\u00a7e\u0e04\u0e38\u0e0b\u0e32\u0e19\u0e32\u0e04\u0e34\u0e15\u0e37\u0e48\u0e19\u0e41\u0e25\u0e49\u0e27")));
            p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("\u00a7b\u00a7l\u5c01\u5370\u89e3\u9664")));
            p.sendMessage(Text.literal("\u00a76\u0e01\u0e25\u0e31\u0e1a\u0e44\u0e1b\u0e04\u0e38\u0e22\u0e01\u0e31\u0e1a\u0e1c\u0e39\u0e49\u0e40\u0e12\u0e48\u0e32\u0e2d\u0e35\u0e01\u0e04\u0e23\u0e31\u0e49\u0e07"), false);
        }
    }

    // ------------------------------------------------------------ kills
    public static void onRobotKill(ServerPlayerEntity p) {
        if (!has(p, "bg_q1") || has(p, "bg_altar")) return;
        int k = kills(p);
        if (k >= 5) return;
        p.addCommandTag(KILL_TAGS[k]);
        k++;
        p.sendMessage(Text.literal("\u00a76\u0e42\u0e2d\u0e19\u0e34\u0e40\u0e2b\u0e25\u0e47\u0e01 " + k + "/5"), true);
        if (k == 5) {
            p.sendMessage(Text.literal("\u00a7a\u0e04\u0e23\u0e1a\u0e41\u0e25\u0e49\u0e27! \u0e01\u0e25\u0e31\u0e1a\u0e44\u0e1b\u0e2b\u0e32\u0e1c\u0e39\u0e49\u0e40\u0e12\u0e48\u0e32\u0e17\u0e32\u0e40\u0e01\u0e30\u0e14\u0e30\u0e17\u0e35\u0e48\u0e2b\u0e21\u0e39\u0e48\u0e1a\u0e49\u0e32\u0e19"), false);
            ding(p);
        }
    }

    public static void onBossKill(ServerPlayerEntity p) {
        if (has(p, "bg_boss")) return;
        p.addCommandTag("bg_boss");
        p.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 70, 20));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal("\u00a7e\u0e2b\u0e21\u0e39\u0e48\u0e1a\u0e49\u0e32\u0e19\u0e2e\u0e34\u0e42\u0e19\u0e42\u0e21\u0e23\u0e34\u0e1b\u0e25\u0e2d\u0e14\u0e20\u0e31\u0e22\u0e41\u0e25\u0e49\u0e27")));
        p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("\u00a76\u00a7l\u5b8c\u3000\u7d50")));
        p.sendMessage(Text.literal("\u00a7e\u0e44\u0e1b\u0e04\u0e38\u0e22\u0e01\u0e31\u0e1a\u0e1c\u0e39\u0e49\u0e40\u0e12\u0e48\u0e32\u0e17\u0e32\u0e40\u0e01\u0e30\u0e14\u0e30\u0e2d\u0e35\u0e01\u0e04\u0e23\u0e31\u0e49\u0e07"), false);
    }
}
