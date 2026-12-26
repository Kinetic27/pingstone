package io.github.kinetic27.mcping.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.kinetic27.mcping.PingType;
import net.minecraft.client.sounds.JOrbisAudioStream;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PingSoundsTest {
    @Test
    void minecraftDecodesEveryPackagedPingEffect() throws IOException {
        JsonObject events = json("sounds.json");
        JsonObject korean = json("lang/ko_kr.json");
        JsonObject english = json("lang/en_us.json");
        for (PingType type : PingType.values()) {
            JsonObject event = events.getAsJsonObject("ping." + type.id());
            assertNotNull(event, type.id());
            String subtitle = event.get("subtitle").getAsString();
            assertTrue(korean.has(subtitle) && english.has(subtitle), subtitle);
            var sounds = event.getAsJsonArray("sounds");
            assertTrue(sounds.size() > 0, type.id());
            for (var sound : sounds) {
                String name = sound.isJsonObject() ? sound.getAsJsonObject().get("name").getAsString() : sound.getAsString();
                assertTrue(name.startsWith("mcping:"), name);
                try (var audio = new JOrbisAudioStream(resource("sounds/" + name.substring("mcping:".length()) + ".ogg"))) {
                    assertEquals(1, audio.getFormat().getChannels(), name);
                    assertTrue(audio.readAll().remaining() > audio.getFormat().getFrameSize() * audio.getFormat().getFrameRate() / 2, name);
                }
            }
        }
    }

    private static JsonObject json(String path) throws IOException {
        try (var reader = new InputStreamReader(resource(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static InputStream resource(String path) {
        InputStream input = PingSoundsTest.class.getResourceAsStream("/assets/mcping/" + path);
        assertNotNull(input, path);
        return input;
    }
}
