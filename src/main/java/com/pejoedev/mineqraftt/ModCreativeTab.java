package com.pejoedev.mineqraftt;

import com.pejoedev.mineqraftt.item.ModItems;
import com.pejoedev.mineqraftt.machine.Machine;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A creative tab with every block and item of the mod. */
public final class ModCreativeTab {
	private ModCreativeTab() {}

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MineQrafTT.id("main"), FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.mineqraftt"))
			.icon(() -> new ItemStack(Machine.TRANSMITTER.block()))
			.displayItems((parameters, output) -> {
				output.accept(new ItemStack(ModItems.GUIDE_BOOK));
				for (Machine machine : Machine.values()) output.accept(new ItemStack(machine.block()));
				output.accept(new ItemStack(ModItems.POSTAL_NOTE));
				output.accept(new ItemStack(ModItems.SEALED_NOTE));
				output.accept(new ItemStack(ModItems.VOID_ADDRESS));
				output.accept(new ItemStack(ModItems.SUBTITLE));
				output.accept(new ItemStack(ModItems.REALITY_SHARD));
			})
			.build());
	}
}
