package com.starfantasy.pigworld.pigbin.item;

import com.starfantasy.pigworld.pigbin.client.EntityIconRenderer;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

public final class EntityIconItem extends Item {
    public static final String TAG_ENTITY_TYPE = "EntityType";
    public static final String TAG_ENTITY_DATA = "EntityData";
    public static final String TAG_CREAM_PIG = "CreamPig";
    public static final String TAG_ENTITY_SCALE = "EntityScale";
    public static final String TAG_ENTITY_YAW = "EntityYaw";
    public static final String TAG_ENTITY_PITCH = "EntityPitch";
    public static final String TAG_ENTITY_ROLL = "EntityRoll";
    public static final String TAG_ENTITY_FOLLOW_MOUSE = "EntityFollowMouse";
    public static final String TAG_ENTITY_OFFSET_X = "EntityOffsetX";
    public static final String TAG_ENTITY_OFFSET_Y = "EntityOffsetY";
    public static final String TAG_ENTITY_OFFSET_Z = "EntityOffsetZ";

    public EntityIconItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static ResourceLocation getDisplayEntityId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_ENTITY_TYPE, Tag.TAG_STRING)) {
            return null;
        }
        return ResourceLocation.tryParse(tag.getString(TAG_ENTITY_TYPE));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new EntityIconRenderer();
                }
                return renderer;
            }
        });
    }
}
