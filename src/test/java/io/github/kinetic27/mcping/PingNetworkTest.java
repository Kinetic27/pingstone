package io.github.kinetic27.mcping;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PingNetworkTest {
    private static final Identifier DIMENSION = Identifier.fromNamespaceAndPath("example", "caves/deep");
    private static final Identifier ENTITY_TYPE = Identifier.fromNamespaceAndPath("example", "cave_beetle");
    private static final UUID ENTITY_UUID = new UUID(12345L, -98765L);
    private final FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

    @AfterEach
    void releaseBuffer() {
        buffer.release();
    }

    @Test
    void rulesQueryAndBoundaryUpdatesRoundTripAsDistinctRequests() {
        var query = new PingRules.Request(Optional.empty());
        query.encode(buffer);
        assertEquals(1, buffer.readableBytes());
        assertEquals(0, buffer.getByte(buffer.readerIndex()));
        assertEquals(query, PingRules.Request.decode(buffer));
        assertEquals(0, buffer.readableBytes());

        PingRules[] updates = {
            new PingRules(PingRules.MIN_RANGE, false, 0, true),
            new PingRules(PingRules.MAX_RANGE, true, PingRules.MAX_COOLDOWN, false)
        };
        for (PingRules rules : updates) {
            var request = new PingRules.Request(Optional.of(rules));
            request.encode(buffer);
            assertEquals(1, buffer.getByte(buffer.readerIndex()));
            assertEquals(request, PingRules.Request.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        }
    }

    @Test
    void rulesReplyRoundTripPreservesEditPermissionIndependentlyOfSettings() {
        var rules = new PingRules(256, false, 10, true);
        for (boolean editable : new boolean[] {false, true}) {
            var reply = new PingRules.Reply(rules, editable);
            reply.encode(buffer);
            assertEquals(reply, PingRules.Reply.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        }
    }

    @Test
    void serverRejectsOutOfBoundsRangeOrCooldownInRawRulesUpdates() {
        int[][] invalidUpdates = {
            {PingRules.MIN_RANGE - 1, 10},
            {PingRules.MAX_RANGE + 1, 10},
            {256, -1},
            {256, PingRules.MAX_COOLDOWN + 1}
        };
        for (int[] update : invalidUpdates) {
            buffer.clear();
            buffer.writeBoolean(true);
            buffer.writeVarInt(update[0]);
            buffer.writeBoolean(false);
            buffer.writeVarInt(update[1]);
            buffer.writeBoolean(true);
            assertThrows(DecoderException.class, () -> PingRules.Request.decode(buffer));
        }
    }

    @Test
    void clientboundRoundTripPreservesPositionTypeFullLengthNameAndDimension() {
        for (PingType type : PingType.values()) {
            var event = new ClientboundPingEvent(type, -123.125, 65.75, 0.0625, "Player0123456789", DIMENSION, PingTarget.NONE);
            ClientboundPingEvent.encode(event, buffer);
            assertEquals(event, ClientboundPingEvent.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        }
    }

    @Test
    void clientboundPreservesTargetTagsAndData() {
        PingTarget[] targets = {
            new PingTarget.None(),
            new PingTarget.Block(Identifier.fromNamespaceAndPath("example", "deep_ore")),
            new PingTarget.TrackedEntity(0, ENTITY_UUID, ENTITY_TYPE),
            new PingTarget.TrackedEntity(Integer.MAX_VALUE, ENTITY_UUID, ENTITY_TYPE)
        };
        for (PingTarget target : targets) {
            var event = new ClientboundPingEvent(PingType.GENERIC, 1, 2, 3, "Player", DIMENSION, target);
            ClientboundPingEvent.encode(event, buffer);
            assertEquals(event, ClientboundPingEvent.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        }
    }

    @Test
    void snapshotCarriesOnlyPressTimeAimAndDoesNotConsumeTheFollowingRequest() {
        var snapshot = new ServerboundPingSnapshot(728.25F, -90.0F);
        var request = new ServerboundPingRequest(PingType.ON_MY_WAY);
        ServerboundPingSnapshot.CODEC.encode(buffer, snapshot);
        assertEquals(8, buffer.readableBytes());
        ServerboundPingRequest.encode(request, buffer);
        assertEquals(snapshot, ServerboundPingSnapshot.CODEC.decode(buffer));
        assertEquals(8, buffer.readerIndex());
        assertEquals(request, ServerboundPingRequest.decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    void serverRejectsInvalidAnglesBeforeRayCasting() {
        for (float[] angles : new float[][] {{Float.NaN, 10}, {0, Float.NaN}, {Float.POSITIVE_INFINITY, 20}, {0, 91}, {10, -90.1F}}) {
            buffer.clear().writeFloat(angles[0]).writeFloat(angles[1]);
            assertThrows(DecoderException.class, () -> ServerboundPingSnapshot.CODEC.decode(buffer));
        }
    }

    @Test
    void unknownPingIdsAreRejectedInsteadOfSelectingAnotherSignal() {
        for (int invalid : new int[] {-1, 13}) {
            buffer.clear();
            buffer.writeVarInt(invalid);
            assertThrows(DecoderException.class, () -> ServerboundPingRequest.decode(buffer));
        }
    }

    @Test
    void encoderRejectsNamesLongerThanSixteenCharacters() {
        var event = new ClientboundPingEvent(PingType.GENERIC, 1, 2, 3, "Player01234567890", DIMENSION, PingTarget.NONE);
        assertThrows(EncoderException.class, () -> ClientboundPingEvent.encode(event, buffer));
    }

    private void writeClientboundHeader(String name) {
        buffer.writeVarInt(12); // Protocol 4: center ping
        buffer.writeDouble(1);
        buffer.writeDouble(2);
        buffer.writeDouble(3);
        buffer.writeUtf(name);
        buffer.writeIdentifier(DIMENSION);
    }

    @Test
    void protocolFourCenterPingAcceptsTrackedEntity() {
        writeClientboundHeader("Player");
        buffer.writeByte(2);
        buffer.writeVarInt(128);
        buffer.writeUUID(ENTITY_UUID);
        buffer.writeIdentifier(ENTITY_TYPE);
        var target = new PingTarget.TrackedEntity(128, ENTITY_UUID, ENTITY_TYPE);
        assertEquals(new ClientboundPingEvent(PingType.GENERIC, 1, 2, 3, "Player", DIMENSION, target),
            ClientboundPingEvent.decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    void decoderRejectsOverlongNameEvenWhenByteCountFitsUtf8Limit() {
        writeClientboundHeader("Player01234567890");
        buffer.writeByte(0);
        assertThrows(DecoderException.class, () -> ClientboundPingEvent.decode(buffer));
    }

    @Test
    void decoderRejectsUnknownTargetTags() {
        for (int tag : new int[] {3, 255}) {
            buffer.clear();
            writeClientboundHeader("Player");
            buffer.writeByte(tag);
            assertThrows(DecoderException.class, () -> ClientboundPingEvent.decode(buffer));
        }
    }

    @Test
    void negativeTrackedEntityIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PingTarget.TrackedEntity(-1, ENTITY_UUID, ENTITY_TYPE));
        writeClientboundHeader("Player");
        buffer.writeByte(2);
        buffer.writeVarInt(-1);
        buffer.writeUUID(ENTITY_UUID);
        buffer.writeIdentifier(ENTITY_TYPE);
        assertThrows(DecoderException.class, () -> ClientboundPingEvent.decode(buffer));
    }

    @Test
    void decoderRejectsNonFinitePosition() {
        var event = new ClientboundPingEvent(PingType.GENERIC, 1, Double.NaN, 3, "Player", DIMENSION, PingTarget.NONE);
        ClientboundPingEvent.encode(event, buffer);
        assertThrows(DecoderException.class, () -> ClientboundPingEvent.decode(buffer));
    }
}
