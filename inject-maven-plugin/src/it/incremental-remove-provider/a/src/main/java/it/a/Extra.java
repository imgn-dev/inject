package it.a;

import be.imgn.inject.Inject;

/** A second injectable bean, whose source the second build deletes. */
public class Extra {
    @Inject
    public Extra() {}
}
