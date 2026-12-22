package io.xh.app

import io.xh.hoist.test.HoistAssertions
import org.springframework.core.io.support.PathMatchingResourcePatternResolver
import org.springframework.core.type.classreading.CachingMetadataReaderFactory
import spock.lang.Specification

import java.lang.reflect.Modifier

/**
 * Hoist denies any controller action that lacks an access annotation on its method or class, but
 * nothing flags a missing one at startup. This spec checks every controller in the app.
 */
class ControllerSecuritySpec extends Specification {

    def '#controller.simpleName has all actions secured'() {
        expect:
        HoistAssertions.assertAllActionsSecured(controller)

        where:
        controller << controllerClasses
    }

    /** All concrete classes named *Controller in this package and below, found on the classpath. */
    static List<Class> getControllerClasses() {
        def resolver = new PathMatchingResourcePatternResolver(),
            readers = new CachingMetadataReaderFactory(resolver),
            path = ControllerSecuritySpec.package.name.replace('.', '/')

        resolver.getResources("classpath*:$path/**/*Controller.class")
            .collect { readers.getMetadataReader(it).classMetadata.className }
            .unique()
            .sort()
            .collect { Class.forName(it) }
            .findAll { !Modifier.isAbstract(it.modifiers) && !it.isInterface() }
    }
}
