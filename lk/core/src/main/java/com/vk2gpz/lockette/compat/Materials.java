//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.compat;

import com.vk2gpz.lockette.protection.LockType;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Knows which materials are lock signs, doors, chests and other lockable blocks.
 * <p>
 * Each material's kind is asked of the server ({@link BlockAccess#getKind}): on 1.13+ that comes from the block's
 * own data and state (a door is a door, a block with an inventory can be locked), so blocks added by later Minecraft
 * versions are recognized without changes here. Where the server cannot tell (1.8 - 1.12), the name decides, which
 * covers both the old names (WALL_SIGN, WOODEN_DOOR, TRAP_DOOR...) and the new ones (OAK_WALL_SIGN, OAK_DOOR...).
 */
public final class Materials {
	/**
	 * Name prefixes of variants that are the same block otherwise (oxidized and waxed copper).
	 */
	private static final String[] VARIANT_PREFIXES = {"WAXED_", "EXPOSED_", "WEATHERED_", "OXIDIZED_"};

	private final Map<Material, LockType> builtIn = new EnumMap<>(Material.class);
	private final Map<Material, String> families = new EnumMap<>(Material.class);
	private final Set<Material> wallSigns = EnumSet.noneOf(Material.class);
	private final Set<Material> standingSigns = EnumSet.noneOf(Material.class);
	private final Set<Material> signItems = EnumSet.noneOf(Material.class);
	private final Set<Material> gates = EnumSet.noneOf(Material.class);
	private final Set<Material> metal = EnumSet.noneOf(Material.class);
	private final Set<Material> air = EnumSet.noneOf(Material.class);
	private final Set<Material> hoes = EnumSet.noneOf(Material.class);
	private final Set<Material> tillable = EnumSet.noneOf(Material.class);
	private volatile Set<Material> custom = Collections.emptySet();
	private volatile Set<Material> excluded = Collections.emptySet();
	private int fromServer;

	public Materials(@NotNull BlockAccess access) {
		for (Material m : Material.values()) {
			String name = m.name();
			if (name.startsWith("LEGACY_")) {
				continue;
			}
			BlockKind kind = null;
			if (m.isBlock()) {
				try {
					kind = access.getKind(m);
				} catch (Throwable ignore) {
					// an odd block this version cannot describe: its name decides
				}
			}
			if (kind != null) {
				this.fromServer++;
			} else {
				kind = kindByName(name);
			}
			classify(m, name, kind);
		}
	}

	/**
	 * @return how the kinds of blocks were found, for the log.
	 */
	@NotNull
	public String getDescription() {
		return (this.fromServer > 0) ? "from the server (" + this.fromServer + " blocks)" : "by name";
	}

	/**
	 * The kind of a block, judged by its name only.
	 */
	@NotNull
	static BlockKind kindByName(@NotNull String name) {
		if (name.contains("HANGING_SIGN")) {
			return BlockKind.HANGING_SIGN;
		}
		if (name.equals("WALL_SIGN") || name.endsWith("_WALL_SIGN")) {
			return BlockKind.WALL_SIGN;
		}
		if (name.equals("SIGN_POST") || name.equals("SIGN") || name.endsWith("_SIGN")) {
			return BlockKind.STANDING_SIGN;
		}
		if (name.equals("CHEST") || name.equals("TRAPPED_CHEST") || name.endsWith("COPPER_CHEST")) {
			return BlockKind.CHEST;
		}
		if (name.equals("TRAP_DOOR") || name.endsWith("TRAPDOOR")) {
			return BlockKind.TRAPDOOR;
		}
		if (name.endsWith("FENCE_GATE")) {
			return BlockKind.FENCE_GATE;
		}
		if ((name.endsWith("_DOOR") && !name.contains("TRAP")) || name.equals("IRON_DOOR_BLOCK")) {
			return BlockKind.DOOR;
		}
		if (containerType(name) != null) {
			return BlockKind.INVENTORY;
		}
		return BlockKind.OTHER;
	}

	/**
	 * @return the lock type of a block with an inventory that has its own permission node, or null.
	 */
	@Nullable
	private static LockType containerType(String name) {
		if (name.equals("BARREL")) {
			return LockType.BARREL;
		}
		if (name.endsWith("SHULKER_BOX")) {
			return LockType.SHULKERBOX;
		}
		if (name.equals("FURNACE") || name.equals("BURNING_FURNACE") || name.equals("BLAST_FURNACE") || name.equals("SMOKER")) {
			return LockType.FURNACE;
		}
		if (name.equals("DISPENSER")) {
			return LockType.DISPENSER;
		}
		if (name.equals("DROPPER")) {
			return LockType.DROPPER;
		}
		if (name.equals("HOPPER")) {
			return LockType.HOPPER;
		}
		if (name.equals("BREWING_STAND")) {
			return LockType.BREWINGSTAND;
		}
		return null;
	}

