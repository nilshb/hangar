package io.github.nilshb.hangar.ui;

import com.googlecode.lanterna.SGR;
import com.googlecode.lanterna.TerminalPosition;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.graphics.TextGraphics;
import io.github.nilshb.hangar.session.Session;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

final class OverlayRenderer {

    private static final int PREFERRED_BOX_WIDTH = 60;
    private static final int PADDING = 2;
    private static final int MAX_PROMPT_LINES = 3;

    void render(TextGraphics graphics, TerminalSize size, Mode mode, Path trashRoot) {
        switch (mode) {
            case Mode.Browsing browsing -> {
            }
            case Mode.Searching searching -> {
            }
            case Mode.ChoosingAction choosing -> drawActionMenu(graphics, size, choosing.menu());
            case Mode.Renaming renaming -> drawRenameDialog(graphics, size, renaming);
            case Mode.ConfirmingDelete deleting -> drawDeleteConfirmation(graphics, size, deleting.session(), trashRoot);
        }
    }

    private static void drawActionMenu(TextGraphics graphics, TerminalSize size, ActionMenu menu) {
        List<String> summaryLines = summaryLinesFor(menu.session(), Box.contentWidthOn(size));
        List<SessionAction> actions = menu.actions();
        int firstActionLine = 1 + 1 + summaryLines.size() + 1;
        int actionLineCount = Math.max(1, actions.size());
        Box box = Box.centered(size, firstActionLine + actionLineCount + 3, "Actions");
        box.draw(graphics);

        graphics.setForegroundColor(Palette.TEXT);
        box.put(graphics, 1, menu.session().title(), SGR.BOLD);
        for (int i = 0; i < summaryLines.size(); i++) {
            box.putDim(graphics, 2 + i, summaryLines.get(i));
        }

        if (actions.isEmpty()) {
            graphics.setForegroundColor(Palette.ACTIVE);
            box.put(graphics, firstActionLine, "● Running – no actions available", null);
            box.putDim(graphics, box.lastContentLine(), "esc  close");
            return;
        }
        for (int i = 0; i < actions.size(); i++) {
            SessionAction action = actions.get(i);
            boolean selected = menu.selectedAction().filter(action::equals).isPresent();
            drawActionLine(graphics, box, firstActionLine + i, action, selected);
        }
        box.putDim(graphics, box.lastContentLine(), "↑/↓ select    enter  run    esc  close");
    }

    private static List<String> summaryLinesFor(Session session, int width) {
        List<String> lines = new ArrayList<>();
        session.summary().aiTitle()
                .filter(aiTitle -> !aiTitle.equals(session.title()))
                .ifPresent(lines::add);
        session.summary().latestPrompt()
                .ifPresent(prompt -> lines.addAll(TextFitting.wrap("Last: " + prompt, width, MAX_PROMPT_LINES)));
        return lines;
    }

    private static void drawActionLine(TextGraphics graphics, Box box, int line, SessionAction action, boolean selected) {
        String pointer = selected ? "› " : "  ";
        graphics.setForegroundColor(selected ? Palette.ACCENT : Palette.TEXT);
        box.put(graphics, line, pointer + action.label(), selected ? SGR.BOLD : null);
    }

    private static void drawRenameDialog(TextGraphics graphics, TerminalSize size, Mode.Renaming renaming) {
        Box box = Box.centered(size, 7, "Rename");
        box.draw(graphics);
        box.putDim(graphics, 1, "Current: " + renaming.session().title());

        String prompt = "› ";
        int inputWidth = box.contentWidth() - prompt.length() - 1;
        graphics.setForegroundColor(Palette.ACCENT);
        box.put(graphics, 3, prompt + TextFitting.keepEnd(renaming.input().text(), inputWidth) + "▏", SGR.BOLD);
        box.putDim(graphics, box.lastContentLine(), "enter  save    esc  cancel");
    }

    private static void drawDeleteConfirmation(TextGraphics graphics, TerminalSize size, Session session, Path trashRoot) {
        Box box = Box.centered(size, 8, "Delete");
        box.draw(graphics);
        graphics.setForegroundColor(Palette.TEXT);
        box.put(graphics, 1, "Delete \"" + session.title() + "\"?", SGR.BOLD);
        box.putDim(graphics, 3, "Files are moved to the trash:");
        box.putDim(graphics, 4, trashRoot.toString());
        graphics.setForegroundColor(Palette.ERROR);
        box.put(graphics, box.lastContentLine(), "y  yes, delete    n/esc  no", null);
    }

    private record Box(TerminalPosition topLeft, TerminalSize size, String title) {

        static int contentWidthOn(TerminalSize screen) {
            return widthOn(screen) - 2 * PADDING;
        }

        private static int widthOn(TerminalSize screen) {
            return Math.max(10, Math.min(PREFERRED_BOX_WIDTH, screen.getColumns() - 2));
        }

        static Box centered(TerminalSize screen, int height, String title) {
            int width = widthOn(screen);
            int boxHeight = Math.min(height, screen.getRows());
            int left = Math.max(0, (screen.getColumns() - width) / 2);
            int top = Math.max(0, (screen.getRows() - boxHeight) / 2);
            return new Box(new TerminalPosition(left, top), new TerminalSize(width, boxHeight), title);
        }

        int contentWidth() {
            return size.getColumns() - 2 * PADDING;
        }

        int lastContentLine() {
            return size.getRows() - 2;
        }

        void draw(TextGraphics graphics) {
            graphics.setBackgroundColor(Palette.HEADER_BACKGROUND);
            graphics.fillRectangle(topLeft, size, ' ');
            drawBorder(graphics);
            graphics.setForegroundColor(Palette.ACCENT);
            graphics.putString(topLeft.getColumn() + 2, topLeft.getRow(), " " + title + " ", SGR.BOLD);
        }

        private void drawBorder(TextGraphics graphics) {
            int left = topLeft.getColumn();
            int top = topLeft.getRow();
            int right = left + size.getColumns() - 1;
            int bottom = top + size.getRows() - 1;
            graphics.setForegroundColor(Palette.DIM);
            graphics.drawLine(left + 1, top, right - 1, top, '─');
            graphics.drawLine(left + 1, bottom, right - 1, bottom, '─');
            graphics.drawLine(left, top + 1, left, bottom - 1, '│');
            graphics.drawLine(right, top + 1, right, bottom - 1, '│');
            graphics.setCharacter(left, top, '╭');
            graphics.setCharacter(right, top, '╮');
            graphics.setCharacter(left, bottom, '╰');
            graphics.setCharacter(right, bottom, '╯');
        }

        void putDim(TextGraphics graphics, int line, String text) {
            graphics.setForegroundColor(Palette.DIM);
            put(graphics, line, text, null);
        }

        void put(TextGraphics graphics, int line, String text, SGR style) {
            if (line <= 0 || line >= size.getRows() - 1) {
                return;
            }
            String fitted = TextFitting.ellipsize(text, contentWidth());
            int column = topLeft.getColumn() + PADDING;
            int row = topLeft.getRow() + line;
            if (style == null) {
                graphics.putString(column, row, fitted);
            } else {
                graphics.putString(column, row, fitted, style);
            }
        }
    }
}
