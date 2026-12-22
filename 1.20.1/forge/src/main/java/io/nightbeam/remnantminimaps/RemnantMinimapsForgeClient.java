package io.nightbeam.remnantminimaps;

import io.nightbeam.remnantminimaps.client.command.RemnantCommands;
import io.nightbeam.remnantminimaps.client.Keys;
import io.nightbeam.remnantminimaps.client.MapTeleportClient;
import io.nightbeam.remnantminimaps.client.RemnantClient;
import io.nightbeam.remnantminimaps.client.screen.SettingsScreen;
import io.nightbeam.remnantminimaps.client.share.SharedMarkers;
import io.nightbeam.remnantminimaps.network.MapTeleportPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;

/** Client-side wiring for Forge: key mappings, the HUD overlay, ticking, chunk loads and world rendering. */
final class RemnantMinimapsForgeClient {
    private RemnantMinimapsForgeClient() {}

    static void init(IEventBus modBus) {
        RemnantClient.init();
        modBus.addListener(EventPriority.NORMAL, false, RegisterKeyMappingsEvent.class,
                event -> Keys.ALL.forEach(event::register));
        modBus.addListener(EventPriority.NORMAL, false, RegisterGuiOverlaysEvent.class, event ->
                event.registerBelow(VanillaGuiOverlay.CHAT_PANEL.id(), "minimap",
                        (gui, graphics, partialTick, width, height) -> RemnantClient.renderHud(graphics, partialTick)));
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));
        MapTeleportClient.init(new MapTeleportClient.Hooks() {
            @Override
            public boolean serverSupports() {
                ClientPacketListener connection = Minecraft.getInstance().getConnection();
                return connection != null && RemnantMinimapsForgeCommon.CHANNEL.isRemotePresent(connection.getConnection());
            }

            @Override
            public void send(MapTeleportPayloads.Request request) {
                RemnantMinimapsForgeCommon.CHANNEL.sendToServer(request);
            }
        });

        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, TickEvent.ClientTickEvent.class, event -> {
            if (event.phase == TickEvent.Phase.END) {
                RemnantClient.onClientTick(Minecraft.getInstance());
            }
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ChunkEvent.Load.class, event -> {
            if (event.getLevel() instanceof ClientLevel level && event.getChunk() instanceof LevelChunk chunk) {
                RemnantClient.onChunkLoaded(level, chunk);
            }
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientPlayerNetworkEvent.LoggingOut.class,
                event -> RemnantClient.onDisconnect());
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientChatReceivedEvent.class, event -> {
            if (!(event instanceof ClientChatReceivedEvent.System system && system.isOverlay())) {
                SharedMarkers.onChat(event.getMessage());
            }
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ScreenEvent.MouseButtonPressed.Pre.class, event -> {
            if (event.getButton() == 0 && event.getScreen() instanceof ChatScreen
                    && clickedOffer(event.getMouseX(), event.getMouseY())) {
                event.setCanceled(true);
            }
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderLevelStageEvent.class, event -> {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
                RemnantClient.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                        event.getCamera(), event.getPartialTick());
            }
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RegisterClientCommandsEvent.class,
                event -> RemnantCommands.register(event.getDispatcher()));
    }

    /**
     * Runs a click on the offer to add a shared marker. Forge 1.20.1 only runs client commands that are
     * typed, not ones that are clicked: those would go to the server, which does not know them.
     */
    private static boolean clickedOffer(double mouseX, double mouseY) {
        Style style = Minecraft.getInstance().gui.getChat().getClickedComponentStyleAt(mouseX, mouseY);
        ClickEvent click = style == null ? null : style.getClickEvent();
        String prefix = "/" + RemnantCommands.ROOT + " " + RemnantCommands.ACCEPT + " ";
        if (click == null || click.getAction() != ClickEvent.Action.RUN_COMMAND || !click.getValue().startsWith(prefix)) {
            return false;
        }
        try {
            RemnantCommands.reply(SharedMarkers.accept(Integer.parseInt(click.getValue().substring(prefix.length()))));
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
