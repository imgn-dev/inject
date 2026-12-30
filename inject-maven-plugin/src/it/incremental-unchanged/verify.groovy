import java.lang.module.ModuleDescriptor

// The first build copied the class files it wrote to target/snapshot; the second build ran without any change.
// Each class file must still have the content and the modification time the first build gave it.
def unchanged = { String module, String path ->
    File file = new File(basedir, "${module}/target/classes/${path}")
    File snapshot = new File(basedir, "${module}/target/snapshot/${path}")
    assert snapshot.isFile() : "the first build did not snapshot ${module}/${path}"
    assert file.bytes == snapshot.bytes : "the second build changed the content of ${module}/${path}"
    // The snapshot was copied after the first build wrote the file: a newer file was written by the second build.
    assert file.lastModified() <= snapshot.lastModified() : "the second build rewrote ${module}/${path}"
}

unchanged('a', 'module-info.class')
unchanged('b', 'module-info.class')
unchanged('b', 'it/b/Gadget.class')
unchanged('c', 'module-info.class')

ModuleDescriptor descriptor = new File(basedir, 'a/target/classes/module-info.class').withInputStream {
    ModuleDescriptor.read(it)
}
def factory = descriptor.provides().find { it.service() == 'be.imgn.inject.context.Factory' }
assert factory?.providers() == ['it.a.$Widget$$Factory'] : "unexpected provides ${descriptor.provides()}"

return true
