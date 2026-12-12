package net.slopmonium.questcompanion.core;

import net.slopmonium.questcompanion.core.domain.QuestStatus;
import net.slopmonium.questcompanion.core.domain.RichText;
import net.slopmonium.questcompanion.core.domain.StackRef;
import net.slopmonium.questcompanion.core.json.JsonWriter;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JsonWriterTest {

    @Test
    void writesRecordsEnumsAndCollections() {
        String json = JsonWriter.write(List.of(new StackRef("s1", RichText.plain("Iron \"Ingot\""), "item", 3, 0.5f), QuestStatus.IN_PROGRESS));
        assertEquals("[{\"handle\":\"s1\",\"name\":{\"plain\":\"Iron \\\"Ingot\\\"\",\"spans\":[{\"text\":\"Iron \\\"Ingot\\\"\",\"color\":null,\"bold\":false,\"italic\":false,\"underlined\":false,\"strikethrough\":false,\"obfuscated\":false}]},\"kind\":\"item\",\"amount\":3,\"chance\":0.5},\"in_progress\"]", json);
    }

    @Test
    void escapesHtmlSensitiveCharactersAndNulls() {
        assertEquals("{\"a\":\"\\u003cb\\u003e\\n\",\"b\":null}", JsonWriter.write(new java.util.LinkedHashMap<>(Map.of("a", "<b>\n")) {{ put("b", null); }}));
    }

    @Test
    void writesWholeDoublesWithoutFraction() {
        assertEquals("[2,2.5,null]", JsonWriter.write(List.of(2.0, 2.5, Double.NaN)));
    }
}
