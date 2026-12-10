package com.pejoedev.mineqraftt.client;

import com.pejoedev.mineqraftt.config.MqttConfig;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/** Broker settings. Saving reconnects right away if a world is open. */
public class MqttConfigScreen extends Screen {
	private static final int FIELD_WIDTH = 240;
	private static final int ROW_HEIGHT = 36;

	private final @Nullable Screen parent;
	private EditBox brokerUrl;
	private EditBox username;
	private EditBox password;
	private EditBox topicPrefix;

	public MqttConfigScreen(@Nullable Screen parent) {
		super(Component.translatable("config.mineqraftt.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		MqttConfig config = MqttConfig.get();
		int x = (width - FIELD_WIDTH) / 2;
		int y = 50;

		brokerUrl = field(x, y, "config.mineqraftt.broker_url", config.brokerUrl);
		username = field(x, y + ROW_HEIGHT, "config.mineqraftt.username", config.username);
		password = field(x, y + ROW_HEIGHT * 2, "config.mineqraftt.password", config.password);
		password.addFormatter((text, offset) -> FormattedCharSequence.forward("*".repeat(text.length()), Style.EMPTY));
		topicPrefix = field(x, y + ROW_HEIGHT * 3, "config.mineqraftt.topic_prefix", config.topicPrefix);

		int buttonY = y + ROW_HEIGHT * 4 + 8;
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> save()).bounds(x, buttonY, FIELD_WIDTH / 2 - 2, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose()).bounds(x + FIELD_WIDTH / 2 + 2, buttonY, FIELD_WIDTH / 2 - 2, 20).build());
	}

	private EditBox field(int x, int y, String key, String value) {
		EditBox box = new EditBox(font, x, y, FIELD_WIDTH, 20, Component.translatable(key));
		box.setMaxLength(512);
		box.setValue(value);
		return addRenderableWidget(box);
	}

	private void save() {
		MqttConfig config = MqttConfig.get().copy();
		config.brokerUrl = brokerUrl.getValue();
		config.username = username.getValue();
		config.password = password.getValue();
		config.topicPrefix = topicPrefix.getValue();
		MqttConfig.save(config);
		MqttManager.restart();
		onClose();
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.centeredText(font, title.getString(), width / 2, 20, 0xFFFFFFFF);
		int x = (width - FIELD_WIDTH) / 2;
		label(graphics, "config.mineqraftt.broker_url", x, brokerUrl.getY());
		label(graphics, "config.mineqraftt.username", x, username.getY());
		label(graphics, "config.mineqraftt.password", x, password.getY());
		label(graphics, "config.mineqraftt.topic_prefix", x, topicPrefix.getY());
	}

	private void label(GuiGraphicsExtractor graphics, String key, int x, int fieldY) {
		graphics.text(font, Component.translatable(key), x, fieldY - 11, 0xFFA0A0A0);
	}
}
