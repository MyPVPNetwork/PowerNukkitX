package org.powernukkitx.level;

import org.apache.commons.lang3.reflect.FieldUtils;
import org.cloudburstmc.math.vector.Vector3i;
import org.cloudburstmc.protocol.bedrock.packet.BlockActorDataPacket;
import org.cloudburstmc.protocol.bedrock.packet.LevelChunkPacket;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.powernukkitx.PlayerFixture;
import org.powernukkitx.ServerMockFixture;
import org.powernukkitx.TestPlayer;
import org.powernukkitx.blockentity.BlockEntity;
import org.powernukkitx.blockentity.BlockEntityID;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockingDetails;

/** The block entities of a chunk reach the player who loads it, and nobody else. */
class ChunkBlockEntitySendTest {

    private static final int CHUNK_X = 40;
    private static final int CHUNK_Z = 41;
    private static final List<String> TYPES = List.of(BlockEntityID.SIGN, BlockEntityID.SHELF, BlockEntityID.CHEST);

    private static Level level;
    private static final Set<Vector3i> positions = new HashSet<>();

    @BeforeAll
    static void placeBlockEntities() {
        level = ServerMockFixture.level;
        level.getChunk(CHUNK_X, CHUNK_Z, true);
        int x = CHUNK_X << 4;
        for (String type : TYPES) {
            Position position = new Position(x++, 80, CHUNK_Z << 4, level);
            BlockEntity.createBlockEntity(type, position);
            positions.add(Vector3i.from(position.getFloorX(), 80, position.getFloorZ()));
        }
    }

    @AfterAll
    static void removeBlockEntities() {
        List.copyOf(level.getChunkBlockEntities(CHUNK_X, CHUNK_Z).values()).forEach(BlockEntity::close);
    }

    @Test
    void buildingTheChunkSendsNothingToThePlayersAlreadyThere() throws IllegalAccessException {
        Map<?, ?> waiting = (Map<?, ?>) FieldUtils.readDeclaredField(level, "chunkPackets", true);
        long chunk = Level.chunkHash(CHUNK_X, CHUNK_Z);
        waiting.remove(chunk);

        level.requireProvider().requestChunkData(CHUNK_X, CHUNK_Z).first().release();

        assertFalse(waiting.containsKey(chunk));
    }

    @Test
    void thePlayerWhoLoadsTheChunkGetsEveryBlockEntity() {
        TestPlayer player = PlayerFixture.get();
        doReturn(true).when(player.getSession()).isConnected();
        clearInvocations(player.getSession());
        try {
            player.sendChunk(CHUNK_X, CHUNK_Z, new LevelChunkPacket());

            Set<Vector3i> sent = new HashSet<>();
            mockingDetails(player.getSession()).getInvocations().forEach(call -> {
                if (call.getMethod().getName().equals("sendPacket") && call.getArgument(0) instanceof BlockActorDataPacket packet) {
                    sent.add(packet.getBlockPosition());
                }
            });
            assertEquals(positions, sent);
        } finally {
            doReturn(false).when(player.getSession()).isConnected();
            player.getPlayerChunkManager().getUsedChunks().remove(Level.chunkHash(CHUNK_X, CHUNK_Z));
        }
    }
}
