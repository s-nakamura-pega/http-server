package sn.tools.context;

import java.nio.file.Path;

import sn.tools.http.context.WebApplicationContext;

public class SampleWebApplicationContext implements WebApplicationContext {

    private Path serverResourcesPath;

    @Override
    public void setServerResourcesPath(Path serverResourcesPath) {
        this.serverResourcesPath = serverResourcesPath;
    }

    @Override
    public String basePath() {
        return "/sample";
    }

    @Override
    public Path getApplicationResourcesPath() {
        return serverResourcesPath;
    }

}
