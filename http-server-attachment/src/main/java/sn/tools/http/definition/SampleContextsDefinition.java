package sn.tools.http.definition;

import java.util.List;

import sn.tools.http.context.ApplicationContext;
import sn.tools.http.context.SampleApplicationContext;

public class SampleContextsDefinition {

    public static List<ApplicationContext> getContextList() {
        return List.of(new SampleApplicationContext());
    }

}
