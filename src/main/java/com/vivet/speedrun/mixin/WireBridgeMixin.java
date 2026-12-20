package com.vivet.speedrun.mixin;

import com.vivet.speedrun.GameVersion;
import com.vivet.speedrun.client.BridgedConnection;
import com.vivet.speedrun.client.HostedConnect;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundSetGameRulePacket;
import net.minecraft.network.protocol.handshake.ClientIntent;
import io.netty.channel.ChannelFutureListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class WireBridgeMixin implements BridgedConnection {
    @Unique
    private boolean vivet$bridged;

    @ModifyArg(method = "lambda$initiateServerboundConnection$0", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/handshake/ClientIntentionPacket;<init>(ILjava/lang/String;ILnet/minecraft/network/protocol/handshake/ClientIntent;)V"),
            index = 0)
    private int vivet$protocol(int protocol, String host, int port, ClientIntent intent) {
        if (!GameVersion.bridged() || !HostedConnect.isRaceAddress(host, port)) return protocol;
        this.vivet$bridged = true;
        return GameVersion.BUILT_PROTOCOL;
    }

    @Override
    public boolean vivet$saidBuilt() {
        return this.vivet$bridged;
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V",
            at = @At("HEAD"), cancellable = true)
    private void vivet$holdGameRules(Packet<?> packet, ChannelFutureListener listener, boolean flush,
                                     CallbackInfo callback) {
        if (this.vivet$bridged && packet instanceof ServerboundSetGameRulePacket) callback.cancel();
    }
}
