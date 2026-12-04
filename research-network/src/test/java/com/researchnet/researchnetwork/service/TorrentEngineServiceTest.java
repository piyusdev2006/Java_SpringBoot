package com.researchnet.researchnetwork.service;

import com.researchnet.researchnetwork.engine.TorrentEngineManager;
import com.researchnet.researchnetwork.entity.TorrentRecord;
import com.researchnet.researchnetwork.exception.TorrentConflictException;
import com.researchnet.researchnetwork.exception.TorrentNotFoundException;
import com.researchnet.researchnetwork.repository.TorrentRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TorrentEngineServiceTest {

    private static final String INFO_HASH =
            "0123456789abcdef0123456789abcdef01234567";
    private static final String MAGNET_LINK =
            "magnet:?xt=urn:btih:" + INFO_HASH;
        private static final String OWNER = "research-owner";

    private TorrentEngineManager engineManager;
    private TorrentRecordRepository repository;
    private TorrentEngineService service;

    @BeforeEach
    void setUp() {
        engineManager = mock(TorrentEngineManager.class);
        repository = mock(TorrentRecordRepository.class);
        service = new TorrentEngineService(
                engineManager,
                repository,
                Path.of("target", "test-downloads").toString(),
                "",
                OWNER);
    }

    @Test
    void registersAndStartsNewMagnet() {
        when(repository.findById(INFO_HASH)).thenReturn(Optional.empty());

        var response = service.download(MAGNET_LINK, OWNER);

        assertEquals(INFO_HASH, response.get("infoHash"));
        verify(repository).save(org.mockito.ArgumentMatchers.argThat(
                record -> OWNER.equals(record.getOwnerUsername())));
        verify(engineManager).download(any(String.class), any());
        verify(repository).save(any(TorrentRecord.class));
    }

    @Test
    void acceptsBase32BtihAfterOtherMagnetParameters() {
        String base32Magnet = "magnet:?dn=research-file&xt=urn:btih:"
                + "AERUKZ4JVPG66AJDIVTYTK6N54ASGRLH";
        when(repository.findById(INFO_HASH)).thenReturn(Optional.empty());

        var response = service.download(base32Magnet, OWNER);

        assertEquals(INFO_HASH, response.get("infoHash"));
        verify(repository).findById(INFO_HASH);
        verify(engineManager).download(
                base32Magnet,
                Path.of("target", "test-downloads")
                        .toAbsolutePath()
                        .normalize()
                        .toFile());
    }

    @Test
    void duplicateMagnetDoesNotStartAnotherDownload() {
        TorrentRecord existing = new TorrentRecord(
                INFO_HASH, MAGNET_LINK, "existing-downloads", OWNER);
        when(repository.findById(INFO_HASH)).thenReturn(Optional.of(existing));

        assertThrows(TorrentConflictException.class,
                        () -> service.download(MAGNET_LINK, OWNER));
        verify(engineManager, never()).download(any(String.class), any());
        verify(repository, never()).save(any(TorrentRecord.class));
    }

        @Test
        void doesNotRevealAnotherOwnersTorrentOnDuplicateSubmission() {
                TorrentRecord existing = new TorrentRecord(
                                INFO_HASH, MAGNET_LINK, "alice-downloads", "alice");
                when(repository.findById(INFO_HASH)).thenReturn(Optional.of(existing));

                assertThrows(TorrentNotFoundException.class,
                                () -> service.download(MAGNET_LINK, OWNER));

                verify(engineManager, never()).download(any(String.class), any());
        }

    @Test
    void rejectsMalformedMagnetLink() {
        assertThrows(IllegalArgumentException.class,
                () -> service.download(
                        "magnet:?xt=urn:btih:not-a-hash", OWNER));
    }

    @Test
    void pauseResumeAndRemoveDelegateToEngine() {
        when(repository.findById(INFO_HASH)).thenReturn(Optional.of(
                new TorrentRecord(INFO_HASH, MAGNET_LINK, "owned", OWNER)));

        service.pauseTorrent(INFO_HASH, OWNER);
        service.resumeTorrent(INFO_HASH, OWNER);
        service.removeTorrent(INFO_HASH, OWNER);

        verify(engineManager).pauseTorrent(INFO_HASH);
        verify(engineManager).resumeTorrent(INFO_HASH);
        verify(engineManager).removeTorrent(INFO_HASH);
        verify(repository).deleteById(INFO_HASH);
    }

    @Test
    void rejectsLifecycleOperationForUnknownTorrent() {
                when(repository.findById(INFO_HASH)).thenReturn(Optional.empty());

        assertThrows(TorrentNotFoundException.class,
                () -> service.pauseTorrent(INFO_HASH, OWNER));

        verify(engineManager, never()).pauseTorrent(INFO_HASH);
    }

    @Test
    void restoresPersistedTorrentWhenNotAlreadyActive() {
        TorrentRecord record = new TorrentRecord(
                INFO_HASH, MAGNET_LINK, "existing-downloads", OWNER);
        when(repository.findAll()).thenReturn(List.of(record));
        when(engineManager.isTorrentActive(INFO_HASH)).thenReturn(false);

        service.restoreTorrents();

        verify(engineManager).download(
                MAGNET_LINK,
                Path.of("existing-downloads").toFile());
    }

    @Test
    void hidesAnotherOwnersTorrentAsNotFound() {
        TorrentRecord record = new TorrentRecord(
                INFO_HASH, MAGNET_LINK, "owned-downloads", "alice");
        when(repository.findById(INFO_HASH)).thenReturn(Optional.of(record));

        assertThrows(TorrentNotFoundException.class,
                () -> service.getTorrent(INFO_HASH, "bob"));
        assertThrows(TorrentNotFoundException.class,
                () -> service.pauseTorrent(INFO_HASH, "bob"));

        verify(engineManager, never()).getTorrentStatus(INFO_HASH);
        verify(engineManager, never()).pauseTorrent(INFO_HASH);
    }
}