package io.github.nilshb.hangar.ui;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;
import com.googlecode.lanterna.terminal.Terminal;
import io.github.nilshb.hangar.launch.InterruptShield;
import io.github.nilshb.hangar.launch.ResumeCommand;
import io.github.nilshb.hangar.launch.SessionLauncher;
import io.github.nilshb.hangar.launch.TerminalHandover;
import io.github.nilshb.hangar.session.Session;
import io.github.nilshb.hangar.session.SessionRenamer;
import io.github.nilshb.hangar.session.SessionRepository;
import io.github.nilshb.hangar.session.SessionTrash;
import io.github.nilshb.hangar.tab.TabMarker;
import io.github.nilshb.hangar.tab.TtyLocator;
import io.github.nilshb.hangar.tab.TtyWriter;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public final class SessionListScreen implements TerminalHandover {

    private static final Duration REFRESH_INTERVAL = Duration.ofSeconds(2);
    private static final Duration INPUT_POLL_INTERVAL = Duration.ofMillis(40);
    private static final int PAGE_SIZE = 10;

    private final SessionRepository repository;
    private final SessionRenamer renamer;
    private final SessionTrash trash;
    private final SessionLauncher launcher;
    private final SessionListView view = new SessionListView();
    private final SessionListRenderer listRenderer = new SessionListRenderer();
    private final OverlayRenderer overlayRenderer = new OverlayRenderer();
    private final TtyLocator ttyLocator = TtyLocator.onThisMachine();
    private final TabMarker tabMarker = new TabMarker(TtyWriter.toDevice());

    private Terminal terminal;
    private Screen screen;
    private Mode mode = new Mode.Browsing();
    private Optional<StatusMessage> status = Optional.empty();
    private Instant nextRefresh = Instant.MIN;
    private boolean redrawCompletely;
    private boolean running = true;

    public SessionListScreen(SessionRepository repository, SessionRenamer renamer, SessionTrash trash, SessionLauncher launcher) {
        this.repository = repository;
        this.renamer = renamer;
        this.trash = trash;
        this.launcher = launcher;
    }

    public void run() throws IOException, InterruptedException {
        openScreen();
        try {
            runEventLoop();
        } finally {
            tabMarker.restoreAll();
            closeScreen();
        }
    }

    @Override
    public void runInForeground(ProcessBuilder process) throws IOException, InterruptedException {
        tabMarker.restoreAll();
        closeScreen();
        try (InterruptShield ignored = InterruptShield.raise()) {
            process.start().waitFor();
        } finally {
            openScreen();
            nextRefresh = Instant.MIN;
        }
    }

    private void openScreen() throws IOException {
        terminal = new DefaultTerminalFactory().setForceTextTerminal(true).createTerminal();
        screen = new TerminalScreen(terminal);
        screen.startScreen();
        screen.setCursorPosition(null);
        redrawCompletely = true;
    }

    private void closeScreen() throws IOException {
        screen.stopScreen();
        terminal.close();
    }

    private void runEventLoop() throws IOException, InterruptedException {
        while (running) {
            tabMarker.restoreDue(Instant.now());
            boolean changed = refreshSessionsIfDue();
            changed |= handlePendingKeys();
            changed |= screen.doResizeIfNecessary() != null;
            if (changed) {
                draw();
            } else {
                Thread.sleep(INPUT_POLL_INTERVAL);
            }
        }
    }

    private boolean refreshSessionsIfDue() {
        Instant now = Instant.now();
        if (now.isBefore(nextRefresh)) {
            return false;
        }
        view.replaceSessionsKeepingSelection(repository.findAllOrderedActiveFirst());
        nextRefresh = now.plus(REFRESH_INTERVAL);
        return true;
    }

    private boolean handlePendingKeys() throws IOException, InterruptedException {
        boolean handledAny = false;
        KeyStroke key;
        while (running && (key = screen.pollInput()) != null) {
            handle(key);
            handledAny = true;
        }
        return handledAny;
    }

    private void handle(KeyStroke key) throws InterruptedException {
        switch (mode) {
            case Mode.Browsing browsing -> handleBrowsingKey(key);
            case Mode.Searching searching -> handleSearchKey(searching.input(), key);
            case Mode.ChoosingAction choosing -> handleActionMenuKey(choosing.menu(), key);
            case Mode.Renaming renaming -> handleRenameKey(renaming, key);
            case Mode.ConfirmingDelete deleting -> handleDeleteConfirmationKey(deleting.session(), key);
        }
    }

    private void handleBrowsingKey(KeyStroke key) {
        switch (key.getKeyType()) {
            case ArrowUp -> view.moveSelection(-1);
            case ArrowDown -> view.moveSelection(1);
            case PageUp -> view.moveSelection(-PAGE_SIZE);
            case PageDown -> view.moveSelection(PAGE_SIZE);
            case Home -> view.selectFirst();
            case End -> view.selectLast();
            case Enter -> view.selected().ifPresent(session -> mode = new Mode.ChoosingAction(new ActionMenu(session)));
            case Escape -> view.clearSearch();
            case EOF -> running = false;
            case Character -> handleBrowsingCharacter(key.getCharacter());
            default -> {
            }
        }
    }

    private void handleBrowsingCharacter(char character) {
        switch (character) {
            case 'q' -> running = false;
            case 'k' -> view.moveSelection(-1);
            case 'j' -> view.moveSelection(1);
            case 'g' -> view.selectFirst();
            case 'G' -> view.selectLast();
            case 'f', '/' -> mode = new Mode.Searching(new TextInput(view.query().text()));
            default -> {
            }
        }
    }

    private void handleSearchKey(TextInput input, KeyStroke key) {
        switch (key.getKeyType()) {
            case ArrowUp -> view.moveSelection(-1);
            case ArrowDown -> view.moveSelection(1);
            case PageUp -> view.moveSelection(-PAGE_SIZE);
            case PageDown -> view.moveSelection(PAGE_SIZE);
            case Escape -> {
                view.clearSearch();
                mode = new Mode.Browsing();
            }
            case Enter -> view.selected().ifPresent(session -> mode = new Mode.ChoosingAction(new ActionMenu(session)));
            case Backspace -> {
                input.deleteLastCharacter();
                view.search(new SearchQuery(input.text()));
            }
            case Character -> {
                input.type(key.getCharacter());
                view.search(new SearchQuery(input.text()));
            }
            default -> {
            }
        }
    }

    private void handleActionMenuKey(ActionMenu menu, KeyStroke key) throws InterruptedException {
        switch (key.getKeyType()) {
            case ArrowUp -> menu.moveSelection(-1);
            case ArrowDown -> menu.moveSelection(1);
            case Escape -> mode = new Mode.Browsing();
            case Enter -> {
                if (menu.selectedAction().isPresent()) {
                    perform(menu.selectedAction().get(), menu.session());
                }
            }
            case Character -> {
                switch (key.getCharacter()) {
                    case 'k' -> menu.moveSelection(-1);
                    case 'j' -> menu.moveSelection(1);
                    case 'q' -> mode = new Mode.Browsing();
                    default -> {
                    }
                }
            }
            default -> {
            }
        }
    }

    private void perform(SessionAction action, Session session) throws InterruptedException {
        switch (action) {
            case RESUME -> resume(session);
            case RENAME -> mode = new Mode.Renaming(session, new TextInput());
            case DELETE -> mode = new Mode.ConfirmingDelete(session);
            case SHOW_TAB -> showTab(session);
        }
    }

    private void showTab(Session session) {
        mode = new Mode.Browsing();
        try {
            tabMarker.mark(ttyLocator.ttyOf(session.pid().orElseThrow()), session.title(), Instant.now());
            showInfo("Marked the tab of \"" + session.title() + "\"");
        } catch (IOException | RuntimeException e) {
            showError("Show tab failed: " + e.getMessage());
        }
    }

    private void resume(Session session) throws InterruptedException {
        mode = new Mode.Browsing();
        try {
            launcher.launch(ResumeCommand.forSession(session), this);
            showInfo("Back from \"" + session.title() + "\"");
        } catch (IOException e) {
            showError("Resume failed: " + e.getMessage());
        }
    }

    private void handleRenameKey(Mode.Renaming renaming, KeyStroke key) {
        switch (key.getKeyType()) {
            case Escape -> mode = new Mode.Browsing();
            case Enter -> rename(renaming.session(), renaming.input().text());
            case Backspace -> renaming.input().deleteLastCharacter();
            case Character -> renaming.input().type(key.getCharacter());
            default -> {
            }
        }
    }

    private void rename(Session session, String newTitle) {
        if (newTitle.isBlank()) {
            showError("Name cannot be empty");
            return;
        }
        mode = new Mode.Browsing();
        try {
            renamer.rename(session, newTitle);
            nextRefresh = Instant.MIN;
            showInfo("Renamed to: " + newTitle.strip());
        } catch (IOException | RuntimeException e) {
            showError("Rename failed: " + e.getMessage());
        }
    }

    private void handleDeleteConfirmationKey(Session session, KeyStroke key) {
        switch (key.getKeyType()) {
            case Escape -> mode = new Mode.Browsing();
            case Character -> {
                switch (Character.toLowerCase(key.getCharacter())) {
                    case 'y' -> delete(session);
                    case 'n', 'q' -> mode = new Mode.Browsing();
                    default -> {
                    }
                }
            }
            default -> {
            }
        }
    }

    private void delete(Session session) {
        mode = new Mode.Browsing();
        try {
            Path trashDir = trash.moveToTrash(session);
            nextRefresh = Instant.MIN;
            showInfo("Moved to " + trashDir);
        } catch (IOException | RuntimeException e) {
            showError("Delete failed: " + e.getMessage());
        }
    }

    private void showInfo(String text) {
        status = Optional.of(StatusMessage.info(text, Instant.now()));
    }

    private void showError(String text) {
        status = Optional.of(StatusMessage.error(text, Instant.now()));
    }

    private void draw() throws IOException {
        TerminalSize size = screen.getTerminalSize();
        view.scrollToKeepSelectionVisible(SessionListRenderer.visibleListRows(size));
        var graphics = screen.newTextGraphics();
        listRenderer.render(graphics, size, view, Instant.now(), status, mode instanceof Mode.Searching);
        overlayRenderer.render(graphics, size, mode, trash.trashRoot());
        screen.refresh(redrawCompletely ? Screen.RefreshType.COMPLETE : Screen.RefreshType.AUTOMATIC);
        redrawCompletely = false;
    }
}
