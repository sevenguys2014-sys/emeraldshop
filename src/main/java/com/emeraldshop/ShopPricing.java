package com.emeraldshop;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class ShopPricing {
	private static final Set<String> EXCLUDED_PATHS = Set.of(
			"air",
			"bedrock",
			"barrier",
			"light",
			"command_block",
			"chain_command_block",
			"repeating_command_block",
			"command_block_minecart",
			"structure_block",
			"structure_void",
			"jigsaw",
			"debug_stick",
			"knowledge_book",
			"spawner",
			"trial_spawner",
			"vault",
			"reinforced_deepslate",
			"budding_amethyst",
			"petrified_oak_slab",
			"farmland",
			"dirt_path",
			"chorus_plant",
			"end_portal_frame",
			"frogspawn",
			"player_head",
			"test_block",
			"test_instance_block",
			"emerald",
			"emerald_block"
	);

	private static List<Item> CACHED_ITEMS = null;

	private ShopPricing() {}

	public static List<Item> getSurvivalItems(String query) {
		if (CACHED_ITEMS == null) {
			List<Item> list = new ArrayList<>();
			for (Item item : BuiltInRegistries.ITEM) {
				if (item == Items.AIR) continue;
				String path = BuiltInRegistries.ITEM.getKey(item).getPath();
				if (isExcluded(path)) continue;
				list.add(item);
			}
			list.sort(Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item).getPath()));
			CACHED_ITEMS = list;
		}

		if (query == null || query.isBlank()) {
			return CACHED_ITEMS;
		}

		String q = query.toLowerCase(Locale.ROOT).trim();
		List<Item> filtered = new ArrayList<>();
		for (Item item : CACHED_ITEMS) {
			String path = BuiltInRegistries.ITEM.getKey(item).getPath();
			if (path.contains(q) || path.replace('_', ' ').contains(q)) {
				filtered.add(item);
			}
		}
		return filtered;
	}

	private static boolean isExcluded(String path) {
		if (EXCLUDED_PATHS.contains(path)) return true;
		if (path.endsWith("_spawn_egg")) return true;
		if (path.startsWith("infested_")) return true;
		return false;
	}

	/**
	 * Returns the price in Emeralds for buying 1 of the given item.
	 */
	public static int getPrice(Item item) {
		String path = BuiltInRegistries.ITEM.getKey(item).getPath();

		// Ultra-rare / Endgame
		if (path.equals("dragon_egg") || path.equals("nether_star") || path.equals("beacon")
				|| path.equals("elytra") || path.equals("heavy_core") || path.equals("mace")) {
			return 64;
		}
		if (path.equals("netherite_block")) return 56;
		if (path.equals("enchanted_golden_apple") || path.equals("trident")) return 40;
		if (path.startsWith("netherite_")) return 24;
		if (path.equals("totem_of_undying") || path.equals("ancient_debris") || path.equals("heart_of_the_sea")) return 18;
		if (path.equals("diamond_block")) return 32;
		if (path.contains("shulker_box")) return 16;
		if (path.equals("end_crystal") || path.equals("wither_skeleton_skull")) return 14;
		if (path.startsWith("diamond_")) return 8;
		if (path.equals("diamond")) return 5;
		if (path.equals("golden_apple") || path.equals("gold_block") || path.equals("iron_block")) return 6;
		if (path.contains("music_disc_") || path.contains("smithing_template") || path.contains("banner_pattern")) return 10;
		if (path.equals("ender_pearl") || path.equals("blaze_rod") || path.equals("ghast_tear")
				|| path.equals("saddle") || path.equals("name_tag") || path.equals("experience_bottle")) {
			return 3;
		}
		if (path.endsWith("_ingot") || path.endsWith("_ore") || path.contains("potion")
				|| path.equals("tnt") || path.equals("obsidian") || path.equals("crying_obsidian")) {
			return 2;
		}
		return 1;
	}
}
