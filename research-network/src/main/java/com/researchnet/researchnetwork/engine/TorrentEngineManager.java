
        package com.researchnet.researchnetwork.engine;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.libtorrent4j.SessionManager;
import org.libtorrent4j.Sha1Hash;
import org.libtorrent4j.TorrentHandle;
import org.libtorrent4j.TorrentInfo;
import org.libtorrent4j.TorrentStatus;
import org.libtorrent4j.swig.torrent_flags_t;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class TorrentEngineManager {

    private static final Logger logger =
            LoggerFactory.getLogger(TorrentEngineManager.class);

    private final SessionManager sessionManager = new SessionManager();

    @PostConstruct
    public void start() {
        sessionManager.start();
        sessionManager.startDht();

        logger.info("BitTorrent engine started: {}", sessionManager.isRunning());
    }

    public void download(String magnetLink, File saveDirectory) {
        if (!sessionManager.isRunning()) {
            throw new IllegalStateException(
                    "BitTorrent engine is not running"
            );
        }

        ensureSaveDirectory(saveDirectory);

        sessionManager.download(
                magnetLink,
                saveDirectory,
                new torrent_flags_t()
        );
    }

    public void downloadTorrentFile(
            File torrentFile,
            String expectedInfoHash,
            File saveDirectory) {
        if (!sessionManager.isRunning()) {
            throw new IllegalStateException(
                    "BitTorrent engine is not running"
            );
        }

        if (!torrentFile.isFile()) {
            throw new IllegalArgumentException(
                    "Torrent metadata file does not exist: "
                            + torrentFile.getAbsolutePath()
            );
        }

        TorrentInfo torrentInfo = new TorrentInfo(torrentFile);
        String actualInfoHash = torrentInfo.infoHash().toHex();

        if (!actualInfoHash.equalsIgnoreCase(expectedInfoHash)) {
            throw new IllegalArgumentException(
                    "Torrent metadata info hash does not match registered hash"
            );
        }

        if (findHandle(actualInfoHash) != null) {
            return;
        }

        ensureSaveDirectory(saveDirectory);
        sessionManager.download(torrentInfo, saveDirectory);
    }

    public boolean torrentFileMatches(File torrentFile, String infoHash) {
        if (!torrentFile.isFile()) {
            return false;
        }

        return new TorrentInfo(torrentFile)
                .infoHash()
                .toHex()
                .equalsIgnoreCase(infoHash);
    }


    public Map<String, Object> getTorrentStatus(String infoHash) {
        TorrentHandle handle = findRequiredHandle(infoHash);
        TorrentStatus status = handle.status();
        String torrentState = status.state().toString();

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("infoHash", infoHash.toLowerCase());
        result.put("torrentState", torrentState);
        result.put("name", status.name());
        result.put("progressPercent", status.progress() * 100.0);
        result.put("downloadedBytes", status.totalWantedDone());
        result.put("totalBytes", status.totalWanted());
        result.put("downloadRateBytesPerSecond", status.downloadRate());
        result.put("uploadRateBytesPerSecond", status.uploadRate());
        result.put("connectedPeers", status.numPeers());
        result.put("connectedSeeds", status.numSeeds());
        result.put("seeding", status.isSeeding());
        result.put("finished", status.isFinished());
        result.put("verifiedPieceCount", status.verifiedPieces().count());
        result.put("pieceCount", status.verifiedPieces().size());

        boolean metadataAvailable =
            status.totalWanted() > 0;
        boolean checking = torrentState
            .toUpperCase()
            .contains("CHECKING");

        result.put("metadataAvailable", metadataAvailable);

        result.put(
                "status",
                !metadataAvailable
                        ? "WAITING_FOR_METADATA"
                    : checking
                    ? "CHECKING"
                        : status.isFinished()
                        ? "COMPLETED"
                        : "DOWNLOADING"
        );

        return result;
    }


    public void pauseTorrent(String infoHash) {
        findRequiredHandle(infoHash).pause();
    }

    public void resumeTorrent(String infoHash) {
        findRequiredHandle(infoHash).resume();
    }

    public void removeTorrent(String infoHash) {
        TorrentHandle handle = findRequiredHandle(infoHash);

        // Remove the torrent from the session.
        // Downloaded files are not intentionally deleted here.
        sessionManager.remove(handle);
    }

    public boolean isTorrentActive(String infoHash) {
        return findHandle(infoHash) != null;
    }

    private TorrentHandle findRequiredHandle(String infoHash) {
        if (infoHash == null ||
                !infoHash.matches("(?i)^[a-f0-9]{40}$")) {
            throw new IllegalArgumentException(
                    "Info hash must contain exactly 40 hexadecimal characters"
            );
        }

        TorrentHandle handle = findHandle(infoHash);

        if (handle == null || !handle.isValid()) {
            throw new IllegalArgumentException(
                    "Torrent not found in the active session: " + infoHash
            );
        }

        return handle;
    }

    private TorrentHandle findHandle(String infoHash) {
        Sha1Hash hash = Sha1Hash.parseHex(infoHash);
        TorrentHandle handle = sessionManager.find(hash);

        if (handle == null || !handle.isValid()) {
            return null;
        }

        return handle;
    }

    private void ensureSaveDirectory(File saveDirectory) {
        if (!saveDirectory.exists() && !saveDirectory.mkdirs()) {
            throw new IllegalStateException(
                    "Could not create download directory"
            );
        }
    }

    public Map<String, Object> getStatus() {
        return Map.of(
                "engineRunning", sessionManager.isRunning(),
                "dhtRunning", sessionManager.isDhtRunning(),
                "dhtNodes", sessionManager.dhtNodes(),
                "downloadRateBytesPerSecond", sessionManager.downloadRate(),
                "uploadRateBytesPerSecond", sessionManager.uploadRate()
        );
    }

    @PreDestroy
    public void stop() {
        if (sessionManager.isRunning()) {
            sessionManager.stop();
        }

        logger.info("BitTorrent engine stopped");
    }
}
