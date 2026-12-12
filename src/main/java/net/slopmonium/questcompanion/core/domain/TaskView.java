package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/** A quest task. {@code stacks} lists what can satisfy it (item/fluid tasks); empty for other task types. */
public record TaskView(String id, RichText title, String icon, String type, String progressText, boolean completed,
                       List<StackRef> stacks) {
}
