package com.researchnet.researchnetwork;

import com.researchnet.researchnetwork.engine.TorrentEngineManager;
import com.researchnet.researchnetwork.entity.TorrentRecord;
import com.researchnet.researchnetwork.repository.TorrentRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TorrentRestartRecoveryIntegrationTest {

    private static final String INFO_HASH =
            "5fa866e01b6d440bd603f30457de0e90c66b8911";
    private static final String MAGNET_LINK =
            "magnet:?xt=urn:btih:" + INFO_HASH;

    @Test
    void persistedTorrentRestoresAfterApplicationContextRestart(
            @TempDir Path temporaryDirectory) {
        Path databasePath = temporaryDirectory.resolve("restart-database");
        Path downloadPath = temporaryDirectory.resolve("downloads");
        Path torrentFile = Path.of("gen_signed_20190709_archive.torrent")
                .toAbsolutePath()
                .normalize();

        try (ConfigurableApplicationContext firstContext = startContext(
                databasePath, downloadPath, torrentFile)) {
            TorrentRecordRepository repository = firstContext.getBean(
                    TorrentRecordRepository.class);
            repository.saveAndFlush(new TorrentRecord(
                    INFO_HASH,
                    MAGNET_LINK,
                    downloadPath.toAbsolutePath().toString(),
                    "test-research-user"));

            assertTrue(repository.existsById(INFO_HASH));
        }

        try (ConfigurableApplicationContext restartedContext = startContext(
                databasePath, downloadPath, torrentFile)) {
            TorrentRecordRepository repository = restartedContext.getBean(
                    TorrentRecordRepository.class);
            TorrentEngineManager engineManager = restartedContext.getBean(
                    TorrentEngineManager.class);

            assertEquals(MAGNET_LINK, repository.findById(INFO_HASH)
                    .orElseThrow()
                    .getMagnetLink());
            assertEquals("test-research-user", repository.findById(INFO_HASH)
                    .orElseThrow()
                    .getOwnerUsername());
            assertTrue(engineManager.isTorrentActive(INFO_HASH));
        }
    }

    private ConfigurableApplicationContext startContext(
            Path databasePath,
            Path downloadPath,
            Path torrentFile) {
        String databaseUrl = "jdbc:h2:file:"
                + databasePath.toAbsolutePath().toString().replace('\\', '/');

        return new SpringApplicationBuilder(ResearchNetworkApplication.class)
                .web(WebApplicationType.NONE)
                .run(
                        "--spring.datasource.url=" + databaseUrl,
                        "--spring.datasource.driver-class-name=org.h2.Driver",
                        "--spring.datasource.username=sa",
                        "--spring.datasource.password=",
                        "--spring.jpa.hibernate.ddl-auto=update",
                        "--spring.jpa.open-in-view=false",
                        "--spring.main.banner-mode=off",
                        "--research-network.security.username=test-research-user",
                        "--research-network.security.password=test-only-password",
                        "--research-network.download-dir=" + downloadPath,
                        "--research-network.torrent-file=" + torrentFile);
    }
}