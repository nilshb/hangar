# Hangar

[![Build](https://github.com/nilshb/hangar/actions/workflows/build.yml/badge.svg)](https://github.com/nilshb/hangar/actions/workflows/build.yml)
[![Version](https://img.shields.io/github/v/release/nilshb/hangar?label=version)](https://github.com/nilshb/hangar/releases)

*Session hangar for Claude Code*

A terminal app that lists all your Claude Code sessions. Active sessions are at the top, and the rest are sorted by when they were last used. From the list you can resume, rename, delete and search sessions.

```
 ✻ Session hangar for Claude Code          2 active · 69 total

    TITLE                     PROJECT       STATUS   LAST USED
▌ ● fix-login-redirect        webshop       busy     now
  ● refactor-parser           webshop       idle     16 min ago
  ○ Sales report from the…    webshop                3 h ago
```

## Requirements

- Java 25
- Maven

## Build and run

```sh
./build.sh   # builds target/hangar.jar and runs the tests
./run.sh     # starts the app, building it first if the jar is missing
```

## Keys

| Key | Action |
|---|---|
| ↑/↓, `j`/`k`, PgUp/PgDn | Navigate |
| `g`/`G`, Home/End | Jump to top or bottom |
| Enter | Open the session's actions: Resume, Rename, Delete, or Show tab for a running session |
| `f` or `/` | Search. The list narrows as you type |
| Esc | Close the menu or clear the search |
| `q` | Quit |

Running sessions cannot be resumed, renamed or deleted from Hangar. Their menu shows the summary and one action, **Show tab**.

## Show tab

Show tab helps you find the terminal tab where a running session lives. Hangar sets that tab's title to `👉 <session title>` for 4 seconds, then puts the old title back.

It writes the title sequences straight to the session's terminal (`/dev/pts/N`, found through `/proc`), so it only works on Linux. Restoring the old title uses the xterm title stack, which VTE-based terminals such as Ptyxis and GNOME Terminal support. Terminals without it keep the 👉 title until Claude sets a new one. Inside tmux or zellij the title ends up on the multiplexer's pane instead.

## Resume

Hangar hands the terminal to `claude --resume <id>` in the session's project directory and comes back when Claude exits.

## Data

Hangar reads Claude Code's files in `~/.claude`:

- `projects/<project>/<session-id>.jsonl`: every session, with title, directory and latest prompt
- `sessions/<pid>.json`: running sessions. A session only counts as active if its process is alive.

**Rename** appends a `custom-title` line to the session's `.jsonl`, in the same format that `/rename` uses.
**Delete** moves the session's files to `~/.claude/hangar-trash/<timestamp>-<id>/`, keeping their original paths. Nothing is deleted permanently.

> The format of these files is not documented by Anthropic and may change when Claude Code is updated.

## License

MIT. See [LICENSE](LICENSE).
