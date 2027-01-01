package dev.fintrack.entries;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import dev.fintrack.expenses.InvalidExpenseRequestException;

public final class EntryVersion {
    private static final Pattern ID = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");
    private static final Pattern TAG = Pattern.compile("\"[\\x21\\x23-\\x7E\\x80-\\xFF]*\"");

    private EntryVersion() {
    }

    public static UUID id(String value) {
        if (value == null || !ID.matcher(value).matches()) throw new InvalidExpenseRequestException();
        return UUID.fromString(value);
    }

    public static String header(List<String> values) {
        if (values.isEmpty()) return null;
        if (values.size() != 1) throw new InvalidExpenseRequestException();
        String tag = values.getFirst().replaceAll("^[ \\t]+|[ \\t]+$", "");
        if (!TAG.matcher(tag).matches()) throw new InvalidExpenseRequestException();
        return tag;
    }

    public static String tag(String type, UUID id, long version) {
        return "\"" + type + "-" + id + "-v" + version + "-r1\"";
    }

    public static void require(String tag) {
        if (tag == null) throw new EntryEditException(428);
    }

    public static void check(String received, String type, UUID id, long version) {
        if (!tag(type, id, version).equals(received)) throw new EntryEditException(412);
        if (version == Long.MAX_VALUE) throw new ArithmeticException("Version exhausted");
    }
}
