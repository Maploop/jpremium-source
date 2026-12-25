package ir.mineheaven.caldrex.proxy.api;

import java.util.Objects;

public class CaldrexApi {
    private static App app;

    public static App getApp() {
        if (Objects.isNull(app)) {
            throw new IllegalStateException("App is not initialized yet!");
        } else {
            return app;
        }
    }

    public static synchronized void setApp(App newApp) {
        if (Objects.nonNull(app)) {
            throw new IllegalStateException("App is already initialized!");
        } else {
            app = newApp;
        }
    }
}
