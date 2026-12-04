package com.researchnet.researchnetwork;

import com.researchnet.researchnetwork.entity.TorrentRecord;
import com.researchnet.researchnetwork.engine.TorrentEngineManager;
import com.researchnet.researchnetwork.repository.TorrentRecordRepository;
import com.researchnet.researchnetwork.service.TorrentEngineService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class ResearchNetworkApplicationTests {

	@Autowired
	private TorrentEngineManager torrentEngineManager;

	@Autowired
	private TorrentRecordRepository torrentRecordRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void torrentRecordInitializesCreatedAt() {
		TorrentRecord record = new TorrentRecord(
				"0123456789abcdef0123456789abcdef01234567",
				"magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567",
				"downloads");

		assertNotNull(record.getCreatedAt());
	}

	@Test
	void localTorrentMetadataCanBeLoadedIntoSession(
			@TempDir Path temporaryDirectory) {
		String infoHash = "5fa866e01b6d440bd603f30457de0e90c66b8911";
		File torrentFile = new File("gen_signed_20190709_archive.torrent");

		torrentEngineManager.downloadTorrentFile(
				torrentFile,
				infoHash,
				temporaryDirectory.toFile());

		Map<String, Object> status =
				torrentEngineManager.getTorrentStatus(infoHash);

		assertNotNull(status.get("torrentState"));
		assertEquals(true, status.get("metadataAvailable"));
		assertNotNull(status.get("verifiedPieceCount"));
		assertNotNull(status.get("pieceCount"));
		assertTrue(status.get("status").equals("CHECKING")
				|| status.get("status").equals("COMPLETED")
				|| status.get("status").equals("DOWNLOADING"),
				() -> "Unexpected torrent status: " + status);
		torrentEngineManager.removeTorrent(infoHash);
	}

	@Test
	void existingFilesAreVerifiedBeforeCompletion(
			@TempDir Path temporaryDirectory) throws IOException, InterruptedException {
		Path sourceDirectory = Path.of(
				"research-downloads",
				"gen_signed_20190709");

		Path completeDirectory = temporaryDirectory.resolve("complete");
		copyDirectory(sourceDirectory,
				completeDirectory.resolve(sourceDirectory.getFileName()));
		Map<String, Object> complete = verifyFixture(completeDirectory);
		assertEquals(true, complete.get("finished"));
		assertEquals(100.0, complete.get("progressPercent"));

		Map<String, Object> missing = verifyFixture(
				temporaryDirectory.resolve("missing"));
		assertEquals(false, missing.get("finished"));
		assertTrue((double) missing.get("progressPercent") < 100.0);

		Path partialDirectory = temporaryDirectory.resolve("partial");
		copyDirectory(sourceDirectory,
				partialDirectory.resolve(sourceDirectory.getFileName()));
		Path partialFile = partialDirectory.resolve(
				"gen_signed_20190709").resolve(
				"gen_signed_20190709_meta.sqlite");
		try (RandomAccessFile file = new RandomAccessFile(
				partialFile.toFile(), "rw")) {
			file.setLength(1);
		}
		Map<String, Object> partial = verifyFixture(partialDirectory);
		assertEquals(false, partial.get("finished"));
		assertTrue((double) partial.get("progressPercent") < 100.0);

		Path corruptDirectory = temporaryDirectory.resolve("corrupt");
		copyDirectory(sourceDirectory,
				corruptDirectory.resolve(sourceDirectory.getFileName()));
		Path corruptFile = corruptDirectory.resolve(
				"gen_signed_20190709").resolve(
				"gen_signed_20190709_meta.sqlite");
		byte[] corruptBytes = Files.readAllBytes(corruptFile);
		corruptBytes[corruptBytes.length - 1] ^= 0x01;
		Files.write(corruptFile, corruptBytes);
		Map<String, Object> corrupt = verifyFixture(corruptDirectory);
		assertEquals(false, corrupt.get("finished"));
		assertTrue((double) corrupt.get("progressPercent") < 100.0);
	}

	@Test
	void persistedTorrentRestoresIntoSessionIdempotently(
			@TempDir Path temporaryDirectory) {
		String infoHash = "5fa866e01b6d440bd603f30457de0e90c66b8911";
		String magnetLink = "magnet:?xt=urn:btih:" + infoHash;
		Path saveDirectory = temporaryDirectory.resolve("restored-data");
		TorrentRecord record = new TorrentRecord(
				infoHash,
				magnetLink,
				saveDirectory.toAbsolutePath().toString());
		torrentRecordRepository.saveAndFlush(record);

		try {
			TorrentRecord persisted = torrentRecordRepository.findById(infoHash)
					.orElseThrow();
			assertEquals(infoHash, persisted.getInfoHash());

			TorrentEngineService recoveryService = new TorrentEngineService(
					torrentEngineManager,
					torrentRecordRepository,
					saveDirectory.toString(),
					new File("gen_signed_20190709_archive.torrent")
							.getAbsolutePath(),
					"test-research-user");
			recoveryService.restoreTorrents();
			assertTrue(torrentEngineManager.isTorrentActive(infoHash));
			assertEquals("test-research-user",
					torrentRecordRepository.findById(infoHash)
							.orElseThrow()
							.getOwnerUsername());

			recoveryService.restoreTorrents();
			assertTrue(torrentEngineManager.isTorrentActive(infoHash));
		} finally {
			if (torrentEngineManager.isTorrentActive(infoHash)) {
				torrentEngineManager.removeTorrent(infoHash);
			}
			torrentRecordRepository.deleteById(infoHash);
		}
	}

	private Map<String, Object> verifyFixture(Path saveDirectory)
			throws InterruptedException {
		String infoHash = "5fa866e01b6d440bd603f30457de0e90c66b8911";
		torrentEngineManager.downloadTorrentFile(
				new File("gen_signed_20190709_archive.torrent"),
				infoHash,
				saveDirectory.toFile());

		try {
			Map<String, Object> status = null;
			for (int attempt = 0; attempt < 50; attempt++) {
				status = torrentEngineManager.getTorrentStatus(infoHash);
				String torrentState = (String) status.get("torrentState");
				if (!torrentState.contains("CHECKING")) {
					return status;
				}
				Thread.sleep(100);
			}
			return status;
		} finally {
			if (torrentEngineManager.isTorrentActive(infoHash)) {
				torrentEngineManager.removeTorrent(infoHash);
			}
		}
	}

	private Path copyDirectory(Path sourceDirectory, Path targetDirectory)
			throws IOException {
		try (Stream<Path> paths = Files.walk(sourceDirectory)) {
			paths.forEach(source -> {
				try {
					Path target = targetDirectory.resolve(
							sourceDirectory.relativize(source));
					if (Files.isDirectory(source)) {
						Files.createDirectories(target);
					} else {
						Files.copy(source, target,
								StandardCopyOption.REPLACE_EXISTING);
					}
				} catch (IOException exception) {
					throw new FixtureCopyException(exception);
				}
			});
		} catch (FixtureCopyException exception) {
			throw exception.getCause();
		}
		return targetDirectory;
	}

	private static class FixtureCopyException extends RuntimeException {
		FixtureCopyException(IOException cause) {
			super(cause);
		}

		@Override
		public synchronized IOException getCause() {
			return (IOException) super.getCause();
		}
	}

}
