package com.researchnet.researchnetwork.controller;

import com.researchnet.researchnetwork.exception.TorrentNotFoundException;
import com.researchnet.researchnetwork.exception.TorrentConflictException;
import com.researchnet.researchnetwork.service.TorrentEngineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.security.Principal;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TorrentControllerTest {

        private static final String OWNER = "research-owner";
        private static final String UNKNOWN_HASH =
                        "0123456789abcdef0123456789abcdef01234567";

    private MockMvc mockMvc;

    private TorrentEngineService torrentService;

        @BeforeEach
        void setUp() {
                torrentService = mock(TorrentEngineService.class);
                LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
                validator.afterPropertiesSet();
                mockMvc = MockMvcBuilders
                                .standaloneSetup(new TorrentController(torrentService))
                                .setControllerAdvice(new ApiExceptionHandler())
                                .setValidator(validator)
                                .build();
        }

    @Test
    void acceptsValidDownloadRequest() throws Exception {
        String magnetLink = "magnet:?xt=urn:btih:"
                + "0123456789abcdef0123456789abcdef01234567";
        when(torrentService.download(magnetLink, OWNER)).thenReturn(Map.of(
                "infoHash", "0123456789abcdef0123456789abcdef01234567",
                "message", "Torrent download request accepted"));

        mockMvc.perform(post("/api/torrents")
                        .principal(principal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"magnetLink\":\"" + magnetLink + "\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.infoHash").value(
                        "0123456789abcdef0123456789abcdef01234567"));

        verify(torrentService).download(magnetLink, OWNER);
    }

    @Test
    void rejectsBlankMagnetLinkBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/torrents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"magnetLink\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message")
                        .value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.magnetLink")
                        .value("Magnet link is required"));

        verifyNoInteractions(torrentService);
    }

    @Test
    void mapsUnknownTorrentLookupsAndLifecycleRequestsToNotFound()
            throws Exception {
        TorrentNotFoundException notFound = new TorrentNotFoundException(
                "Torrent is not registered by this application: " + UNKNOWN_HASH);
        when(torrentService.getTorrent(UNKNOWN_HASH, OWNER)).thenThrow(notFound);
        when(torrentService.pauseTorrent(UNKNOWN_HASH, OWNER)).thenThrow(notFound);
        when(torrentService.resumeTorrent(UNKNOWN_HASH, OWNER)).thenThrow(notFound);
        when(torrentService.removeTorrent(UNKNOWN_HASH, OWNER)).thenThrow(notFound);

        mockMvc.perform(get("/api/torrents/{infoHash}", UNKNOWN_HASH)
                        .principal(principal()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
        mockMvc.perform(post("/api/torrents/{infoHash}/pause", UNKNOWN_HASH)
                        .principal(principal()))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/torrents/{infoHash}/resume", UNKNOWN_HASH)
                        .principal(principal()))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/torrents/{infoHash}", UNKNOWN_HASH)
                        .principal(principal()))
                .andExpect(status().isNotFound());
    }

    @Test
    void mapsDuplicateTorrentSubmissionToConflict() throws Exception {
        String magnetLink = "magnet:?xt=urn:btih:"
                + "0123456789abcdef0123456789abcdef01234567";
        when(torrentService.download(magnetLink, OWNER)).thenThrow(
                new TorrentConflictException("Torrent is already registered"));

        mockMvc.perform(post("/api/torrents")
                        .principal(principal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"magnetLink\":\"" + magnetLink + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

        private Principal principal() {
                return () -> OWNER;
        }
}