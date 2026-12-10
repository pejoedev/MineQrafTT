package com.pejoedev.mineqraftt.machine;

import com.pejoedev.mineqraftt.item.ModComponents;
import com.pejoedev.mineqraftt.item.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.List;

/** Documents (things a Fax Machine sends) and turning text into book pages. */
public final class Documents {
	/** Characters per page when text is written into a book: about what fits on one book page. */
	public static final int PAGE_CHARS = 256;

	private Documents() {}

	public static boolean isDocument(ItemStack stack) {
		return stack.is(Items.WRITTEN_BOOK) || stack.is(Items.WRITABLE_BOOK)
			|| (stack.is(ModItems.SUBTITLE) && stack.has(ModComponents.SUBTITLE));
	}

	/** Splits text into book pages of at most {@link #PAGE_CHARS}, at most {@code maxPages}. */
	public static List<String> pages(String text, int maxPages) {
		List<String> pages = new ArrayList<>();
		String rest = text.strip();
		while (!rest.isEmpty() && pages.size() < maxPages) {
			int end = Math.min(PAGE_CHARS, rest.length());
			if (end < rest.length()) {
				int space = rest.lastIndexOf(' ', end); // break between words when possible
				if (space > PAGE_CHARS / 2) end = space;
			}
			pages.add(rest.substring(0, end).strip());
			rest = rest.substring(end).strip();
		}
		return pages;
	}

	/** A written book holding the text, for faxes that are plain text. */
	public static ItemStack writtenBook(String title, String author, String text) {
		List<Filterable<Component>> pages = pages(text, WritableBookContent.MAX_PAGES).stream()
			.map(page -> Filterable.<Component>passThrough(Component.literal(page)))
			.toList();
		String shortTitle = title.length() > WrittenBookContent.TITLE_MAX_LENGTH ? title.substring(0, WrittenBookContent.TITLE_MAX_LENGTH) : title;
		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(shortTitle), author, 0, pages, true));
		return book;
	}
}
