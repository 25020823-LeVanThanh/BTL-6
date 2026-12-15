package com.auctionuet.client.util;

/** Bộ gõ Telex: mowis → mới, dd → đ. Gõ lại đúng phím dấu để giữ chữ cái. */
public final class Telex {
    private static final String[] TONE = {
            "aáàảãạ", "ăắằẳẵặ", "âấầẩẫậ", "eéèẻẽẹ", "êếềểễệ",
            "iíìỉĩị", "oóòỏõọ", "ôốồổỗộ", "ơớờởỡợ", "uúùủũụ",
            "ưứừửữự", "yýỳỷỹỵ"
    };
    private static final String HORN = "ăâêôơư";

    private Telex() {
    }

    public static String typeAll(String keys) {
        String text = "";
        for (int i = 0; i < keys.length(); i++) {
            text = type(text, keys.charAt(i));
        }
        return text;
    }

    public static String type(String before, char key) {
        int start = syllableStart(before);
        String head = before.substring(0, start);
        return head + apply(before.substring(start), key);
    }

    private static int syllableStart(String text) {
        for (int i = text.length() - 1; i >= 0; i--) {
            if (!Character.isLetter(text.charAt(i))) {
                return i + 1;
            }
        }
        return 0;
    }

    private static String apply(String syllable, char key) {
        char lower = Character.toLowerCase(key);
        if (lower == 'd') {
            return applyD(syllable, key);
        }
        if (frozenEnglish(syllable) && isModifier(lower)) {
            return syllable + key;
        }
        if ("sfrxj".indexOf(lower) >= 0) {
            return applyTone(syllable, key, "sfrxj".indexOf(lower) + 1);
        }
        if (lower == 'z') {
            return applyTone(syllable, key, 0);
        }
        if (lower == 'w') {
            return applyW(syllable, key);
        }
        return applyDoubleVowel(syllable, key);
    }

    private static String applyD(String syllable, char key) {
        if (!canFoldD(syllable)) {
            return syllable + key;
        }
        if (strip(last(syllable)) == 'đ') {
            return dropLast(syllable) + matching('d', key) + matching('d', key);
        }
        return dropLast(syllable) + like('đ', last(syllable));
    }

