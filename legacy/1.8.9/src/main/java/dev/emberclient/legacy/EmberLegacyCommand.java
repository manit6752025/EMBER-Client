package dev.emberclient.legacy;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.client.Minecraft;

public final class EmberLegacyCommand extends CommandBase {
    @Override
    public String getCommandName() {
        return "ember";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/ember <gui|fps|coords|direction>";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0 || "gui".equalsIgnoreCase(args[0])) {
            Minecraft.getMinecraft().displayGuiScreen(new EmberLegacyGui());
            return;
        }
        if ("fps".equalsIgnoreCase(args[0])) {
            EmberLegacy189.fpsEnabled = !EmberLegacy189.fpsEnabled;
            EmberLegacy189.persistSettings();
            notifyOperators(sender, this, "EMBER FPS HUD: %s", EmberLegacy189.fpsEnabled ? "ON" : "OFF");
            return;
        }
        if ("coords".equalsIgnoreCase(args[0])) {
            EmberLegacy189.coordinatesEnabled = !EmberLegacy189.coordinatesEnabled;
            EmberLegacy189.persistSettings();
            notifyOperators(sender, this, "EMBER coordinate HUD: %s", EmberLegacy189.coordinatesEnabled ? "ON" : "OFF");
            return;
        }
        if ("direction".equalsIgnoreCase(args[0])) {
            EmberLegacy189.directionEnabled = !EmberLegacy189.directionEnabled;
            EmberLegacy189.persistSettings();
            notifyOperators(sender, this, "EMBER direction HUD: %s", EmberLegacy189.directionEnabled ? "ON" : "OFF");
            return;
        }
        throw new WrongUsageException(getCommandUsage(sender));
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }
}


// Lab-test anchors:
// worldInfoEnabled
// getDimensionName()
// getBiomeGenForCoords
// World Info:
// Keyboard.KEY_F5
