package io.quarkiverse.decionis.deployment;

import java.util.HashSet;
import java.util.Set;

import org.jboss.jandex.AnnotationInstance;
import org.jboss.jandex.DotName;
import org.jboss.jandex.MethodInfo;

import io.quarkiverse.decionis.runtime.DecionisArgument;
import io.quarkiverse.decionis.runtime.DecionisClients;
import io.quarkiverse.decionis.runtime.DecionisGate;
import io.quarkiverse.decionis.runtime.DecionisGateInterceptor;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.arc.deployment.ValidationPhaseBuildItem.ValidationErrorBuildItem;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.AdditionalIndexedClassesBuildItem;
import io.quarkus.deployment.builditem.CombinedIndexBuildItem;
import io.quarkus.deployment.builditem.FeatureBuildItem;

class DecionisProcessor {
    private static final String FEATURE = "decionis";
    private static final DotName GATE = DotName.createSimple(DecionisGate.class.getName());
    private static final DotName ARGUMENT = DotName.createSimple(DecionisArgument.class.getName());
    /** The action's own name, and the names the SDK reads as the organization that decides. */
    private static final Set<String> RESERVED = Set.of("type", "org_id", "orgId");

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem(FEATURE);
    }

    @BuildStep
    AdditionalIndexedClassesBuildItem gateBinding() {
        return new AdditionalIndexedClassesBuildItem(DecionisGate.class.getName());
    }

    @BuildStep
    AdditionalBeanBuildItem beans() {
        return AdditionalBeanBuildItem.builder()
                .addBeanClasses(DecionisClients.class, DecionisGateInterceptor.class)
                .setUnremovable()
                .build();
    }

    /** Refuses a build where {@code @DecionisArgument} would be ignored, or would replace a request field. */
    @BuildStep
    void validateArguments(CombinedIndexBuildItem index, BuildProducer<ValidationErrorBuildItem> errors) {
        Set<String> seen = new HashSet<>();
        for (AnnotationInstance argument : index.getIndex().getAnnotations(ARGUMENT)) {
            MethodInfo method = argument.target().asMethodParameter().method();
            String where = method.declaringClass().name() + "#" + method.name();
            String name = argument.value().asString();
            if (!method.hasDeclaredAnnotation(GATE) && !method.declaringClass().hasDeclaredAnnotation(GATE)) {
                errors.produce(error("@DecionisArgument on " + where + " does nothing without @DecionisGate"));
            }
            if (name.isBlank() || RESERVED.contains(name)) {
                errors.produce(error("@DecionisArgument name \"" + name + "\" on " + where + " is blank or reserved"));
            }
            if (!seen.add(method.declaringClass().name() + "." + method + "/" + name)) {
                errors.produce(error("@DecionisArgument name \"" + name + "\" is used twice on " + where));
            }
        }
    }

    private static ValidationErrorBuildItem error(String message) {
        return new ValidationErrorBuildItem(new IllegalStateException(message));
    }
}
