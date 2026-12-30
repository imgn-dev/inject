package it.a;

import be.imgn.inject.Inject;

/** An injectable bean, so the processor generates a factory the plugin must register. */
public class Widget {
    @Inject
    public Widget() {}
}
