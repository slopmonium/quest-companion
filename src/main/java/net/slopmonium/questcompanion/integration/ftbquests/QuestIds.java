package net.slopmonium.questcompanion.integration.ftbquests;

import dev.ftb.mods.ftbquests.quest.QuestObjectBase;

import java.util.OptionalLong;

/** The one place that knows how FTB Quests ids are written into URLs and icon handles. */
final class QuestIds {

    /** Icon handle prefix; must not clash with other integrations' handle prefixes. */
    static final char ICON_PREFIX = 'q';

    private QuestIds() {
    }

    static String id(QuestObjectBase object) {
        return object.getCodeString();
    }

    static String iconHandle(QuestObjectBase object) {
        return ICON_PREFIX + object.getCodeString();
    }

    static boolean isIconHandle(String handle) {
        return !handle.isEmpty() && handle.charAt(0) == ICON_PREFIX;
    }

    static OptionalLong parseIconHandle(String handle) {
        return isIconHandle(handle) ? parse(handle.substring(1)) : OptionalLong.empty();
    }

    static OptionalLong parse(String id) {
        if (id == null || id.isEmpty() || id.length() > 16 || !id.chars().allMatch(c -> Character.digit(c, 16) >= 0)) {
            return OptionalLong.empty();
        }
        // getCodeString() prints ids as unsigned 16-digit hex, so parse them back the same way.
        return OptionalLong.of(Long.parseUnsignedLong(id, 16));
    }
}
