package it.c;

import be.imgn.inject.Inject;

/** An injectable bean in a module without module-info.java, so the plugin generates the descriptor. */
public class Gizmo {
    @Inject
    public Gizmo() {}
}
