package sn.tools.system;

import java.nio.file.Path;
import java.nio.file.Paths;
import sn.tools.http.server.HttpServerController;

public class Main {
    public static void main(String[] args) {
        Path propertiesPath;
        if (args != null && args.length > 0) {
            String firstArg = args[0];
            String[] argsWithoutFirstArg = new String[args.length - 1];
            for (int i = 1; i < args.length; i++) {
                argsWithoutFirstArg[i - 1] = args[i];
            }
            propertiesPath = Paths.get(firstArg, argsWithoutFirstArg);
        } else {
            propertiesPath = Paths.get("configs", "properties", "server.properties");
        }
        HttpServerController controller = new HttpServerController(propertiesPath);
        Runtime.getRuntime().addShutdownHook(new Thread(controller::stop));
        controller.start();
    }

}