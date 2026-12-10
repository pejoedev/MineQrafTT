package com.pejoedev.mineqraftt.client;

import com.pejoedev.mineqraftt.item.PostalAddress;
import com.pejoedev.mineqraftt.machine.MachineLayout;
import com.pejoedev.mineqraftt.machine.MachineMenu;
import com.pejoedev.mineqraftt.protocol.Addresses;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** GUI for every machine: draws the slots from its layout, their labels, and one info line (status or address). */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
	// The dispenser background has the right size and player inventory; its 3x3 grid is painted over.
	private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/dispenser.png");
	private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
	private static final int PANEL_COLOR = 0xFFC6C6C6;
	private static final int LABEL_COLOR = 0xFF404040;
	private static final int INFO_COLOR = 0xFF1E4FA0;
	private static final int INFO_Y = 58;

	public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
		graphics.fill(leftPos + 7, topPos + 16, leftPos + imageWidth - 7, topPos + 71, PANEL_COLOR);
		for (MachineLayout.SlotSpec slot : menu.machine().layout().slots()) {
			graphics.blitSprite(GuiPipeline.TEXTURED, SLOT_SPRITE, leftPos + slot.x() - 1, topPos + slot.y() - 1, 18, 18);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		for (MachineLayout.SlotSpec slot : menu.machine().layout().slots()) {
			if (slot.label() == null) continue;
			Component label = Component.translatable("slot.mineqraftt." + slot.label());
			graphics.text(font, label, slot.x() + 8 - font.width(label) / 2, slot.y() - 11, LABEL_COLOR, false);
		}
		Component info = info();
		if (info != null) {
			graphics.text(font, info, (imageWidth - font.width(info)) / 2, INFO_Y, INFO_COLOR, false);
		}
	}

	private @Nullable Component info() {
		int status = menu.status();
		if (status > 0 && status < menu.machine().layout().statuses()) {
			return Component.translatable("status.mineqraftt." + menu.machine().id() + "." + status);
		}
		int noteSlot = menu.machine().layout().noteSlot();
		if (noteSlot < 0) return null;
		ItemStack note = menu.containerItem(noteSlot);
		if (note.isEmpty()) return null;
		String filter = Addresses.receiveFilter(note);
		PostalAddress address = Addresses.addressOf(note);
		if (filter == null && address == null) return Component.translatable("info.mineqraftt.unsigned");
		return Component.literal("→ " + fit(filter != null ? filter : address.address(), imageWidth - 20));
	}

	private String fit(String text, int width) {
		if (font.width(text) <= width) return text;
		return font.plainSubstrByWidth(text, width - font.width("...")) + "...";
	}
}
