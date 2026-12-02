//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.compat.modern;

import com.vk2gpz.lockette.store.LineRecord;
import com.vk2gpz.lockette.store.SignStore;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * {@link SignStore} for 1.14+: the players are kept in the sign's PersistentDataContainer, so they move and
 * vanish with the sign. For each name line (1 - 3):
 * <ul>
 *   <li>{@code lockette:lineN} - the player's UUID, as a string</li>
 *   <li>{@code lockette:lineN_name} - the name the UUID was tied to (to notice text changed by other means)</li>
 * </ul>
 */
public final class PdcSignStore implements SignStore {
	private final NamespacedKey[] uuidKeys = new NamespacedKey[4];
	private final NamespacedKey[] nameKeys = new NamespacedKey[4];

	public PdcSignStore(Plugin plugin) {
		for (int i = 1; i < 4; i++) {
			this.uuidKeys[i] = new NamespacedKey(plugin, "line" + i);
			this.nameKeys[i] = new NamespacedKey(plugin, "line" + i + "_name");
		}
	}

	@Nullable
	@Override
	public LineRecord read(@NotNull Sign sign, int line) {
		PersistentDataContainer pdc = sign.getPersistentDataContainer();
		String uuid = pdc.get(this.uuidKeys[line], PersistentDataType.STRING);
		String name = pdc.get(this.nameKeys[line], PersistentDataType.STRING);
		if (uuid == null || name == null) {
			return null;
		}
		try {
			return new LineRecord(name, UUID.fromString(uuid));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	@Override
	public void write(@NotNull Sign sign, int line, @Nullable LineRecord record) {
		PersistentDataContainer pdc = sign.getPersistentDataContainer();
		if (record == null) {
			pdc.remove(this.uuidKeys[line]);
			pdc.remove(this.nameKeys[line]);
		} else {
			pdc.set(this.uuidKeys[line], PersistentDataType.STRING, record.getUuid().toString());
			pdc.set(this.nameKeys[line], PersistentDataType.STRING, record.getName());
		}
	}

	@NotNull
	@Override
	public String getDescription() {
		return "on the signs (persistent data)";
	}

	@Override
	public void clear(@NotNull Block block) {
		// the records are part of the sign and are gone with it
	}
}