	private void classify(Material m, String name, BlockKind kind) {
		// items and plain blocks Lockette looks at, by name on every version
		if (name.endsWith("AIR")) {
			this.air.add(m);
		}
		if (name.endsWith("_HOE")) {
			this.hoes.add(m);
		}
		if (name.equals("DIRT") || name.equals("GRASS") || name.equals("GRASS_BLOCK") || name.equals("COARSE_DIRT")
				|| name.equals("GRASS_PATH") || name.equals("DIRT_PATH") || name.equals("ROOTED_DIRT")) {
			this.tillable.add(m);
		}

		LockType type = null;
		switch (kind) {
			case WALL_SIGN:
				this.wallSigns.add(m);
				return;
			case STANDING_SIGN:
				this.standingSigns.add(m);
				if (!name.equals("SIGN_POST")) {
					this.signItems.add(m);
				}
				return;
			case DOOR:
				type = LockType.DOOR;
				break;
			case TRAPDOOR:
				type = LockType.TRAPDOOR;
				break;
			case FENCE_GATE:
				type = LockType.DOOR;
				this.gates.add(m);
				break;
			case CHEST:
				type = LockType.CHEST;
				break;
			case INVENTORY:
				// containers with their own permission node; any other block with an inventory is like a custom block
				type = containerType(name);
				if (type == null) {
					type = LockType.CUSTOM;
				}
				break;
			default: // hanging signs and everything else lock nothing
				return;
		}
		if (!m.isBlock()) {
			return; // an item with a block's name (the 1.8 door items): only placed blocks are locked
		}
		this.builtIn.put(m, type);
		this.families.put(m, family(name));
		if (name.startsWith("IRON_") && !type.isContainer()) {
			this.metal.add(m); // iron doors and trapdoors only open with redstone
		}
	}

	/**
	 * @return the name without the variant prefixes, e.g. CHEST for WAXED_OXIDIZED_COPPER_CHEST's COPPER_CHEST.
	 */
	private static String family(String name) {
		boolean found = true;
		while (found) {
			found = false;
			for (String prefix : VARIANT_PREFIXES) {
				if (name.startsWith(prefix)) {
					name = name.substring(prefix.length());
					found = true;
				}
			}
		}
		return name;
	}

	/**
	 * @return true if the two are the same block, or variants of it that work together (copper of any oxidation,
	 * waxed or not).
	 */
	public boolean sameKind(@NotNull Material a, @NotNull Material b) {
		if (a == b) {
			return true;
		}
		String fa = this.families.get(a);
		return fa != null && fa.equals(this.families.get(b));
	}

	/**
	 * @return the non-legacy blocks whose names match the pattern ({@code *} matches anything, case ignored).
	 */
	@NotNull
	public static Set<Material> matchBlocks(@NotNull String pattern) {
		StringBuilder regex = new StringBuilder();
		String[] parts = pattern.trim().toUpperCase().replace(' ', '_').split("\\*", -1);
		for (int i = 0; i < parts.length; i++) {
			if (i > 0) {
				regex.append(".*");
			}
			regex.append(Pattern.quote(parts[i]));
		}
		Pattern p = Pattern.compile(regex.toString());
		Set<Material> set = EnumSet.noneOf(Material.class);
		for (Material m : Material.values()) {
			if (m.isBlock() && !m.name().startsWith("LEGACY_") && p.matcher(m.name()).matches()) {
				set.add(m);
			}
		}
		return set;
	}

	/**
	 * Sets the blocks from custom-lockable-block-list.
	 */
	public void setCustom(@NotNull Set<Material> materials) {
		Set<Material> set = EnumSet.noneOf(Material.class);
		set.addAll(materials);
		this.custom = set;
	}

	/**
	 * Sets the blocks from excluded-lockable-block-list: they cannot be locked, even if built in or custom.
	 */
	public void setExcluded(@NotNull Set<Material> materials) {
		Set<Material> set = EnumSet.noneOf(Material.class);
		set.addAll(materials);
		this.excluded = set;
	}

	@NotNull
	public Set<Material> getExcluded() {
		return Collections.unmodifiableSet(this.excluded);
	}

	/**
	 * @return every block that can be locked (built in and custom, less the excluded), by lock type.
	 */
	@NotNull
	public Map<LockType, Set<Material>> getLockable() {
		Map<LockType, Set<Material>> map = new EnumMap<>(LockType.class);
		Set<Material> all = EnumSet.noneOf(Material.class);
		all.addAll(this.builtIn.keySet());
		all.addAll(this.custom);
		for (Material m : all) {
			LockType type = getType(m);
			if (type != null) {
				map.computeIfAbsent(type, t -> EnumSet.noneOf(Material.class)).add(m);
			}
		}
		return map;
	}

	@NotNull
	public Set<Material> getCustom() {
		return Collections.unmodifiableSet(this.custom);
	}

	/**
	 * @return the lock type of the material, or null if it cannot be locked.
	 */
	@Nullable
	public LockType getType(@NotNull Material m) {
		if (this.excluded.contains(m)) {
			return null;
		}
		LockType type = this.builtIn.get(m);
		if (type == null && this.custom.contains(m)) {
			type = LockType.CUSTOM;
		}
		return type;
	}

	@Nullable
	public LockType getType(@NotNull Block block) {
		return getType(block.getType());
	}

	public boolean isContainer(@NotNull Block block) {
		LockType type = getType(block);
		return type != null && type.isContainer();
	}

	public boolean isDoor(@NotNull Block block) {
		return getType(block.getType()) == LockType.DOOR;
	}

	public boolean isTrapDoor(@NotNull Block block) {
		return getType(block.getType()) == LockType.TRAPDOOR;
	}

	public boolean isGate(@NotNull Material m) {
		return this.gates.contains(m);
	}

	/**
	 * @return true for iron doors and trapdoors (they have their own sound).
	 */
	public boolean isMetal(@NotNull Material m) {
		return this.metal.contains(m);
	}

	public boolean isWallSign(@NotNull Block block) {
		return this.wallSigns.contains(block.getType());
	}

	public boolean isStandingSign(@NotNull Block block) {
		return this.standingSigns.contains(block.getType());
	}

	/**
	 * @return true if the item places a sign (hanging signs excluded).
	 */
	public boolean isSignItem(@NotNull Material m) {
		return this.signItems.contains(m);
	}

	public boolean isAir(@NotNull Material m) {
		return this.air.contains(m);
	}

	public boolean isHoe(@NotNull Material m) {
		return this.hoes.contains(m);
	}

	public boolean isTillable(@NotNull Material m) {
		return this.tillable.contains(m);
	}
}
