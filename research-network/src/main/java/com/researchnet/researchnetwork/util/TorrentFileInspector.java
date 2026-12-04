
package com.researchnet.researchnetwork.util;

import org.libtorrent4j.TorrentInfo;

import java.io.File;

public class TorrentFileInspector {

    public static void main(String[] args) {
        File torrentFile =
                new File("gen_signed_20190709_archive.torrent");

        if (!torrentFile.exists()) {
            System.out.println("Torrent file not found: "
                    + torrentFile.getAbsolutePath());
            return;
        }

        TorrentInfo torrentInfo = new TorrentInfo(torrentFile);

        String actualHash = torrentInfo.infoHash().toHex();

        String existingHash =
                "5fa866e01b6d440bd603f30457de0e90c66b8911";

        System.out.println("Torrent name: " + torrentInfo.name());
        System.out.println("Torrent info hash: " + actualHash);
        System.out.println("Existing magnet hash: " + existingHash);
        System.out.println("Hash matches: "
                + actualHash.equalsIgnoreCase(existingHash));
    }
}
