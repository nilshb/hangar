package io.github.nilshb.hangar.ui;

import com.googlecode.lanterna.SGR;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TerminalTextUtils;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import io.github.nilshb.hangar.session.Session;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

final class SessionListRenderer {

    static final int ROWS_ABOVE_LIST = 3;
    static final int ROWS_BELOW_LIST = 2;

    private static final String FULL_APP_TITLE = "✻ Session hangar for Claude Code";
    private static final String SHORT_APP_TITLE = "✻ Hangar";
    private static final String KEY_HELP = "↑/↓ navigate    enter  actions    f  search    g/G  top/bottom    q  quit";
    private static final String ACTIVE_MARKER = "●";
    private static final String INACTIVE_MARKER = "○";
    private static final int MARKER_WIDTH = 4;
    private static final int STATUS_WIDTH = 9;
    private static final int TIME_WIDTH = 14;
    private static final int MAX_PROJECT_WIDTH = 32;

    private final ZoneId zone = ZoneId.systemDefault();

    static int visibleListRows(TerminalSize size) {
        return Math.max(1, size.getRows() - ROWS_ABOVE_LIST - ROWS_BELOW_LIST);
    }

    void render(TextGraphics graphics, TerminalSize size, SessionListView view, Instant now,
                Optional<StatusMessage> status, boolean editingSearch) {
        fillBackground(graphics, size);
        Columns columns = Columns.fitting(size.getColumns());
        drawTitleBar(graphics, size, view);
        drawColumnHeaders(graphics, columns);
        drawSessions(graphics, size, columns, view, now);
        drawFooter(graphics, size, view, status.filter(message -> message.isVisibleAt(now)), editingSearch);
    }

    private static void fillBackground(TextGraphics graphics, TerminalSize size) {
        graphics.setBackgroundColor(Palette.BACKGROUND);
        graphics.fill(' ');
    }

    private static void drawTitleBar(TextGraphics graphics, TerminalSize size, SessionListView view) {
        fillRow(graphics, 0, size.getColumns(), Palette.HEADER_BACKGROUND);
        String summary = view.activeCount() + " active · " + view.totalCount() + " total ";
        int summaryWidth = TerminalTextUtils.getColumnWidth(summary);
        String appTitle = appTitleFitting(size.getColumns() - summaryWidth - 3);
        graphics.setForegroundColor(Palette.ACCENT);
        graphics.putString(1, 0, appTitle, SGR.BOLD);

        int summaryColumn = size.getColumns() - summaryWidth;
        int firstFreeColumnAfterTitle = 1 + TerminalTextUtils.getColumnWidth(appTitle) + 2;
        if (summaryColumn >= firstFreeColumnAfterTitle) {
            graphics.setForegroundColor(Palette.ACTIVE);
            graphics.putString(summaryColumn, 0, summary);
        }
    }

    private static String appTitleFitting(int availableWidth) {
        return TerminalTextUtils.getColumnWidth(FULL_APP_TITLE) <= availableWidth ? FULL_APP_TITLE : SHORT_APP_TITLE;
    }

    private static void drawColumnHeaders(TextGraphics graphics, Columns columns) {
        graphics.setBackgroundColor(Palette.BACKGROUND);
        graphics.setForegroundColor(Palette.DIM);
        int row = ROWS_ABOVE_LIST - 1;
        putFitted(graphics, columns.titleStart(), row, "TITLE", columns.titleWidth(), SGR.BOLD);
        putFitted(graphics, columns.projectStart(), row, "PROJECT", columns.projectWidth(), SGR.BOLD);
        putFitted(graphics, columns.statusStart(), row, "STATUS", columns.statusWidth(), SGR.BOLD);
        putFitted(graphics, columns.timeStart(), row, "LAST USED", columns.timeWidth(), SGR.BOLD);
    }

    private void drawSessions(TextGraphics graphics, TerminalSize size, Columns columns, SessionListView view, Instant now) {
        if (view.sessions().isEmpty() && !view.query().isEmpty()) {
            graphics.setBackgroundColor(Palette.BACKGROUND);
            graphics.setForegroundColor(Palette.DIM);
            graphics.putString(columns.titleStart(), ROWS_ABOVE_LIST, "No matches");
            return;
        }
        int visibleRows = visibleListRows(size);
        for (int i = 0; i < visibleRows; i++) {
            int index = view.scrollOffset() + i;
            if (index >= view.sessions().size()) {
                return;
            }
            boolean selected = index == view.selectedIndex();
            drawSessionRow(graphics, ROWS_ABOVE_LIST + i, size, columns, view.sessions().get(index), selected, now);
        }
    }

    private void drawSessionRow(TextGraphics graphics, int row, TerminalSize size, Columns columns,
                                Session session, boolean selected, Instant now) {
        TextColor rowBackground = selected ? Palette.SELECTED_BACKGROUND : Palette.BACKGROUND;
        fillRow(graphics, row, size.getColumns(), rowBackground);
        graphics.setBackgroundColor(rowBackground);

        if (selected) {
            graphics.setForegroundColor(Palette.ACCENT);
            graphics.putString(0, row, "▌");
        }
        graphics.setForegroundColor(session.active() ? Palette.ACTIVE : Palette.DIM);
        graphics.putString(2, row, session.active() ? ACTIVE_MARKER : INACTIVE_MARKER);

        graphics.setForegroundColor(session.active() || selected ? Palette.TEXT : Palette.DIM);
        putFitted(graphics, columns.titleStart(), row, session.title(), columns.titleWidth(), selected ? SGR.BOLD : null);

        graphics.setForegroundColor(Palette.ACCENT);
        putFitted(graphics, columns.projectStart(), row, session.projectName(), columns.projectWidth(), null);

        graphics.setForegroundColor(Palette.DIM);
        putFitted(graphics, columns.statusStart(), row, session.status().orElse(""), columns.statusWidth(), null);

        graphics.setForegroundColor(session.active() ? Palette.TEXT : Palette.DIM);
        putFitted(graphics, columns.timeStart(), row, RelativeTime.describe(session.lastUsed(), now, zone), columns.timeWidth(), null);
    }

