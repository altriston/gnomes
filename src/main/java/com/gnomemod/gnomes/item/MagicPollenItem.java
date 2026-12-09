package com.gnomemod.gnomes.item;

import java.util.List;

import com.gnomemod.gnomes.world.PollenData;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Magic Pollen: right-click a block to sprinkle it. For 10 minutes hostile mobs
 * spawn much more often in a 5x5 block area around that spot.
 */
public class MagicPollenItem extends Item {
    public MagicPollenItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos center = context.getClickedPos().relative(context.getClickedFace());
        PollenData.get(level).addZone(center, level.getGameTime() + PollenData.DURATION_TICKS);
        level.playSound(null, center, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.6F);
        if (context.getPlayer() != null) {
            context.getItemInHand().consume(1, context.getPlayer());
            context.getPlayer().displayClientMessage(Component.translatable("message.gnomes.pollen_used"), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.gnomes.magic_pollen.desc"));
    }
}
