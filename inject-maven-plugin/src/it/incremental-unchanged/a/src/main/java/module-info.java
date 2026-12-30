// Declares no `provides` clause: the inject-maven-plugin adds it to the compiled descriptor.
module it.a {
    requires be.imgn.inject;
    exports it.a;
}
