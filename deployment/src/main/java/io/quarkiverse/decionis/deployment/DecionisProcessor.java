package io.quarkiverse.decionis.deployment;

import io.quarkiverse.decionis.runtime.DecionisClients;
import io.quarkiverse.decionis.runtime.DecionisGate;
import io.quarkiverse.decionis.runtime.DecionisGateInterceptor;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.AdditionalIndexedClassesBuildItem;
import io.quarkus.deployment.builditem.FeatureBuildItem;

class DecionisProcessor {
    private static final String FEATURE = "decionis";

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
}
