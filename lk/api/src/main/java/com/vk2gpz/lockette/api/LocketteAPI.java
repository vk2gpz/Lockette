//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//

package com.vk2gpz.lockette.api;

import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * What other plugins can ask Lockette about a block.
 * <p>
 * Get it with {@link LocketteProvider#get()}, which returns {@code null} while Lockette is not enabled.
 * Every method may be called with any block: a protected container or door, one of its [Private] or
 * [More Users] signs, or a block that holds such a sign.
 * <p>
 * Call it from the thread that owns the block (the main thread, or the block's region thread on Folia).
 */
@SuppressWarnings("unused")
public interface LocketteAPI {
	/**
	 * @return true if the block is locked by a [Private] sign, or is such a sign.
	 */
	boolean isProtected(@NotNull Block block);

	/**
	 * @return true if the block is a type that could be locked with the current configuration.
	 */
	boolean isLockable(@NotNull Block block);

	/**
	 * @return the UUID of the owner, or null if the block is not protected or the owner is unknown
	 * (a name on an old sign that no player on this server has used).
	 */
	@Nullable
	UUID getOwner(@NotNull Block block);

	/**
	 * @return the owner's name as written on the [Private] sign, or null if the block is not protected.
	 */
	@Nullable
	String getOwnerName(@NotNull Block block);

	/**
	 * @return the [Private] sign that protects the block, or null.
	 */
	@Nullable
	Block getPrivateSign(@NotNull Block block);

	/**
	 * @return the lines naming the users of the block (owner first), as written on its signs, colors removed.
	 * Tags like [Everyone] or [Timer:5] are included as written. Empty if the block is not protected.
	 */
	@NotNull
	List<String> getUsers(@NotNull Block block);

	/**
	 * @return true if the player owns the block, or the block is not protected.
	 */
	boolean isOwner(@NotNull Block block, @NotNull OfflinePlayer player);

	/**
	 * @return true if the player may use the block: owner, a listed user, [Everyone], [Operators] for
	 * operators, or a member of a listed [group] (online players, needs Vault). Also true if not protected.
	 */
	boolean isUser(@NotNull Block block, @NotNull OfflinePlayer player);

	/**
	 * @return true if the block is not protected, or its signs list [Everyone].
	 */
	boolean isEveryone(@NotNull Block block);
}
