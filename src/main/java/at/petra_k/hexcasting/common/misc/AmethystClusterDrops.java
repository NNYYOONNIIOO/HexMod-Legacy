package at.petra_k.hexcasting.common.misc;

import at.petra_k.hexcasting.api.HexAPI;
import at.petra_k.hexcasting.common.lib.HexItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Iterator;

/** Adjusts Farmer's Future Delight's mature amethyst cluster drops. */
@Mod.EventBusSubscriber(modid = HexAPI.MOD_ID)
public final class AmethystClusterDrops {
    private AmethystClusterDrops() {
    }

    @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
    public static void onHarvestDrops(BlockEvent.HarvestDropsEvent event) {
        if (event == null || event.getWorld() == null || event.getWorld().isRemote
            || event.getState() == null || event.getState().getBlock() == null
            || !FfdContent.AMETHYST_CLUSTER.equals(event.getState().getBlock().getRegistryName())
            || event.isSilkTouching()) {
            return;
        }

        int fortune = Math.max(0, event.getFortuneLevel());
        boolean maxHarvestable = isMaxHarvestable(event);
        int dustCount = maxHarvestable
            ? 2 + event.getWorld().rand.nextInt(3 + fortune)
            : event.getWorld().rand.nextInt(3);
        Item dust = HexItems.EXTRA_ITEMS.get("amethyst_dust");
        if (dust != null && dustCount > 0) {
            event.getDrops().add(new ItemStack(dust, dustCount));
        }

        // The provider's normal shard drop is retained, but reduced by the
        // same 50% modifier as Hex's amethyst-cluster loot injection.  Do not
        // replace it with a random stack: that would discard other drop
        // conditions and could create shards when the provider supplied none.
        Iterator<ItemStack> drops = event.getDrops().iterator();
        while (drops.hasNext()) {
            ItemStack stack = drops.next();
            if (!stack.isEmpty() && FfdContent.AMETHYST_SHARD.equals(stack.getItem().getRegistryName())) {
                int reducedCount = stack.getCount() / 2;
                if (reducedCount <= 0) {
                    drops.remove();
                } else {
                    stack.setCount(reducedCount);
                }
            }
        }

        Item charged = HexItems.EXTRA_ITEMS.get("charged_amethyst");
        float chance = maxHarvestable ? chargedChance(fortune) : 0.125F;
        if (charged != null && event.getWorld().rand.nextFloat() < chance) {
            event.getDrops().add(new ItemStack(charged, 1));
        }
        // HarvestDropsEvent is filtered once more by Block#dropBlockAsItem;
        // the replacement shards and charged crystal are intentional drops.
        event.setDropChance(1.0F);
    }

    private static boolean isMaxHarvestable(BlockEvent.HarvestDropsEvent event) {
        EntityPlayer harvester = event.getHarvester();
        if (harvester == null) {
            return false;
        }
        ItemStack tool = harvester.getHeldItemMainhand();
        return tool != null && !tool.isEmpty()
            && tool.canHarvestBlock(event.getState());
    }

    private static float chargedChance(int fortune) {
        switch (fortune) {
            case 0: return 0.25F;
            case 1: return 0.35F;
            case 2: return 0.50F;
            case 3: return 0.75F;
            default: return 1.0F;
        }
    }
}
