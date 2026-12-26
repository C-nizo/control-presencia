package software.ulpgc.presence.infrastructure;

import io.javalin.Javalin;

public class Main {

    static void main(String[] args) {
        int port = Integer.parseInt(args[0]);
        String nodeId = args[1];
        createApp(nodeId).start(port);
    }

    static Javalin createApp(String nodeId) {
        return Javalin.create(config -> {
            config.routes.before(context -> context.header("X-Node", nodeId));
            config.routes.get("/health", context -> context.result("OK"));
        });
    }
}
