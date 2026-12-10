package com.pejoedev.mineqraftt.machine;

import com.pejoedev.mineqraftt.MineQrafTT;
import com.pejoedev.mineqraftt.machine.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;

import static com.pejoedev.mineqraftt.machine.Machine.Flags.*;
import static com.pejoedev.mineqraftt.machine.MachineLayout.slot;

/** Every MQTT block: its id, GUI layout, block class and block entity. */
public enum Machine {
	TRANSMITTER("transmitter", NETWORKED, MachineBlock::new, TransmitterBlockEntity::new,
		new MachineLayout(List.of(
			slot(53, SlotKind.POSTAL_NOTE, "postal_notes"),
			slot(107, SlotKind.ITEM, "message")), 0)),
	RECEIVER("receiver", NETWORKED, ReceiverBlock::new, ReceiverBlockEntity::new,
		new MachineLayout(List.of(
			slot(53, SlotKind.ANY_NOTE, "address"),
			slot(107, SlotKind.ITEM, "filter")), 0)),
	LOGGER("logger", NETWORKED, MachineBlock::new, LoggerBlockEntity::new,
		new MachineLayout(List.of(slot(80, SlotKind.POSTAL_NOTE, "postal_note")), 0)),
	INVENTORY_SCANNER("inventory_scanner", NETWORKED, MachineBlock::new, InventoryScannerBlockEntity::new,
		new MachineLayout(List.of(slot(80, SlotKind.POSTAL_NOTE, "postal_note")), 0)),
	SIGNER("signer", LOCAL, MachineBlock::new, SignerBlockEntity::new,
		new MachineLayout(List.of(
			slot(35, SlotKind.NAME_TAG, "name_tag"),
			slot(80, SlotKind.ANY_NOTE, "unsigned"),
			slot(125, SlotKind.OUTPUT, "signed")), 0)),
	PACKAGE_DEPOT("package_depot", NETWORKED | COMPARATOR, MachineBlock::new, PackageDepotBlockEntity::new,
		new MachineLayout(List.of(
			slot(53, SlotKind.PACKAGE, "package"),
			slot(107, SlotKind.POSTAL_NOTE, "postal_note")), PackageDepotBlockEntity.STATUS_COUNT)),
	PO_BOX("po_box", NETWORKED | COMPARATOR, MachineBlock::new, PoBoxBlockEntity::new,
		new MachineLayout(List.of(
			slot(17, SlotKind.ANY_NOTE, "address"),
			slot(71, SlotKind.OUTPUT, null),
			slot(89, SlotKind.OUTPUT, null),
			slot(107, SlotKind.OUTPUT, "mail"),
			slot(125, SlotKind.OUTPUT, null),
			slot(143, SlotKind.OUTPUT, null)), 0)),
	VOICE_RECORDER("voice_recorder", LOCAL, MachineBlock::new, VoiceRecorderBlockEntity::new,
		new MachineLayout(List.of(
			slot(53, SlotKind.PAPER, "paper"),
			slot(107, SlotKind.OUTPUT, "subtitle")), VoiceRecorderBlockEntity.STATUS_COUNT)),
	SPEAKER("speaker", NETWORKED, MachineBlock::new, SpeakerBlockEntity::new,
		new MachineLayout(List.of(
			slot(53, SlotKind.ANY_NOTE, "address"),
			slot(107, SlotKind.SUBTITLE, "subtitle")), 0)),
	BULLETIN_BOARD("bulletin_board", NETWORKED, MachineBlock::new, BulletinBoardBlockEntity::new,
		new MachineLayout(List.of(slot(80, SlotKind.ANY_NOTE, "address")), 0)),
	FAX_MACHINE("fax_machine", NETWORKED, MachineBlock::new, FaxMachineBlockEntity::new,
		new MachineLayout(List.of(
			slot(17, SlotKind.ANY_NOTE, "address"),
			slot(53, SlotKind.DOCUMENT, "original"),
			slot(89, SlotKind.PLAIN_PAPER, "paper"),
			slot(125, SlotKind.OUTPUT, "printed"),
			slot(143, SlotKind.OUTPUT, null)), FaxMachineBlockEntity.STATUS_COUNT)),
	WRITING_STATION("writing_station", NETWORKED, WritingStationBlock::new, WritingStationBlockEntity::new,
		new MachineLayout(List.of(
			slot(17, SlotKind.ANY_NOTE, "address"),
			slot(53, SlotKind.BOOK, null),
			slot(71, SlotKind.INK_SAC, "ingredients"),
			slot(89, SlotKind.FEATHER, null),
			slot(125, SlotKind.WRITABLE_BOOK, "writing")), 0)),
	DUPLICATOR("duplicator", LOCAL, MachineBlock::new, DuplicatorBlockEntity::new,
		new MachineLayout(List.of(
			slot(35, SlotKind.DUPLICATE_ORIGINAL, "original"),
			slot(80, SlotKind.DUPLICATE_BLANK, "blank"),
			slot(125, SlotKind.OUTPUT, "copies")), 0));

	/** Flags per machine. In a nested class because enum constants can't use the enum's own static fields. */
	static final class Flags {
		static final int LOCAL = 0;
		/** Talks to MQTT: its side lights blink while the connection is down. */
		static final int NETWORKED = 1;
		/** Has a comparator output, see {@link MachineBlockEntity#comparatorSignal()}. */
		static final int COMPARATOR = 2;
	}

	private final String id;
	private final int flags;
	private final BiFunction<BlockBehaviour.Properties, Machine, ? extends MachineBlock> blockFactory;
	private final BiFunction<BlockPos, BlockState, ? extends MachineBlockEntity> blockEntityFactory;
	private final MachineLayout layout;

	private MachineBlock block;
	private BlockEntityType<MachineBlockEntity> blockEntityType;
	private MenuType<MachineMenu> menuType;

	Machine(String id, int flags, BiFunction<BlockBehaviour.Properties, Machine, ? extends MachineBlock> blockFactory,
			BiFunction<BlockPos, BlockState, ? extends MachineBlockEntity> blockEntityFactory, MachineLayout layout) {
		this.id = id;
		this.flags = flags;
		this.blockFactory = blockFactory;
		this.blockEntityFactory = blockEntityFactory;
		this.layout = layout;
	}

	public String id() { return id; }
	public boolean networked() { return (flags & Flags.NETWORKED) != 0; }
	public boolean hasComparatorOutput() { return (flags & Flags.COMPARATOR) != 0; }
	public MachineLayout layout() { return layout; }
	public MachineBlock block() { return block; }
	public BlockEntityType<MachineBlockEntity> blockEntityType() { return blockEntityType; }
	public MenuType<MachineMenu> menuType() { return menuType; }

	public MachineBlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return blockEntityFactory.apply(pos, state);
	}

	public static void registerAll() {
		for (Machine machine : values()) machine.register();
	}

	private void register() {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, MineQrafTT.id(id));
		block = blockFactory.apply(BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL)
			.strength(3.5F)
			.sound(BlockSoundSets.METAL)
			.requiresCorrectToolForDrops()
			.setId(blockKey), this);
		Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, MineQrafTT.id(id));
		Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey)));

		blockEntityType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MineQrafTT.id(id),
			new BlockEntityType<>(this::createBlockEntity, Set.of(block)));

		menuType = Registry.register(BuiltInRegistries.MENU, MineQrafTT.id(id), new MenuType<>(
			(containerId, inventory) -> new MachineMenu(this, containerId, inventory, new SimpleContainer(layout.size()), new SimpleContainerData(1)),
			FeatureFlags.VANILLA_SET));
	}
}
