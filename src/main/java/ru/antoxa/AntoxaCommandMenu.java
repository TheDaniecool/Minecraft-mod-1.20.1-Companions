package ru.antoxa;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

public class AntoxaCommandMenu extends AbstractContainerMenu {

    private final AntoxaEntity antoxa;

    public AntoxaCommandMenu(int id, Inventory inventory, AntoxaEntity antoxa) {
        super(AntoxaMenus.COMMANDS.get(), id);
        this.antoxa = antoxa;
    }

    public AntoxaCommandMenu(int id, Inventory inventory, int entityId) {
        this(id, inventory, findEntity(inventory, entityId));
    }

    private static AntoxaEntity findEntity(Inventory inventory, int entityId) {
        return inventory.player.level().getEntity(entityId) instanceof AntoxaEntity entity
            ? entity : null;
    }

    boolean available(int id) {
        return antoxa != null && (id == 4 || !antoxa.isEatingFood() && (id != 3 || !antoxa.isHighFive()));
    }

    boolean selected(int id) {
        return switch (id) {
            case 0 -> !isSitting() && antoxa != null && !antoxa.isHighFive();
            case 1 -> isSitting();
            case 2 -> !isRelaxed();
            case 3 -> antoxa != null && antoxa.isHighFive();
            default -> false;
        };
    }

    public boolean isSitting() {
        return antoxa != null && antoxa.isSittingDown();
    }

    public boolean isRelaxed() {
        return antoxa != null && antoxa.isRelaxed();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (antoxa == null || id < 0 || id > 4 || !available(id) || !antoxa.canUseCommands(player)) {
            return false;
        }
        antoxa.executeCommand(player, id);
        return true;
    }

    @Override
    public net.minecraft.world.item.ItemStack quickMoveStack(Player player, int index) {
        // This menu has no inventory slots, so there is nothing to shift-click.
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return antoxa != null && antoxa.canUseCommands(player);
    }
}
