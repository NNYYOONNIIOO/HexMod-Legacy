package at.petra_k.hexcasting.common.misc;

import net.minecraft.util.ResourceLocation;

/** Registry IDs for the content supplied by Farmer's Future Delight. */
public final class FfdContent {
    public static final String MOD_ID = "farmers_future_delight";
    public static final ResourceLocation ALLAY = id("allay");
    public static final ResourceLocation AMETHYST_BLOCK = id("amethyst_block");
    public static final ResourceLocation AMETHYST_CLUSTER = id("amethyst_cluster");
    public static final ResourceLocation AMETHYST_SHARD = id("amethyst_shard");
    public static final ResourceLocation BUDDING_AMETHYST = id("budding_amethyst");
    public static final ResourceLocation HONEYCOMB = id("honeycomb");

    private FfdContent() {
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
