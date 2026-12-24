/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;


/**
 * Generates blocks.tsv and items.txt of a protocol plugin from the (unobfuscated) vanilla server's classes.
 * <pre>
 * # in an empty directory, unpacks libraries/ and versions/
 * java -DbundlerMainClass=net.minecraft.data.Main -jar server.jar --reports
 * java -cp "$(find libraries versions -name '*.jar' | tr '\n' ':')" GenerateGameData.java {output directory}
 * </pre>
 */
public class GenerateGameData {

    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args[0]);
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        String version = SharedConstants.getCurrentVersion().name();

        List<String> blocks = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            List<String> heights = new ArrayList<>();
            int min = Integer.MAX_VALUE, max = -1;
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                int id = Block.getId(state);
                min = Math.min(min, id);
                max = Math.max(max, id);
                VoxelShape shape = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                double height = shape.isEmpty() ? 0 : shape.bounds().maxY;
                heights.add(height == Math.rint(height) ? String.valueOf((int) height) : String.valueOf((float) height));
            }
            if (max - min + 1 != heights.size()) throw new IllegalStateException("state ids are not contiguous: " + block);
            blocks.add(String.join("\t", BuiltInRegistries.BLOCK.getKey(block).getPath(),
                    String.valueOf(min), String.valueOf(max), String.valueOf(Block.getId(block.defaultBlockState())),
                    heights.stream().distinct().count() == 1 ? heights.getFirst() : String.join(",", heights)));
        }
        blocks.sort(null);
        blocks.addFirst("# name\tminStateId\tmaxStateId\tdefaultStateId\tcollisionHeight (single value, or one per state) -- minecraft " + version);
        Files.write(dir.resolve("blocks.tsv"), blocks);

        List<String> items = new ArrayList<>();
        items.add("# protocol id order of minecraft:item (minecraft " + version + ")");
        BuiltInRegistries.ITEM.forEach(item -> items.add(BuiltInRegistries.ITEM.getKey(item).getPath()));
        Files.write(dir.resolve("items.txt"), items);
        System.exit(0);
    }
}
