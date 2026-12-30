package it.b;

import it.a.Widget;

/** Uses a class of module a, so that b compiles against it. */
public class Gadget {
    private final Widget widget = new Widget();

    /** {@return the widget of module a} */
    public Widget widget() {
        return widget;
    }
}
