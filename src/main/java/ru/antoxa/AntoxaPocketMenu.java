package ru.antoxa;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

public class AntoxaPocketMenu extends AbstractContainerMenu {

    public static final EquipmentSlot[] EQUIPMENT = {
        EquipmentSlot.HEAD,
        EquipmentSlot.CHEST,
        EquipmentSlot.LEGS,
        EquipmentSlot.FEET, EquipmentSlot.MAINHAND
    };

    private final AntoxaEntity antoxa;

    public AntoxaPocketMenu(int id, Inventory inventory, AntoxaEntity antoxa) {
        super(AntoxaMenus.POCKETS.get(), id);
        this.antoxa = antoxa;

        if (antoxa == null) return;

        Container equipment = new EquipmentContainer(antoxa);

        // Five equipment slots, followed by Antoxa's ten storage slots.
        for (int i = 0; i < EQUIPMENT.length; i++) {
            addSlot(new ArmorSlot(equipment, i, i == 4 ? 80 : 8, i == 4 ? 70 : 20 + i * 18));
        }

        for (int i = 0; i < 10; i++) {
            addSlot(new Slot(antoxa.getPockets(), i,
                80 + (i % 5) * 18, 20 + (i / 5) * 18));
        }

        // Player inventory (three rows) and hotbar.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9,
                    8 + col * 18, 106 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 164));
        }
    }

    public AntoxaPocketMenu(int id, Inventory inventory, int entityId) {
        this(id, inventory, findEntity(inventory, entityId));
    }

    private static AntoxaEntity findEntity(Inventory inventory, int entityId) {
        return inventory.player.level().getEntity(entityId) instanceof AntoxaEntity entity
            ? entity : null;
    }

    @Override
    public boolean stillValid(Player player) {
        return antoxa != null && antoxa.canUseCommands(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (antoxa == null || index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }

        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack source = slot.getItem();
        ItemStack original = source.copy();
        final int equipmentAndPockets = EQUIPMENT.length + 10;
        final int playerEnd = slots.size();

        if (index < equipmentAndPockets) {
            if (!moveItemStackTo(source, equipmentAndPockets, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            boolean moved = false;
            if (source.getItem() instanceof ArmorItem armor) {
                int armorIndex = equipmentIndex(armor);
                if (armorIndex >= 0 && !slots.get(armorIndex).hasItem()) {
                    moved = moveItemStackTo(source, armorIndex, armorIndex + 1, false);
                }
            }
            if (!moved && isWeapon(source) && !slots.get(4).hasItem()) {
                moved = moveItemStackTo(source, 4, 5, false);
            }
            if (!moved) {
                moved = moveItemStackTo(source, EQUIPMENT.length, equipmentAndPockets, false);
            }
            if (!moved) return ItemStack.EMPTY;
        }

        if (source.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (source.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, source);
        return original;
    }

    static boolean isWeapon(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem) return false;
        return stack.is(net.minecraft.tags.ItemTags.SWORDS) || stack.is(net.minecraft.tags.ItemTags.AXES)
            || stack.is(WEAPONS) || stack.getAttributeModifiers(EquipmentSlot.MAINHAND)
                .get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                .stream().anyMatch(mod -> mod.getAmount() > 0);
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> WEAPONS =
        net.minecraft.tags.ItemTags.create(new net.minecraft.resources.ResourceLocation("antoxa", "melee_weapons"));

    private static int equipmentIndex(ArmorItem armor) {
        for (int i = 0; i < EQUIPMENT.length; i++) {
            if (armor.getEquipmentSlot() == EQUIPMENT[i]) return i;
        }
        return -1;
    }

    private static final class ArmorSlot extends Slot {
        private final int equipmentIndex;

        private ArmorSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.equipmentIndex = index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (equipmentIndex == 4) return isWeapon(stack);
            return stack.getItem() instanceof ArmorItem armor
                && armor.getEquipmentSlot() == EQUIPMENT[equipmentIndex];
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    /** A five-slot container backed directly by the entity's normal armor slots. */
    private static final class EquipmentContainer implements Container {
        private final AntoxaEntity entity;

        private EquipmentContainer(AntoxaEntity entity) {
            this.entity = entity;
        }

        @Override public int getContainerSize() { return EQUIPMENT.length; }

        @Override
        public boolean isEmpty() {
            for (EquipmentSlot slot : EQUIPMENT) {
                if (!entity.getItemBySlot(slot).isEmpty()) return false;
            }
            return true;
        }

        @Override
        public ItemStack getItem(int index) {
            return valid(index) ? entity.getItemBySlot(EQUIPMENT[index]) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int index, int count) {
            if (!valid(index) || count <= 0) return ItemStack.EMPTY;
            ItemStack current = getItem(index);
            if (current.isEmpty()) return ItemStack.EMPTY;
            ItemStack result;
            if (current.getCount() <= count) {
                result = current;
                setItem(index, ItemStack.EMPTY);
            } else {
                result = current.split(count);
                setChanged();
            }
            return result;
        }

        @Override
        public ItemStack removeItemNoUpdate(int index) {
            if (!valid(index)) return ItemStack.EMPTY;
            ItemStack result = getItem(index);
            entity.setItemSlot(EQUIPMENT[index], ItemStack.EMPTY);
            return result;
        }

        @Override
        public void setItem(int index, ItemStack stack) {
            if (valid(index)) {
                entity.setItemSlot(EQUIPMENT[index], stack);
                setChanged();
            }
        }

        @Override public int getMaxStackSize() { return 1; }
        @Override
        public void setChanged() {
            // Equipment is stored on the entity, not in a BlockEntity container.
            // Re-apply the current stacks through the entity API so Forge can
            // detect and synchronize equipment changes.
            for (EquipmentSlot slot : EQUIPMENT) {
                entity.setItemSlot(slot, entity.getItemBySlot(slot));
            }
        }
        @Override public boolean stillValid(Player player) { return entity.canUseCommands(player); }
        @Override public void startOpen(Player player) {}
        @Override public void stopOpen(Player player) {}

        @Override
        public boolean canPlaceItem(int index, ItemStack stack) {
            if (index == 4) return isWeapon(stack);
            return valid(index) && stack.getItem() instanceof ArmorItem armor
                && armor.getEquipmentSlot() == EQUIPMENT[index];
        }

        @Override
        public void clearContent() {
            for (EquipmentSlot slot : EQUIPMENT) {
                entity.setItemSlot(slot, ItemStack.EMPTY);
            }
            setChanged();
        }

        private boolean valid(int index) {
            return index >= 0 && index < EQUIPMENT.length;
        }
    }
}
