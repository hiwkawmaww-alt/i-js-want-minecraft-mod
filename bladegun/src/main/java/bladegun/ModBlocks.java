package bladegun;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public class ModBlocks {
    /** Unbreakable altar in the village shrine; touching it (after the quest) releases Kusanagi. */
    public static final Block SEALED_ALTAR = register("sealed_altar",
            new Block(AbstractBlock.Settings.create()
                    .strength(-1.0f, 3600000.0f)
                    .sounds(BlockSoundGroup.STONE)
                    .luminance(state -> 12)
                    .dropsNothing()));

    private static Block register(String name, Block block) {
        Identifier id = Identifier.of(BladeGun.MOD_ID, name);
        Registry.register(Registries.BLOCK, id, block);
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static void init() {}
}
