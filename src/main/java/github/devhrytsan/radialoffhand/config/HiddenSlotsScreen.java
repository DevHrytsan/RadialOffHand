package github.devhrytsan.radialoffhand.config;

import github.devhrytsan.radialoffhand.compatibility.GuiGraphicsLayer;
import github.devhrytsan.radialoffhand.utils.ClientPlayerUtils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

//? if >= 26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///? } else {
import net.minecraft.client.gui.GuiGraphics;
//? }

//? if >=1.21.10 {
import net.minecraft.client.input.MouseButtonEvent;
//? }

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

// Lets the player pick inventory slots that never show in the radial menu, on a grid laid out like the inventory.
// In a world it shows the player's real items; from the main menu it shows random items as an example.
public class HiddenSlotsScreen extends Screen {

	private static final int CELL_SIZE = 20;
	private static final int COLUMNS = 9;
	private static final int MAIN_ROWS = 3;
	private static final int HOTBAR_START = 0;
	private static final int MAIN_START = 9;
	private static final int SLOT_COUNT = 36;
	private static final int LABEL_HEIGHT = 12;
	private static final int SECTION_GAP = 6;
	private static final float RANDOM_EMPTY_CHANCE = 0.3f;

	private static final int NORMAL_FILL_COLOR = 0x66000000;
	private static final int NORMAL_BORDER_COLOR = 0xFF555555;
	private static final int HIDDEN_FILL_COLOR = 0x66CC3232;
	private static final int HIDDEN_BORDER_COLOR = 0xFFBF3F3F;
	private static final int HOVERED_BORDER_COLOR = 0xFFFFFFFF;
	private static final int TEXT_COLOR = 0xFFFFFFFF;
	private static final int HINT_COLOR = 0xFFA0A0A0;

	private final Screen parent;
	private final GuiGraphicsLayer guiContextLayer = new GuiGraphicsLayer();

	// Example items for the main menu, where there is no player inventory to show
	private final ItemStack[] previewItems = new ItemStack[SLOT_COUNT];

	private int gridLeft = 0;
	private int mainLabelY = 0;
	private int mainTop = 0;
	private int hotbarLabelY = 0;
	private int hotbarTop = 0;
	private int hoveredSlot = -1;

	// Drag painting: pressing on a slot flips it, and moving with the button held gives every slot passed the same state
	private boolean isPainting = false;
	private boolean paintHidden = false;
	private double lastPaintX = 0;
	private double lastPaintY = 0;

	public HiddenSlotsScreen(Screen parent) {
		super(Component.translatable("config.radialoffhand.hiddenSlots.title"));
		this.parent = parent;
		fillPreviewItems();
	}

	private void fillPreviewItems() {
		List<Item> items = new ArrayList<>();
		for (Item item : BuiltInRegistries.ITEM) {
			if (item != Items.AIR) items.add(item);
		}

		Random random = new Random();
		for (int i = 0; i < SLOT_COUNT; i++) {
			if (items.isEmpty() || random.nextFloat() < RANDOM_EMPTY_CHANCE) {
				previewItems[i] = ItemStack.EMPTY;
				continue;
			}

			ItemStack stack = new ItemStack(items.get(random.nextInt(items.size())));
			stack.setCount(1 + random.nextInt(stack.getMaxStackSize()));
			previewItems[i] = stack;
		}
	}

