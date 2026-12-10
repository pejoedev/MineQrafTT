package com.pejoedev.mineqraftt.client.mixin;

import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the book screen's current page, which has no public getter. */
@Mixin(BookViewScreen.class)
public interface BookViewScreenAccessor {
	@Accessor("currentPage")
	int mineqraftt$getCurrentPage();
}