    private static void drawFooter(TextGraphics graphics, TerminalSize size, SessionListView view,
                                   Optional<StatusMessage> status, boolean editingSearch) {
        int row = size.getRows() - 1;
        fillRow(graphics, row, size.getColumns(), Palette.HEADER_BACKGROUND);
        if (editingSearch) {
            drawSearchLine(graphics, size, row, view, true);
        } else if (status.isPresent()) {
            drawStatusMessage(graphics, size, row, status.get());
        } else if (!view.query().isEmpty()) {
            drawSearchLine(graphics, size, row, view, false);
        } else {
            drawKeyHelp(graphics, size, row, view);
        }
    }

    private static void drawSearchLine(TextGraphics graphics, TerminalSize size, int row, SessionListView view, boolean editing) {
        String label = editing ? "search: " : "filter: ";
        String hint = editing ? "   enter  select    esc  clear" : "   f  edit    esc  clear";
        String count = view.sessions().size() + " of " + view.totalCount() + " ";
        int countColumn = size.getColumns() - count.length();
        int textWidth = Math.max(0, countColumn - 2 - label.length() - 1);

        graphics.setForegroundColor(Palette.ACCENT);
        graphics.putString(1, row, label, SGR.BOLD);
        String typed = TextFitting.keepEnd(view.query().text(), textWidth) + (editing ? "▏" : "");
        graphics.setForegroundColor(Palette.TEXT);
        graphics.putString(1 + label.length(), row, typed);

        int hintColumn = 1 + label.length() + TerminalTextUtils.getColumnWidth(typed);
        graphics.setForegroundColor(Palette.DIM);
        graphics.putString(hintColumn, row, TextFitting.ellipsize(hint, Math.max(0, countColumn - hintColumn - 1)));
        graphics.putString(countColumn, row, count);
    }

    private static void drawStatusMessage(TextGraphics graphics, TerminalSize size, int row, StatusMessage message) {
        graphics.setForegroundColor(message.error() ? Palette.ERROR : Palette.ACTIVE);
        graphics.putString(1, row, TextFitting.ellipsize(message.text(), size.getColumns() - 2));
    }

    private static void drawKeyHelp(TextGraphics graphics, TerminalSize size, int row, SessionListView view) {
        graphics.setForegroundColor(Palette.DIM);
        graphics.putString(1, row, TextFitting.ellipsize(KEY_HELP, size.getColumns() - 2));
        if (view.sessions().isEmpty()) {
            return;
        }
        String position = (view.selectedIndex() + 1) + "/" + view.sessions().size() + " ";
        int positionColumn = size.getColumns() - position.length();
        if (positionColumn > KEY_HELP.length() + 2) {
            graphics.putString(positionColumn, row, position);
        }
    }

    private static void fillRow(TextGraphics graphics, int row, int width, TextColor background) {
        graphics.setBackgroundColor(background);
        graphics.drawLine(0, row, width - 1, row, ' ');
    }

    private static void putFitted(TextGraphics graphics, int column, int row, String text, int width, SGR style) {
        if (width <= 0) {
            return;
        }
        String fitted = TextFitting.ellipsize(text, width);
        if (style == null) {
            graphics.putString(column, row, fitted);
        } else {
            graphics.putString(column, row, fitted, style);
        }
    }

    private record Columns(int titleStart, int titleWidth,
                           int projectStart, int projectWidth,
                           int statusStart, int statusWidth,
                           int timeStart, int timeWidth) {

        private static final int MIN_TITLE_WIDTH = 20;
        private static final int MIN_PROJECT_WIDTH = 12;
        private static final int GAP = 1;

        static Columns fitting(int totalWidth) {
            int timeWidth = fitsAfterTitle(totalWidth, TIME_WIDTH) ? TIME_WIDTH : 0;
            int statusWidth = fitsAfterTitle(totalWidth, TIME_WIDTH + STATUS_WIDTH) ? STATUS_WIDTH - GAP : 0;
            int roomForProject = totalWidth - MARKER_WIDTH - MIN_TITLE_WIDTH - TIME_WIDTH - STATUS_WIDTH - GAP;
            int projectWidth = statusWidth > 0 && roomForProject >= MIN_PROJECT_WIDTH
                    ? Math.min(MAX_PROJECT_WIDTH, Math.max(MIN_PROJECT_WIDTH, (totalWidth - MARKER_WIDTH) / 4))
                    : 0;

            int timeStart = totalWidth - timeWidth;
            int statusStart = timeStart - (statusWidth > 0 ? STATUS_WIDTH : 0);
            int projectStart = statusStart - (projectWidth > 0 ? projectWidth + GAP : 0);
            int titleWidth = Math.max(0, projectStart - MARKER_WIDTH - GAP);
            return new Columns(MARKER_WIDTH, titleWidth, projectStart, projectWidth, statusStart, statusWidth, timeStart, timeWidth);
        }

        private static boolean fitsAfterTitle(int totalWidth, int columnsWidth) {
            return totalWidth >= MARKER_WIDTH + MIN_TITLE_WIDTH + columnsWidth;
        }
    }
}