    private static boolean frozenEnglish(String syllable) {
        String lower = syllable.toLowerCase();
        for (int i = 1; i < lower.length() - 1; i++) {
            if (lower.charAt(i) == lower.charAt(i + 1) && !isVowel(lower.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isModifier(char lower) {
        return "sfrxjzw".indexOf(lower) >= 0 || lower == 'a' || lower == 'e' || lower == 'o' || lower == 'd';
    }

    private static boolean canFoldD(String syllable) {
        if (syllable.isEmpty()) {
            return false;
        }
        char end = baseOf(last(syllable));
        return end == 'd' || end == 'đ';
    }

    private static String applyW(String syllable, char key) {
        if (!openForMark(syllable)) {
            return syllable + key;
        }
        int index = markTarget(syllable);
        if (index < 0) {
            return syllable + key;
        }
        char current = syllable.charAt(index);
        char next = switch (baseOf(current)) {
            case 'a' -> 'ă';
            case 'o' -> 'ơ';
            case 'u' -> 'ư';
            case 'ă', 'ơ', 'ư' -> '\0';
            default -> current;
        };
        if (next == '\0') {
            char restored = switch (baseOf(current)) {
                case 'ă' -> 'a';
                case 'ơ' -> 'o';
                case 'ư' -> 'u';
                default -> baseOf(current);
            };
            return replaceAt(syllable, index, withTone(restored, toneOf(current))) + key;
        }
        if (next == current) {
            return syllable + key;
        }
        return replaceAt(syllable, index, withTone(next, toneOf(current)));
    }

    private static String applyDoubleVowel(String syllable, char key) {
        if (syllable.isEmpty()) {
            return String.valueOf(key);
        }
        char current = last(syllable);
        char doubled = switch (baseOf(current)) {
            case 'a' -> keyMatches(key, 'a') ? 'â' : '\0';
            case 'e' -> keyMatches(key, 'e') ? 'ê' : '\0';
            case 'o' -> keyMatches(key, 'o') ? 'ô' : '\0';
            default -> '\0';
        };
        char undone = undoDouble(current, key);
        if (undone != '\0') {
            return dropLast(syllable) + undone + key;
        }
        if (doubled == '\0') {
            return syllable + key;
        }
        return dropLast(syllable) + like(withTone(doubled, toneOf(current)), current);
    }

    /** Gõ lại phím lần nữa thì bỏ dấu mũ: â + a → aa. */
    private static char undoDouble(char current, char key) {
        char base = baseOf(current);
        boolean undo = (base == 'â' && keyMatches(key, 'a'))
                || (base == 'ê' && keyMatches(key, 'e'))
                || (base == 'ô' && keyMatches(key, 'o'));
        if (!undo) {
            return '\0';
        }
        char plain = base == 'â' ? 'a' : base == 'ê' ? 'e' : 'o';
        return like(withTone(plain, toneOf(current)), current);
    }

    private static String applyTone(String syllable, char key, int tone) {
        if (!openForMark(syllable)) {
            return syllable + key;
        }
        int index = toneTarget(syllable);
        if (index < 0) {
            return syllable + key;
        }
        char current = syllable.charAt(index);
        if (tone != 0 && toneOf(current) == tone) {
            return replaceAt(syllable, index, withTone(baseOf(current), 0)) + key;
        }
        return replaceAt(syllable, index, withTone(baseOf(current), tone));
    }

    private static int toneTarget(String syllable) {
        int last = -1;
        int count = 0;
        for (int i = 0; i < syllable.length(); i++) {
            if (isVowel(syllable.charAt(i))) {
                last = i;
                count++;
            }
        }
        if (last < 0) {
            return -1;
        }
        if (count >= 2 && HORN.indexOf(baseOf(syllable.charAt(last))) < 0) {
            return previousVowel(syllable, last);
        }
        return last;
    }

    private static int previousVowel(String syllable, int from) {
        for (int i = from - 1; i >= 0; i--) {
            if (isVowel(syllable.charAt(i))) {
                return i;
            }
        }
        return from;
    }

    private static int markTarget(String syllable) {
        for (int i = syllable.length() - 1; i >= 0; i--) {
            char base = baseOf(syllable.charAt(i));
            if (base == 'a' || base == 'o' || base == 'u' || base == 'ă' || base == 'ơ' || base == 'ư') {
                return i;
            }
        }
        return -1;
    }

    private static boolean openForMark(String syllable) {
        if (syllable.isEmpty()) {
            return false;
        }
        char end = Character.toLowerCase(last(syllable));
        return isVowel(end) || "cghkmnptuy".indexOf(end) >= 0;
    }

    private static boolean isVowel(char value) {
        char base = baseOf(value);
        return base != 0 && base != 'd' && base != 'đ';
    }

    private static char baseOf(char value) {
        char lower = Character.toLowerCase(value);
        if (lower == 'd' || lower == 'đ') {
            return lower == 'đ' ? 'đ' : 'd';
        }
        for (String row : TONE) {
            if (row.indexOf(lower) >= 0) {
                return row.charAt(0);
            }
        }
        return 0;
    }

    private static int toneOf(char value) {
        char lower = Character.toLowerCase(value);
        for (String row : TONE) {
            int index = row.indexOf(lower);
            if (index >= 0) {
                return index;
            }
        }
        return 0;
    }

    private static char withTone(char base, int tone) {
        for (String row : TONE) {
            if (row.charAt(0) == base) {
                return row.charAt(Math.max(0, tone));
            }
        }
        return base;
    }

    private static char strip(char value) {
        return Character.toLowerCase(value);
    }

    private static char last(String text) {
        return text.charAt(text.length() - 1);
    }

    private static String dropLast(String text) {
        return text.substring(0, text.length() - 1);
    }

    private static String replaceAt(String text, int index, char value) {
        char shaped = Character.isUpperCase(text.charAt(index)) ? Character.toUpperCase(value) : value;
        return text.substring(0, index) + shaped + text.substring(index + 1);
    }

    /** Giữ hoa/thường của ký tự gốc. */
    private static char like(char value, char reference) {
        return Character.isUpperCase(reference) ? Character.toUpperCase(value) : value;
    }

    private static char matching(char lower, char typed) {
        return Character.isUpperCase(typed) ? Character.toUpperCase(lower) : lower;
    }

    private static boolean keyMatches(char typed, char expected) {
        return Character.toLowerCase(typed) == expected;
    }
}
