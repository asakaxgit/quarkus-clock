package io.quarkiverse.clock.deployment;

import io.quarkiverse.clock.devui.ClockJsonRpcService;
import io.quarkus.deployment.IsDevelopment;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.devui.spi.JsonRPCProvidersBuildItem;
import io.quarkus.devui.spi.page.CardPageBuildItem;
import io.quarkus.devui.spi.page.Page;

class ClockDevUIProcessor {

    @BuildStep(onlyIf = IsDevelopment.class)
    CardPageBuildItem cardPage() {
        CardPageBuildItem card = new CardPageBuildItem();
        card.addPage(Page.webComponentPageBuilder()
                .title("Clock")
                .icon("font-awesome-solid:clock")
                .componentLink("qwc-clock.js")
                .dynamicLabelJsonRPCMethodName("getTypeLabel"));
        return card;
    }

    @BuildStep(onlyIf = IsDevelopment.class)
    JsonRPCProvidersBuildItem jsonRpcProviders() {
        return new JsonRPCProvidersBuildItem(ClockJsonRpcService.class);
    }
}
