package com.example.bwprotect;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class BwProtectMod implements ModInitializer {

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(BlockProtectionManager::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(BlockProtectionManager::save);

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!BlockProtectionManager.isEnabled()) return true;
            if (player.isCreative()) return true;

            if (!BlockProtectionManager.isPlayerPlaced(pos)) {
                player.sendMessage(Text.literal("§cMap ka pehle se bana block nahi tod sakte!"), true);
                return false;
            }
            return true;
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world instanceof ServerWorld serverWorld) {
                BlockProtectionManager.removePlaced(serverWorld, pos);
            }
        });

        UseBlockCallback.EVENT.register((PlayerEntity player, World world, Hand hand, BlockHitResult hitResult) -> {
            if (world.isClient || !(world instanceof ServerWorld serverWorld)) {
                return ActionResult.PASS;
            }

            ItemStack stack = player.getStackInHand(hand);

            if (BlockProtectionManager.isEnabled() && !player.isCreative()) {
                if (stack.isOf(Items.FIRE_CHARGE)) {
                    BlockPos targetPos = hitResult.getBlockPos().offset(hitResult.getSide());
                    if (!BlockProtectionManager.isPlayerPlaced(hitResult.getBlockPos())
                            && !BlockProtectionManager.isPlayerPlaced(targetPos)) {
                        player.sendMessage(Text.literal("§cFire charge se pre-built blocks nahi tod sakte!"), true);
                        return ActionResult.FAIL;
                    }
                }
            }

            BlockPos placePos = hitResult.getBlockPos().offset(hitResult.getSide());
            serverWorld.getServer().execute(() -> {
                if (!BlockProtectionManager.isEnabled()) return;
                BlockState placedState = serverWorld.getBlockState(placePos);
                if (!placedState.isAir() && !placedState.isOf(Blocks.FIRE)) {
                    BlockProtectionManager.markPlayerPlaced(serverWorld, placePos);
                }
            });

            return ActionResult.PASS;
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("bwprotect")
                    .requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.literal("on")
                            .executes(ctx -> toggle(ctx, true)))
                    .then(CommandManager.literal("off")
                            .executes(ctx -> toggle(ctx, false)))
                    .then(CommandManager.literal("clear")
                            .executes(this::clearBlocks)));
        });
    }

    private int toggle(CommandContext<ServerCommandSource> ctx, boolean enable) {
        ServerCommandSource source = ctx.getSource();
        BlockProtectionManager.setEnabled(source.getServer(), enable);
        source.sendFeedback(() -> Text.literal(enable
                ? "§aBedwars Map Protection ON! Sirf player-placed blocks tootenge."
                : "§eBedwars Map Protection OFF."), true);
        return 1;
    }

    private int clearBlocks(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        BlockProtectionManager.clearPlacedBlocks(source.getServer());
        source.sendFeedback(() -> Text.literal("§eTracked player-placed blocks clear kar diye gaye."), true);
        return 1;
    }
}
