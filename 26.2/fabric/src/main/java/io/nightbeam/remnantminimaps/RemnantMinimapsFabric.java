package io.nightbeam.remnantminimaps;

import io.nightbeam.remnantminimaps.client.command.RemnantCommands;
import io.nightbeam.remnantminimaps.client.Keys;
import io.nightbeam.remnantminimaps.client.MapTeleportClient;
import io.nightbeam.remnantminimaps.client.RemnantClient;
import io.nightbeam.remnantminimaps.client.WorldInfoClient;
import io.nightbeam.remnantminimaps.client.share.SharedMarkers;
import io.nightbeam.remnantminimaps.network.MapTeleportPayloads;
import io.nightbeam.remnantminimaps.network.WorldInfo;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;

public class RemnantMinimapsFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        RemnantClient.init();
        for (KeyMapping key : Keys.ALL) {
            KeyMappingHelper.registerKeyMapping(key);
        }
        ClientTickEvents.END_CLIENT_TICK.register(RemnantClient::onClientTick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> RemnantCommands.register(dispatcher));
        ClientChunkEvents.CHUNK_LOAD.register(RemnantClient::onChunkLoaded);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RemnantClient.onDisconnect());
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, RemnantMinimaps.id("minimap"), RemnantClient::renderHud);
        LevelRenderEvents.COLLECT_SUBMITS.register(context ->
                RemnantClient.submitWorld(context.poseStack(), context.submitNodeCollector(), context.levelState()));

        ClientPlayNetworking.registerGlobalReceiver(MapTeleportPayloads.Access.TYPE,
                (payload, context) -> context.client().execute(() -> MapTeleportClient.onAccess(payload.allowed())));
        ClientPlayNetworking.registerGlobalReceiver(WorldInfo.TYPE,
                (payload, context) -> context.client().execute(() -> WorldInfoClient.onInfo(payload)));
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, chatType, time) -> SharedMarkers.onChat(message));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                SharedMarkers.onChat(message);
            }
        });
        MapTeleportClient.init(new MapTeleportClient.Hooks() {
            @Override
            public boolean serverSupports() {
                return ClientPlayNetworking.canSend(MapTeleportPayloads.Request.TYPE);
            }

            @Override
            public void send(MapTeleportPayloads.Request request) {
                ClientPlayNetworking.send(request);
            }
        });
    }
}
