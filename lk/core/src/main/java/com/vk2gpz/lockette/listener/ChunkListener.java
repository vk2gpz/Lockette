//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.listener;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.protection.SignTags;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Ties the names on Lockette signs to player UUIDs when their chunk is loaded, so signs written on an old
 * server (names only) get UUIDs without anybody touching them. Names of players who never played on this
 * server stay as they are until such a player uses the sign.
 */
public final class ChunkListener implements Listener {
	private final Lockette plugin;

	public ChunkListener(Lockette plugin) {
		this.plugin = plugin;
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onChunkLoad(ChunkLoadEvent event) {
		if (event.isNewChunk() || !this.plugin.getPlayerLookup().isLoaded()) {
			return; // a new chunk has no signs; before the player list is read, scanLoadedChunks() follows
		}
		scan(event.getChunk());
	}

	/**
	 * Scans the chunks that were loaded before Lockette could listen (spawn chunks, chunks near players on reload).
	 */
	public void scanLoadedChunks() {
		for (World world : this.plugin.getServer().getWorlds()) {
			Chunk[] chunks;
			try {
				chunks = world.getLoadedChunks();
			} catch (UnsupportedOperationException e) {
				continue; // Folia: chunks are scanned as they load, and signs when they are used
			}
			for (Chunk chunk : chunks) {
				scan(chunk);
			}
		}
	}

	/**
	 * Done a tick later, on the chunk's thread: blocks are not changed while the chunk is being loaded.
	 */
	private void scan(@NotNull Chunk chunk) {
		World world = chunk.getWorld();
		int cx = chunk.getX();
		int cz = chunk.getZ();
		Location loc = new Location(world, cx << 4, 64, cz << 4);
		this.plugin.getScheduler().runTask(loc, () -> {
			if (!world.isChunkLoaded(cx, cz)) {
				return;
			}
			SignTags tags = this.plugin.getSignTags();
			int tied = 0;
			int found = 0;
			for (BlockState state : world.getChunkAt(cx, cz).getTileEntities()) {
				if (!(state instanceof Sign) || tags.tagOf((Sign) state) == null) {
					continue;
				}
				// a fresh state: the one from the list is not updated by earlier writes
				found++;
				Block block = state.getBlock();
				BlockState fresh = block.getState();
				if (fresh instanceof Sign) {
					tied += this.plugin.getResolver().bindUnbound((Sign) fresh);
				}
			}
			if (found > 0 && Lockette.isDebugged("resolve")) {
				this.plugin.getLogger().info("Chunk " + world.getName() + " " + cx + "," + cz + ": " + found + " Lockette signs, "
						+ tied + " name lines tied to players.");
			}
		});
	}
}
