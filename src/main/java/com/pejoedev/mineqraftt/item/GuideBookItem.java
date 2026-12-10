package com.pejoedev.mineqraftt.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.stream.IntStream;

/**
 * The in-game guide. It opens like a written book; its pages are translation keys
 * ("book.mineqraftt.guide.page.N.title" and ".body" in the language file), so the text is always current and translatable.
 */
public class GuideBookItem extends Item {
	public static final int PAGES = 20;

	public GuideBookItem(Properties properties) {
		super(properties);
	}

	public static WrittenBookContent content() {
		List<Filterable<Component>> pages = IntStream.rangeClosed(1, PAGES)
			.mapToObj(i -> Filterable.<Component>passThrough(page(i)))
			.toList();
		return new WrittenBookContent(Filterable.passThrough("MineQrafTT Guide"), "MineQrafTT", 0, pages, true);
	}

	/**
	 * A bold title and the body text. Styled here rather than with formatting codes in the language file:
	 * a reset code there would switch to the default (light) text colour instead of the book's dark ink.
	 */
	private static Component page(int i) {
		String key = "book.mineqraftt.guide.page." + i;
		return Component.empty()
			.append(Component.translatable(key + ".title").withStyle(ChatFormatting.BOLD))
			.append("\n\n")
			.append(Component.translatable(key + ".body"));
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		player.openItemGui(stack, hand);
		return InteractionResult.SUCCESS;
	}
}
