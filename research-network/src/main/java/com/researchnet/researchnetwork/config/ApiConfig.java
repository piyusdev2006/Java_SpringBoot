package com.researchnet.researchnetwork.config;

import org.springdoc.core.customizers.Customizers;
import org.springdoc.core.models.GroupedSwaggerResources;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;

@Configuration
@Profile("!test") // Activate in dev and prod, not in test
public class ApiConfig {

    @Value("${springdoc.api.keeper.enabled:true}")
    private boolean apiKeeperEnabled;

    @Bean
    public GroupedSwaggerResources customGroupedSwaggerResources() {
        return new GroupedSwaggerResources(List.of(
                org.springdoc.core.SwaggerResourcesProvider.from(HealthController.class),
                org.springdoc.core.SwaggerResourcesProvider.from(TorrentController.class)
        ));
    }

    @Bean
    public Customizers$$NodeBundlerConfigurer apiKeeperConfigurer() {
        return Customizers$$NodeBundlerConfigurer.builder()
                .withTitle("Research Network API")
                .withDescription("Decentralized Research Sharing Network - BitTorrent API")
                .withVersion("1.0.0")
                .withContact("Research Network Team")
                .withLicense("MIT", "https://opensource.org/licenses/MIT")
                .build();
    }
}