package com.pejoedev.mineqraftt.client;

import com.pejoedev.mineqraftt.ItemNames;
import com.pejoedev.mineqraftt.menu.MqttMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Shows the topic and message slots, with the text each item resolves to next to it. */
public class MqttScreen extends AbstractContainerScreen<MqttMenu> {
	// The dispenser background has the right size and player inventory; its 3x3 grid is painted over.
	private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/dispenser.png");
	private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
	private static final int PANEL_COLOR = 0xFFC6C6C6;
	private static final int LABEL_COLOR = 0xFF404040;
	private static final int VALUE_COLOR = 0xFF1E4FA0;
	private static final int HINT_COLOR = 0xFF808080;
	private static final int TEXT_X = 30;

	public MqttScreen(MqttMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int x = leftPos;
		int y = topPos;
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, x, y, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
		graphics.fill(x + 7, y + 16, x + imageWidth - 7, y + 72, PANEL_COLOR);
		graphics.blitSprite(GuiPipeline.TEXTURED, SLOT_SPRITE, x + MqttMenu.SLOT_X - 1, y + MqttMenu.TOPIC_SLOT_Y - 1, 18, 18);
		graphics.blitSprite(GuiPipeline.TEXTURED, SLOT_SPRITE, x + MqttMenu.SLOT_X - 1, y + MqttMenu.MESSAGE_SLOT_Y - 1, 18, 18);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		extractField(graphics, MqttMenu.TOPIC_SLOT_Y, "gui.mineqraftt.topic",
			ItemNames.of(menu.getTopicStack()), "gui.mineqraftt.topic.empty");
		extractField(graphics, MqttMenu.MESSAGE_SLOT_Y, "gui.mineqraftt.message",
			describeMessage(menu.getMessageStack()), menu.isReceiver() ? "gui.mineqraftt.message.any" : "gui.mineqraftt.message.empty");
	}

	/** Short summary of the item JSON that is sent: its id, plus a marker when it carries extra data. */
	private static String describeMessage(ItemStack stack) {
		String id = ItemNames.fullId(stack);
		if (id.isEmpty()) return "";
		if (stack.has(DataComponents.CUSTOM_NAME)) id += " \"" + stack.getHoverName().getString() + "\"";
		if (stack.isEnchanted()) id += " +ench";
		return id;
	}

	private void extractField(GuiGraphicsExtractor graphics, int y, String labelKey, String value, String emptyKey) {
		graphics.text(font, Component.translatable(labelKey), TEXT_X, y - 1, LABEL_COLOR, false);
		if (value.isEmpty()) {
			graphics.text(font, Component.translatable(emptyKey), TEXT_X, y + 9, HINT_COLOR, false);
		} else {
			graphics.text(font, fit(value, imageWidth - TEXT_X - 8), TEXT_X, y + 9, VALUE_COLOR, false);
		}
	}

	private String fit(String text, int width) {
		if (font.width(text) <= width) return text;
		return font.plainSubstrByWidth(text, width - font.width("...")) + "...";
	}
}
