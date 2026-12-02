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

/**
 * Sorts materials by name, so the same rules work on 1.8 (WALL_SIGN, WOODEN_DOOR, TRAP_DOOR...) and on
 * 1.13+ (OAK_WALL_SIGN, OAK_DOOR, OAK_TRAPDOOR...), and pick up new wood or copper variants without changes.
 */
public final class Materials {
	private final Map<Material, LockType> builtIn = new EnumMap<>(Material.class);
	private final Set<Material> wallSigns = EnumSet.noneOf(Material.class);
	private final Set<Material> standingSigns = EnumSet.noneOf(Material.class);
	private final Set<Material> signItems = EnumSet.noneOf(Material.class);
	private final Set<Material> gates = EnumSet.noneOf(Material.class);
	private final Set<Material> metal = EnumSet.noneOf(Material.class);
	private final Set<Material> air = EnumSet.noneOf(Material.class);
	private final Set<Material> hoes = EnumSet.noneOf(Material.class);
	private final Set<Material> tillable = EnumSet.noneOf(Material.class);
	private volatile Set<Material> custom = Collections.emptySet();

	public Materials() {
		for (Material m : Material.values()) {
			String name = m.name();
			if (name.startsWith("LEGACY_")) {
				continue;
			}
			classify(m, name);
		}
	}

	private void classify(Material m, String name) {
		if (name.contains("HANGING_SIGN")) {
			return; // hanging signs do not lock anything
		}
		if (name.equals("WALL_SIGN") || name.endsWith("_WALL_SIGN")) {
			this.wallSigns.add(m);
			return;
		}
		if (name.equals("SIGN_POST") || name.equals("SIGN") || name.endsWith("_SIGN")) {
			this.standingSigns.add(m);
			if (!name.equals("SIGN_POST")) {
				this.signItems.add(m);
			}
			return;
		}
		if (name.endsWith("AIR")) {
			this.air.add(m);
			return;
		}
		if (name.endsWith("_HOE")) {
			this.hoes.add(m);
			return;
		}
		if (name.equals("DIRT") || name.equals("GRASS") || name.equals("GRASS_BLOCK") || name.equals("COARSE_DIRT")
				|| name.equals("GRASS_PATH") || name.equals("DIRT_PATH") || name.equals("ROOTED_DIRT")) {
			this.tillable.add(m);
		}

		LockType type = null;
		if (name.equals("CHEST") || name.equals("TRAPPED_CHEST") || name.endsWith("COPPER_CHEST")) {
			type = LockType.CHEST;
		} else if (name.equals("BARREL")) {
			type = LockType.BARREL;
		} else if (name.endsWith("SHULKER_BOX")) {
			type = LockType.SHULKERBOX;
		} else if (name.equals("FURNACE") || name.equals("BURNING_FURNACE") || name.equals("BLAST_FURNACE") || name.equals("SMOKER")) {
			type = LockType.FURNACE;
		} else if (name.equals("DISPENSER")) {
			type = LockType.DISPENSER;
		} else if (name.equals("DROPPER")) {
			type = LockType.DROPPER;
		} else if (name.equals("HOPPER")) {
			type = LockType.HOPPER;
		} else if (name.equals("BREWING_STAND")) {
			type = LockType.BREWINGSTAND;
		} else if (name.equals("TRAP_DOOR") || name.endsWith("TRAPDOOR")) {
			type = LockType.TRAPDOOR;
		} else if (name.endsWith("FENCE_GATE")) {
			type = LockType.DOOR;
			this.gates.add(m);
		} else if ((name.endsWith("_DOOR") && !name.contains("TRAP")) || name.equals("IRON_DOOR_BLOCK")) {
			type = LockType.DOOR;
		}
		if (type != null) {
			this.builtIn.put(m, type);
			if (name.startsWith("IRON_")) {
				this.metal.add(m);
			}
		}
	}

	/**
	 * Sets the blocks from custom-lockable-block-list.
	 */
	public void setCustom(@NotNull Set<Material> materials) {
		Set<Material> set = EnumSet.noneOf(Material.class);
		set.addAll(materials);
		this.custom = set;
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
		return this.builtIn.get(block.getType()) == LockType.DOOR;
	}

	public boolean isTrapDoor(@NotNull Block block) {
		return this.builtIn.get(block.getType()) == LockType.TRAPDOOR;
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
