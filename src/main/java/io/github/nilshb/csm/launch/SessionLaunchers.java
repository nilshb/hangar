package io.github.nilshb.csm.launch;

import java.util.Map;

public final class SessionLaunchers {

    private SessionLaunchers() {
    }

    public static SessionLauncher forEnvironment(Map<String, String> environment) {
        return isInsideZellij(environment) ? new ZellijTabLauncher() : new InTerminalLauncher();
    }

    private static boolean isInsideZellij(Map<String, String> environment) {
        return environment.containsKey("ZELLIJ");
    }
}
