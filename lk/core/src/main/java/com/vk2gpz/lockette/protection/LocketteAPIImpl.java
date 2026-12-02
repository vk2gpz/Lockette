//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.api.LocketteAPI;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class LocketteAPIImpl implements LocketteAPI {
	private final Lockette plugin;

	public LocketteAPIImpl(@NotNull Lockette plugin) {
		this.plugin = plugin;
	}

	@Override
	public boolean isProtected(@NotNull Block block) {
		return this.plugin.getFinder().isProtected(block);
	}

	@Override
	public boolean isLockable(@NotNull Block block) {
		LockType type = this.plugin.getMaterials().getType(block);
		if (type == LockType.DOOR) {
			return this.plugin.getLocketteConfig().isProtectDoors();
		}
		if (type == LockType.TRAPDOOR) {
			return this.plugin.getLocketteConfig().isProtectTrapDoors();
		}
		return type != null;
	}

	@Nullable
	@Override
	public UUID getOwner(@NotNull Block block) {
		Protection p = this.plugin.getFinder().find(block);
		return (p == null) ? null : this.plugin.getResolver().getOwner(p);
	}

	@Nullable
	@Override
	public String getOwnerName(@NotNull Block block) {
		Protection p = this.plugin.getFinder().find(block);
		return (p == null) ? null : this.plugin.getResolver().getOwnerName(p);
	}

	@Nullable
	@Override
	public Block getPrivateSign(@NotNull Block block) {
		Protection p = this.plugin.getFinder().find(block);
		return (p == null) ? null : p.getPrivateSign();
	}

	@NotNull
	@Override
	public List<String> getUsers(@NotNull Block block) {
		Protection p = this.plugin.getFinder().find(block);
		return (p == null) ? Collections.<String>emptyList() : this.plugin.getResolver().getUserLines(p);
	}

	@Override
	public boolean isOwner(@NotNull Block block, @NotNull OfflinePlayer player) {
		Protection p = this.plugin.getFinder().find(block);
		return p == null || this.plugin.getResolver().isOwner(p, player);
	}

	@Override
	public boolean isUser(@NotNull Block block, @NotNull OfflinePlayer player) {
		Protection p = this.plugin.getFinder().find(block);
		return p == null || this.plugin.getResolver().isUser(p, player);
	}

	@Override
	public boolean isEveryone(@NotNull Block block) {
		Protection p = this.plugin.getFinder().find(block);
		return p == null || this.plugin.getResolver().isEveryone(p);
	}
}
