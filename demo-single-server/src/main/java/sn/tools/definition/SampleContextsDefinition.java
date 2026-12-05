package sn.tools.definition;

import java.util.List;

import sn.tools.context.SampleApplicationContext;
import sn.tools.context.SampleWebApplicationContext;
import sn.tools.http.context.ApplicationContext;

public class SampleContextsDefinition {

    public static List<ApplicationContext> getContextList() {
        return List.of(new SampleApplicationContext(), new SampleWebApplicationContext());
    }

}
