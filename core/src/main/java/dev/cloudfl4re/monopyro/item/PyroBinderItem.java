package dev.cloudfl4re.monopyro.item;

import dev.cloudfl4re.monopyro.api.StageAccess;
import dev.cloudfl4re.monopyro.api.StageInfo;
import dev.cloudfl4re.monopyro.block.DeviceBlock;
import dev.cloudfl4re.monopyro.block.DeviceEntity;
import dev.cloudfl4re.monopyro.block.StageBlocks;
import dev.cloudfl4re.monopyro.server.StageRegistry;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

public final class PyroBinderItem extends Item {
    private static final String STAGE_ID = "monopyro_stage_id";
    private static final String STAGE_NAME = "monopyro_stage_name";

    public PyroBinderItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createForStage(StageInfo stage) {
        var stack = new ItemStack(StageBlocks.PYRO_BINDER.get());
        applyStage(stack, stage);
        return stack;
    }

    public static void applyStage(ItemStack stack, StageInfo stage) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString(STAGE_ID, stage.id().toString());
            tag.putString(STAGE_NAME, stage.name());
        });
    }

    public static String stageId(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(STAGE_ID);
    }

    public static String stageName(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(STAGE_NAME);
    }

    public static void giveOrUpdate(ServerPlayer player, StageInfo stage) {
        var inventory = player.getInventory();
        String id = stage.id().toString();
        boolean found = false;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            if (!stack.is(StageBlocks.PYRO_BINDER.get()) || !id.equals(stageId(stack))) continue;
            if (found) inventory.setItem(slot, ItemStack.EMPTY);
            else applyStage(stack, stage);
            found = true;
        }
        if (found) {
            inventory.setChanged();
            return;
        }
        var stack = createForStage(stage);
        if (inventory.getFreeSlot() < 0 || !inventory.add(stack)) player.spawnAtLocation(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        String name = stageName(stack);
        return name.isEmpty() ? super.getName(stack) : Component.translatable("item.monopyro.pyro_binder.bound", name);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String name = stageName(stack);
        var target = name.isEmpty() ? Component.translatable("monopyro.binder.unassigned") : Component.literal(name);
        lines.add(Component.translatable("monopyro.binder.target", target).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("monopyro.binder.usage").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof DeviceBlock block)
                || !(level.getBlockEntity(pos) instanceof DeviceEntity device)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.PASS;
        if (!canManage(player)) return InteractionResult.CONSUME;
        var label = device.name().isEmpty() ? block.getName() : Component.literal(device.name());
        String previous = device.stageId();
        if (player.isShiftKeyDown()) {
            if (previous.isEmpty()) {
                feedback(player, "not_bound");
            } else {
                device.bindStage("");
                level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.35F, 0.65F);
                feedback(player, "unbound", label);
            }
            return InteractionResult.CONSUME;
        }
        var stack = context.getItemInHand();
        var target = StageRegistry.of(player.serverLevel().getServer()).byId(stageId(stack));
        if (target == null) {
            feedback(player, "select");
            return InteractionResult.CONSUME;
        }
        if (!target.name().equals(stageName(stack))) applyStage(stack, target);
        String next = target.id().toString();
        if (previous.equals(next)) {
            feedback(player, "already_bound", label, target.name());
        } else {
            device.bindStage(next);
            level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.35F, 1.4F);
            feedback(player, previous.isEmpty() ? "bound" : "transferred", label, target.name());
        }
        return InteractionResult.CONSUME;
    }

    private static boolean canManage(ServerPlayer player) {
        if (StageAccess.manage(player)) return true;
        player.displayClientMessage(Component.translatable("monopyro.error.denied").withStyle(ChatFormatting.RED), false);
        return false;
    }

    private static void feedback(ServerPlayer player, String action, Object... args) {
        var color = switch (action) {
            case "bound", "transferred" -> ChatFormatting.GREEN;
            case "select" -> ChatFormatting.RED;
            default -> ChatFormatting.YELLOW;
        };
        player.displayClientMessage(Component.translatable("monopyro.binder." + action, args).withStyle(color), false);
    }
}
