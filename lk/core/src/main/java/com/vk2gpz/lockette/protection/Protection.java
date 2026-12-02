//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * A locked container or door: its [Private] sign, its [More Users] signs, and the blocks those signs may hang on.
 */
public final class Protection {
	private final Block privateSign;
	private final List<Block> moreUsersSigns;
	private final Collection<Block> holders;

	Protection(@NotNull Block privateSign, @NotNull List<Block> moreUsersSigns, @NotNull Collection<Block> holders) {
		this.privateSign = privateSign;
		this.moreUsersSigns = Collections.unmodifiableList(moreUsersSigns);
		this.holders = Collections.unmodifiableCollection(holders);
	}

	@NotNull
	public Block getPrivateSign() {
		return this.privateSign;
	}

	@NotNull
	public List<Block> getMoreUsersSigns() {
		return this.moreUsersSigns;
	}

	/**
	 * @return the [Private] sign first, then the [More Users] signs.
	 */
	@NotNull
	public List<Block> getSigns() {
		List<Block> list = new ArrayList<>(1 + this.moreUsersSigns.size());
		list.add(this.privateSign);
		list.addAll(this.moreUsersSigns);
		return list;
	}

	/**
	 * @return the blocks the signs of this protection hang on (the container, both halves of a chest,
	 * the blocks around a door...).
	 */
	@NotNull
	public Collection<Block> getHolders() {
		return this.holders;
	}

	public boolean isSameAs(@NotNull Protection other) {
		return this.privateSign.equals(other.privateSign);
	}
}
