package io.github.nilshb.hangar.ui;

import com.googlecode.lanterna.TerminalTextUtils;

import java.util.ArrayList;
import java.util.List;

final class TextFitting {

    private TextFitting() {
    }

    static String ellipsize(String text, int width) {
        if (width <= 0) {
            return "";
        }
        if (TerminalTextUtils.getColumnWidth(text) <= width) {
            return text;
        }
        return TerminalTextUtils.fitString(text, width - 1) + "…";
    }

    static List<String> wrap(String text, int width, int maxLines) {
        List<String> allLines = wrapWords(text.strip().split("\\s+"), width);
        if (allLines.size() <= maxLines) {
            return allLines;
        }
        List<String> kept = new ArrayList<>(allLines.subList(0, maxLines));
        kept.set(maxLines - 1, ellipsize(kept.get(maxLines - 1) + " …", width));
        return kept;
    }

    private static List<String> wrapWords(String[] words, int width) {
        List<String> lines = new ArrayList<>();
        String current = "";
        for (String word : words) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (TerminalTextUtils.getColumnWidth(candidate) <= width) {
                current = candidate;
            } else {
                if (!current.isEmpty()) {
                    lines.add(current);
                }
                current = ellipsize(word, width);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current);
        }
        return lines;
    }

    static String keepEnd(String text, int width) {
        String end = text;
        while (TerminalTextUtils.getColumnWidth(end) > width && !end.isEmpty()) {
            end = end.substring(end.offsetByCodePoints(0, 1));
        }
        return end;
    }
}
