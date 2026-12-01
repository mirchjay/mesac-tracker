package com.mesac.web;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Student privacy: the public (anyone not logged in) only sees students' initials.
 * Coaches and admins see full names. The check happens on the server, when data is turned
 * into JSON, so full names never leave the server for the public.
 */
public final class StudentNames {

    private StudentNames() {}

    /** Set by LiveHub while it prepares the copy of a live update for one kind of viewer. */
    private static final ThreadLocal<Boolean> FORCE_STAFF = new ThreadLocal<>();

    /** Every roster name and record holder, filled in by StudentNameDirectory (for recaps). */
    static volatile Supplier<List<String>> knownNames = List::of;

    /** True when the current viewer may see full names. */
    public static boolean showFull() {
        Boolean forced = FORCE_STAFF.get();
        if (forced != null) return forced;
        return Actor.current() != null;
    }

    /** Runs the work as if the viewer were staff (true) or the public (false). */
    public static <T> T as(boolean staff, Supplier<T> work) {
        Boolean before = FORCE_STAFF.get();
        FORCE_STAFF.set(staff);
        try {
            return work.get();
        } finally {
            if (before == null) FORCE_STAFF.remove(); else FORCE_STAFF.set(before);
        }
    }

    /** "Omar Haddad" -> "O.H.", "Lena" -> "L.", "Mary-Kate Olsen" -> "M.O." */
    public static String initials(String name) {
        if (name == null) return null;
        StringBuilder out = new StringBuilder();
        for (String part : name.trim().split("\\s+")) {
            if (part.isEmpty()) continue;
            int cp = part.codePointAt(0);
            if (Character.isLetter(cp)) out.appendCodePoint(Character.toUpperCase(cp)).append('.');
        }
        return out.length() == 0 ? "" : out.toString();
    }

    /** Replaces every known student's full name inside free text (a match recap) with initials. */
    public static String maskText(String text) {
        if (text == null || text.isEmpty()) return text;
        List<String> names = new ArrayList<>(knownNames.get());
        names.removeIf(n -> n == null || n.trim().indexOf(' ') < 0);   // full names only
        names.sort(Comparator.comparingInt(String::length).reversed()); // longest first
        String out = text;
        for (String n : names) {
            Pattern p = Pattern.compile("(?<![\\p{L}])" + Pattern.quote(n.trim()) + "(?![\\p{L}])",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            out = p.matcher(out).replaceAll(Matcher.quoteReplacement(initials(n)));
        }
        return out;
    }
}
