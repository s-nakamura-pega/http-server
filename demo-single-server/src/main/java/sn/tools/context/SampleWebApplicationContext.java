package sn.tools.context;

import sn.tools.http.context.WebApplicationContext;

public class SampleWebApplicationContext implements WebApplicationContext {

    @Override
    public String basePath() {
        return "/sample";
    }

}
