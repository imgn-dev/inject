package it.a;

import be.imgn.inject.Inject;

/** A second injectable bean, whose factory the second build adds. */
public class Extra {
    @Inject
    public Extra() {}
}
