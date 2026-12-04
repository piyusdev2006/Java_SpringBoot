
package com.researchnet.researchnetwork.dto;

import jakarta.validation.constraints.NotBlank;

public record TorrentDownloadRequest(
        @NotBlank(message = "Magnet link is required")
        String magnetLink
) {}
