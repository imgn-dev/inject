import java.lang.module.ModuleDescriptor

// The second build ran after a bean was added to module a, without clean: the descriptor must provide exactly the current
// factories.
assert new File(basedir, 'a/target/classes/it/a/Widget.class').isFile() : 'module a was not compiled'

ModuleDescriptor descriptor = new File(basedir, 'a/target/classes/module-info.class').withInputStream {
    ModuleDescriptor.read(it)
}
def factory = descriptor.provides().find { it.service() == 'be.imgn.inject.context.Factory' }
assert factory?.providers() == ['it.a.$Extra$$Factory', 'it.a.$Widget$$Factory'] : "unexpected provides ${descriptor.provides()}"

def services = new File(basedir, 'a/target/classes/META-INF/services/be.imgn.inject.context.Factory').readLines()
assert services == ['it.a.$Extra$$Factory', 'it.a.$Widget$$Factory'] : "unexpected service file ${services}"

assert new File(basedir, 'b/target/classes/it/b/Gadget.class').isFile() : 'module b was not compiled'

return true
