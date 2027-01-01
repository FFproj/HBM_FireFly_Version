package com.fireflytech.core.api.recipe;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * One row in the recipe-selection catalog. Client-facing DTO only: it carries enough to render an
 * icon, label, tooltip and search text, never the server-side recipe object.
 */
public record RecipeChoice(
    ResourceLocation id,
    String label,
    String searchText,
    List<OutputHint> outputs,
    List<String> inputLines,
    int duration,
    long power
) {

    public static final int MAX_OUTPUTS = 16;
    public static final int MAX_INPUT_LINES = 8;
    public static final int MAX_TEXT = 512;

    public RecipeChoice {
        label = label == null ? "" : label;
        searchText = searchText == null ? label : searchText;
        outputs = outputs == null ? List.of() : List.copyOf(outputs);
        inputLines = inputLines == null ? List.of() : List.copyOf(inputLines);
    }

    /** Search text is precomputed by the catalog builder (id, label, inputs, outputs). */
    public boolean matchesSearch(String query) {
        if (query == null || query.isBlank()) return true;
        return searchText.toLowerCase(java.util.Locale.ROOT)
            .contains(query.toLowerCase(java.util.Locale.ROOT));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(id);
        buf.writeUtf(label, 256);
        buf.writeUtf(searchText, MAX_TEXT);
        int outputCount = Math.min(MAX_OUTPUTS, outputs.size());
        buf.writeVarInt(outputCount);
        for (int i = 0; i < outputCount; i++) outputs.get(i).write(buf);
        int lineCount = Math.min(MAX_INPUT_LINES, inputLines.size());
        buf.writeVarInt(lineCount);
        for (int i = 0; i < lineCount; i++) buf.writeUtf(inputLines.get(i), 256);
        buf.writeVarInt(duration);
        buf.writeVarLong(power);
    }

    public static RecipeChoice read(FriendlyByteBuf buf) {
        ResourceLocation id = buf.readResourceLocation();
        String label = buf.readUtf(256);
        String searchText = buf.readUtf(MAX_TEXT);
        int outputCount = Math.min(MAX_OUTPUTS, buf.readVarInt());
        List<OutputHint> outputs = new ArrayList<>(outputCount);
        for (int i = 0; i < outputCount; i++) outputs.add(OutputHint.read(buf));
        int lineCount = Math.min(MAX_INPUT_LINES, buf.readVarInt());
        List<String> inputLines = new ArrayList<>(lineCount);
        for (int i = 0; i < lineCount; i++) inputLines.add(buf.readUtf(256));
        int duration = buf.readVarInt();
        long power = buf.readVarLong();
        return new RecipeChoice(id, label, searchText, outputs, inputLines, duration, power);
    }
}
