package com.example.bwprotect;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLong;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

public class BlockProtectionManager {
    private static boolean enabled = false;
    private static final Set<Long> playerPlacedBlocks = new HashSet<>();

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(MinecraftServer server, boolean value) {
        enabled = value;
        if (!value) {
            playerPlacedBlocks.clear();
        }
        save(server);
    }

    public static void clearPlacedBlocks(MinecraftServer server) {
        playerPlacedBlocks.clear();
        save(server);
    }

    public static void markPlayerPlaced(ServerWorld world, BlockPos pos) {
        if (!enabled) return;
        playerPlacedBlocks.add(pos.asLong());
        save(world.getServer());
    }

    public static boolean isPlayerPlaced(BlockPos pos) {
        return playerPlacedBlocks.contains(pos.asLong());
    }

    public static void removePlaced(ServerWorld world, BlockPos pos) {
        if (playerPlacedBlocks.remove(pos.asLong())) {
            save(world.getServer());
        }
    }

    private static File getDataFile(MinecraftServer server) {
        File dataDir = server.getSavePath(WorldSavePath.ROOT).resolve("data").toFile();
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }
        return new File(dataDir, "bw_placed_blocks.dat");
    }

    public static void load(MinecraftServer server) {
        playerPlacedBlocks.clear();
        enabled = false;

        File file = getDataFile(server);
        if (!file.exists()) return;

        try {
            NbtCompound root = NbtIo.readCompressed(file);
            enabled = root.getBoolean("enabled");
            NbtList list = root.getList("blocks", 6);
            for (int i = 0; i < list.size(); i++) {
                playerPlacedBlocks.add(((NbtLong) list.get(i)).longValue());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void save(MinecraftServer server) {
        if (server == null) return;
        File file = getDataFile(server);

        NbtCompound root = new NbtCompound();
        root.putBoolean("enabled", enabled);

        NbtList list = new NbtList();
        for (long posLong : playerPlacedBlocks) {
            list.add(NbtLong.of(posLong));
        }
        root.put("blocks", list);

        try {
            NbtIo.writeCompressed(root, file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