	@Override
	protected void init() {
		int gridHeight = LABEL_HEIGHT + MAIN_ROWS * CELL_SIZE + SECTION_GAP + LABEL_HEIGHT + CELL_SIZE;
		int gridTop = Math.max(24, (this.height - gridHeight) / 2 - 10);

		gridLeft = (this.width - COLUMNS * CELL_SIZE) / 2;
		mainLabelY = gridTop;
		mainTop = mainLabelY + LABEL_HEIGHT;
		hotbarLabelY = mainTop + MAIN_ROWS * CELL_SIZE + SECTION_GAP;
		hotbarTop = hotbarLabelY + LABEL_HEIGHT;

		int buttonsY = this.height - 26;
		int buttonsLeft = this.width / 2 - 102;

		addRenderableWidget(Button.builder(Component.translatable("config.radialoffhand.hiddenSlots.showAll"), button -> {
			isPainting = false;
			FileConfigHandler.CONFIG_INSTANCE.getHiddenSlots().clear();
			FileConfigHandler.saveConfig();
		}).bounds(buttonsLeft, buttonsY, 100, 20).build());

		addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
				.bounds(buttonsLeft + 104, buttonsY, 100, 20).build());
	}

	private int getInfoLineY() {
		return this.height - 26 - 14;
	}

	private ItemStack getSlotItem(int slot) {
		Player player = Minecraft.getInstance().player;
		if (player != null) return player.getInventory().getItem(slot);
		return previewItems[slot];
	}

	private static boolean isHidden(int slot) {
		return FileConfigHandler.CONFIG_INSTANCE.getHiddenSlots().contains(slot);
	}

	// Sets one slot without saving; setting the state it already has does nothing
	private static void setHidden(int slot, boolean hidden) {
		List<Integer> hiddenSlots = FileConfigHandler.CONFIG_INSTANCE.getHiddenSlots();
		if (hidden == hiddenSlots.contains(slot)) return;

		if (hidden) {
			hiddenSlots.add(slot);
			Collections.sort(hiddenSlots);
		} else {
			hiddenSlots.remove(Integer.valueOf(slot));
		}
	}

	private void startPainting(int slot, double mouseX, double mouseY) {
		isPainting = true;
		paintHidden = !isHidden(slot);
		lastPaintX = mouseX;
		lastPaintY = mouseY;
		setHidden(slot, paintHidden);
	}

	// Walks from the last mouse position to the new one in small steps, so a fast move does not skip slots
	private void paintTo(double mouseX, double mouseY) {
		if (!isPainting) return;

		double dx = mouseX - lastPaintX;
		double dy = mouseY - lastPaintY;
		int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / (CELL_SIZE / 4.0)));

		for (int step = 1; step <= steps; step++) {
			int slot = getSlotAt(lastPaintX + dx * step / steps, lastPaintY + dy * step / steps);
			if (slot != -1) setHidden(slot, paintHidden);
		}

		lastPaintX = mouseX;
		lastPaintY = mouseY;
	}

	// Saves once per drag instead of once per slot
	private void stopPainting() {
		if (!isPainting) return;
		isPainting = false;
		FileConfigHandler.saveConfig();
	}

	// Screen position of a slot: main inventory rows on top, hotbar row below, like the vanilla inventory
	private int getSlotX(int slot) {
		return gridLeft + (slot % COLUMNS) * CELL_SIZE;
	}

	private int getSlotY(int slot) {
		if (slot < MAIN_START) return hotbarTop;
		return mainTop + ((slot - MAIN_START) / COLUMNS) * CELL_SIZE;
	}

	private int getSlotAt(double mouseX, double mouseY) {
		if (mouseX < gridLeft || mouseX >= gridLeft + COLUMNS * CELL_SIZE) return -1;
		int column = (int) ((mouseX - gridLeft) / CELL_SIZE);

		if (mouseY >= mainTop && mouseY < mainTop + MAIN_ROWS * CELL_SIZE) {
			return MAIN_START + (int) ((mouseY - mainTop) / CELL_SIZE) * COLUMNS + column;
		}
		if (mouseY >= hotbarTop && mouseY < hotbarTop + CELL_SIZE) {
			return HOTBAR_START + column;
		}
		return -1;
	}

	@Override
	public void onClose() {
		stopPainting();
		ClientPlayerUtils.setScreen(Minecraft.getInstance(), parent);
	}

	//? if >= 26.1 {
	/*@Override
	public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
		super.extractRenderState(context, mouseX, mouseY, delta);

		guiContextLayer.setContext(context);
		handleRender(guiContextLayer, mouseX, mouseY);
	}
	*///? } else {
	@Override
	public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
		//? if <1.20.2 {
		/*this.renderBackground(context);
		*///? }
		super.render(context, mouseX, mouseY, delta);

		guiContextLayer.setContext(context);
		handleRender(guiContextLayer, mouseX, mouseY);
	}
	//? }

	private void handleRender(GuiGraphicsLayer context, int mouseX, int mouseY) {
		Font font = Minecraft.getInstance().font;

		context.drawString(font, this.title, (this.width - font.width(this.title)) / 2, 8, TEXT_COLOR, true);

		context.drawString(font, Component.translatable("config.radialoffhand.hiddenSlots.inventory"), gridLeft, mainLabelY + 2, HINT_COLOR, true);
		context.drawString(font, Component.translatable("config.radialoffhand.hiddenSlots.hotbar"), gridLeft, hotbarLabelY + 2, HINT_COLOR, true);

		if (Minecraft.getInstance().player == null) {
			Component preview = Component.translatable("config.radialoffhand.hiddenSlots.preview");
			context.drawString(font, preview, (this.width - font.width(preview)) / 2, 20, HINT_COLOR, true);
		}

		// The release can be missed (e.g. the button was let go outside the window), so end the drag here too
		if (isPainting && !Minecraft.getInstance().mouseHandler.isLeftPressed()) {
			stopPainting();
		}

		hoveredSlot = getSlotAt(mouseX, mouseY);

		for (int slot = 0; slot < SLOT_COUNT; slot++) {
			int x = getSlotX(slot);
			int y = getSlotY(slot);
			boolean hidden = isHidden(slot);
			int borderColor = slot == hoveredSlot ? HOVERED_BORDER_COLOR : hidden ? HIDDEN_BORDER_COLOR : NORMAL_BORDER_COLOR;

			context.fill(x + 1, y + 1, x + CELL_SIZE - 1, y + CELL_SIZE - 1, hidden ? HIDDEN_FILL_COLOR : NORMAL_FILL_COLOR);
			renderFrame(context, x, y, x + CELL_SIZE, y + CELL_SIZE, borderColor);

			ItemStack stack = getSlotItem(slot);
			if (!stack.isEmpty()) {
				context.renderItem(stack, x + 2, y + 2);
				context.renderItemDecoration(font, stack, x + 2, y + 2);
			}
		}

		renderInfoLine(context, font);
	}

	// Shows the hovered slot's state, or how to use the screen when nothing is hovered
	private void renderInfoLine(GuiGraphicsLayer context, Font font) {
		Component line;
		int color;

		if (hoveredSlot != -1) {
			String section = hoveredSlot < MAIN_START ? "hotbar" : "inventory";
			int number = hoveredSlot < MAIN_START ? hoveredSlot + 1 : hoveredSlot - MAIN_START + 1;
			String state = isHidden(hoveredSlot) ? "hidden" : "shown";

			line = Component.translatable("config.radialoffhand.hiddenSlots.status." + section + "." + state, number);
			color = TEXT_COLOR;
		} else {
			line = Component.translatable("config.radialoffhand.hiddenSlots.hint");
			color = HINT_COLOR;
		}

		context.drawString(font, line, (this.width - font.width(line)) / 2, getInfoLineY(), color, true);
	}

	private static void renderFrame(GuiGraphicsLayer context, int minX, int minY, int maxX, int maxY, int color) {
		context.fill(minX, minY, maxX, minY + 1, color);
		context.fill(minX, maxY - 1, maxX, maxY, color);
		context.fill(minX, minY + 1, minX + 1, maxY - 1, color);
		context.fill(maxX - 1, minY + 1, maxX, maxY - 1, color);
	}

	// A press outside the grid starts no drag, so dragging in from a button changes nothing
	private boolean handleGridClick(double mouseX, double mouseY, int button) {
		if (button != 0) return false;

		int slot = getSlotAt(mouseX, mouseY);
		if (slot == -1) return false;

		startPainting(slot, mouseX, mouseY);
		return true;
	}

	private boolean handleGridDrag(double mouseX, double mouseY, int button) {
		if (button != 0 || !isPainting) return false;
		paintTo(mouseX, mouseY);
		return true;
	}

	private boolean handleGridRelease(double mouseX, double mouseY, int button) {
		if (button != 0 || !isPainting) return false;
		paintTo(mouseX, mouseY);
		stopPainting();
		return true;
	}

	//? if >=1.21.10 {
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (handleGridClick(event.x(), event.y(), event.button())) return true;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (handleGridDrag(event.x(), event.y(), event.button())) return true;
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (handleGridRelease(event.x(), event.y(), event.button())) return true;
		return super.mouseReleased(event);
	}
	//? } else {
	/*@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (handleGridClick(mouseX, mouseY, button)) return true;
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (handleGridDrag(mouseX, mouseY, button)) return true;
		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (handleGridRelease(mouseX, mouseY, button)) return true;
		return super.mouseReleased(mouseX, mouseY, button);
	}
	*///? }
}
