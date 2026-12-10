package io.github.krxwallo.cheatmode.hooks

import io.github.krxwallo.cheatmode.*
import io.github.krxwallo.cheatmode.extensions.addDrawableChild
import io.github.krxwallo.cheatmode.mixins.HandledScreenAccessor
import io.github.krxwallo.cheatmode.widget.ItemButton
import net.minecraft.client.gui.Gui
import net.minecraft.client.gui.components.events.GuiEventListener
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.world.level.GameType

object ScreenHooks {
    // Minecraft 26.2 moved the active screen from Minecraft to Gui.
    private val guiScreenGetter = Gui::class.java.methods.firstOrNull { it.name == "screen" && it.parameterCount == 0 }
    private val guiScreenSetter = guiScreenGetter?.let { Gui::class.java.getMethod("setScreen", Screen::class.java) }

    private fun currentScreen(): Screen? =
        if (guiScreenGetter == null) mc.screen else guiScreenGetter.invoke(mc.gui) as Screen?

    private fun setScreen(screen: Screen) {
        if (guiScreenSetter == null) mc.setScreen(screen) else guiScreenSetter.invoke(mc.gui, screen)
    }

    fun onScreenInit(screen: Screen) {
        if (screen is InventoryScreen) {
            if (ConfigManager.client.instantCreativeInventory) creative()
            else {
                val handledScreen = screen as HandledScreenAccessor
                val button = ItemButton(handledScreen.leftPos + 77, handledScreen.topPos + 30) {
                    creative()
                }
                screen.addDrawableChild(button)
                // The overlay needs to receive clicks before the inventory widgets beneath it.
                @Suppress("UNCHECKED_CAST")
                val children = screen.children() as MutableList<GuiEventListener>
                children.remove(button)
                children.addFirst(button)
            }
        }
    }

    fun onCreativeScreenRemoved() {
        if (Manager.screenOpen) {
            restorePreviousGameMode()
        }
    }

    fun onLocalGameModeChange(mode: GameType) {
        if (!mode.isCreative || !Manager.temporaryCreative || !Manager.pendingCreativeScreen) return
        Manager.pendingCreativeScreen = false

        val player = mc.player
        if (player == null || currentScreen() !is InventoryScreen) {
            restorePreviousGameMode()
            return
        }

        Manager.screenOpen = true
        setScreen(CreativeModeInventoryScreen(
            player,
            player.connection.enabledFeatures(),
            mc.options.operatorItemsTab().get()
        ))
    }

    fun restorePreviousGameMode() {
        if (!Manager.temporaryCreative) return

        if (isSingleplayer) {
            val player = serverPlayer ?: return
            player.setGameMode(Manager.previousGameMode)
        } else {
            val player = mc.player ?: return
            player.connection.sendCommand("gamemode ${Manager.previousGameMode.name.lowercase()}")
        }

        Manager.temporaryCreative = false
        Manager.pendingCreativeScreen = false
        Manager.screenOpen = false
    }

    private fun creative() {
        val currentMode = mc.gameMode?.playerMode ?: return
        if (currentMode.isCreative) return

        Manager.previousGameMode = currentMode
        Manager.pendingCreativeScreen = currentScreen() is InventoryScreen
        Manager.temporaryCreative = true

        if (isSingleplayer) {
            val player = serverPlayer
            if (player == null) {
                Manager.temporaryCreative = false
                Manager.pendingCreativeScreen = false
                return
            }
            player.setGameMode(GameType.CREATIVE)
        }
        else mc.player?.connection?.sendCommand("gamemode creative")
    }
}
