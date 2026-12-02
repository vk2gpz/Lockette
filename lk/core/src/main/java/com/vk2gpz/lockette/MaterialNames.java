//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette;

import com.vk2gpz.lockette.compat.BlockAccessFactory;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Reads the entries of custom-lockable-block-list: material names of this or of other Minecraft versions, and
 * the numeric block ids older Lockette versions wrote there.
 */
final class MaterialNames {
	/**
	 * Block ids of 1.8 - 1.12 that make sense to lock (for when ids are found on a 1.13+ server).
	 */
	private static final Map<Integer, String> IDS = new HashMap<>();
	/**
	 * Names that changed in 1.13 (pre-1.13 name -> 1.13+ name).
	 */
	private static final Map<String, String> RENAMED = new HashMap<>();
	private static final Map<String, String> RENAMED_BACK = new HashMap<>();

	static {
		IDS.put(22, "LAPIS_BLOCK");
		IDS.put(23, "DISPENSER");
		IDS.put(25, "NOTE_BLOCK");
		IDS.put(41, "GOLD_BLOCK");
		IDS.put(42, "IRON_BLOCK");
		IDS.put(47, "BOOKSHELF");
		IDS.put(54, "CHEST");
		IDS.put(57, "DIAMOND_BLOCK");
		IDS.put(58, "WORKBENCH");
		IDS.put(61, "FURNACE");
		IDS.put(62, "BURNING_FURNACE");
		IDS.put(84, "JUKEBOX");
		IDS.put(116, "ENCHANTMENT_TABLE");
		IDS.put(117, "BREWING_STAND");
		IDS.put(118, "CAULDRON");
		IDS.put(130, "ENDER_CHEST");
		IDS.put(133, "EMERALD_BLOCK");
		IDS.put(138, "BEACON");
		IDS.put(145, "ANVIL");
		IDS.put(146, "TRAPPED_CHEST");
		IDS.put(152, "REDSTONE_BLOCK");
		IDS.put(154, "HOPPER");
		IDS.put(158, "DROPPER");
		String[] colors = {"WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME", "PINK", "GRAY",
				"SILVER", "CYAN", "PURPLE", "BLUE", "BROWN", "GREEN", "RED", "BLACK"};
		for (int i = 0; i < colors.length; i++) {
			IDS.put(219 + i, colors[i] + "_SHULKER_BOX");
		}

		rename("ENCHANTMENT_TABLE", "ENCHANTING_TABLE");
		rename("WORKBENCH", "CRAFTING_TABLE");
		rename("BURNING_FURNACE", "FURNACE");
		rename("SILVER_SHULKER_BOX", "LIGHT_GRAY_SHULKER_BOX");
		rename("MOB_SPAWNER", "SPAWNER");
		rename("COMMAND", "COMMAND_BLOCK");
		rename("WOODEN_DOOR", "OAK_DOOR");
		rename("IRON_DOOR_BLOCK", "IRON_DOOR");
		rename("TRAP_DOOR", "OAK_TRAPDOOR");
		rename("FENCE_GATE", "OAK_FENCE_GATE");
	}

	private static void rename(String legacy, String modern) {
		RENAMED.put(legacy, modern);
		if (!legacy.equals("BURNING_FURNACE")) {
			RENAMED_BACK.put(modern, legacy);
		}
	}

	private MaterialNames() {
	}

	/**
	 * @return true if the entry is a numeric block id.
	 */
	static boolean isId(@NotNull Object entry) {
		return entry instanceof Number || entry.toString().trim().matches("\\d+");
	}

	/**
	 * @return the material for a list entry on this server, or null.
	 */
	@Nullable
	@SuppressWarnings("deprecation")
	static Material resolve(@NotNull Object entry) {
		String text = entry.toString().trim();
		if (isId(entry)) {
			int id = (entry instanceof Number) ? ((Number) entry).intValue() : Integer.parseInt(text);
			if (!BlockAccessFactory.isModern()) {
				return Material.getMaterial(id);
			}
			text = IDS.get(id);
			if (text == null) {
				return null;
			}
		}
		String name = text.toUpperCase().replace(' ', '_').replace("MINECRAFT:", "");
		Material m = Material.matchMaterial(name);
		if (m != null && !m.name().startsWith("LEGACY_")) {
			return m;
		}
		String other = BlockAccessFactory.isModern() ? RENAMED.get(name) : RENAMED_BACK.get(name);
		return (other == null) ? null : Material.matchMaterial(other);
	}
}
