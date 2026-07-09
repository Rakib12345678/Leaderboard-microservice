package com.leaderboard.common.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.leaderboard.common.constant.ApiConstants;
import com.leaderboard.common.dto.ApiResponse;
import com.leaderboard.common.dto.CreateLeaderboardRequest;
import com.leaderboard.common.dto.ScoreUpdateRequest;
import com.leaderboard.common.dto.ScoreUpdateResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

/**
 * Lightweight HTTP client for submitting score updates to the Leaderboard Platform.
 *
 * <p>This class is designed to be used by external applications (Spotify, YouTube,
 * HackerRank, Gaming, Fitness, etc.) as a simple SDK. It has zero Spring dependencies
 * and uses only {@link java.net.http.HttpClient} (Java 11+).</p>
 *
 * <h3>Usage Example</h3>
 * <pre>{@code
 * LeaderboardWriteClient client = new LeaderboardWriteClient("http://localhost:8081");
 *
 * // Create a leaderboard (admin)
 * ApiResponse<LeaderboardDefinitionDto> created = client.createLeaderboard(
 *     new CreateLeaderboardRequest("spotify-global", "Spotify Global", "SONG",
 *         RankingType.DESCENDING, UpdateMode.INCREMENT, ResetPolicy.NONE, null));
 *
 * // Submit a score
 * ApiResponse<ScoreUpdateResponse> response = client.submitScore(
 *     new ScoreUpdateRequest("spotify-global", "song-abc123", 150L, UpdateMode.INCREMENT));
 * }</pre>
 */
public class LeaderboardWriteClient {

    private static final Logger log = LoggerFactory.getLogger(LeaderboardWriteClient.class);
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    /**
     * Creates a client pointing at the Leaderboard Write Service.
     *
     * @param baseUrl the base URL of the write service, e.g. {@code http://localhost:8081}
     */
    public LeaderboardWriteClient(String baseUrl) {
        this(baseUrl, HttpClient.newBuilder()
                .connectTimeout(DEFAULT_TIMEOUT)
                .build());
    }

    /**
     * Creates a client with a custom {@link HttpClient}.
     *
     * @param baseUrl    the base URL of the write service
     * @param httpClient a configured {@link HttpClient}
     */
    public LeaderboardWriteClient(String baseUrl, HttpClient httpClient) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = httpClient;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * Creates a new leaderboard definition.
     *
     * @param request the create leaderboard request
     * @return the API response
     * @throws LeaderboardClientException if the request fails
     */
    public ApiResponse<Void> createLeaderboard(CreateLeaderboardRequest request) {
        String url = baseUrl + ApiConstants.CREATE_LEADERBOARD;
        return post(url, request, Void.class);
    }

    /**
     * Submits a score update to a leaderboard.
     *
     * @param request the score update request
     * @return the API response with a {@link ScoreUpdateResponse}
     * @throws LeaderboardClientException if the request fails
     */
    public ApiResponse<ScoreUpdateResponse> submitScore(ScoreUpdateRequest request) {
        String url = baseUrl + "/api/v1/leaderboards/" + request.leaderboardId() + "/scores";
        return post(url, request, ScoreUpdateResponse.class);
    }

    /**
     * Submits a score update with an idempotency key to prevent duplicate processing.
     *
     * @param request         the score update request
     * @param idempotencyKey  a unique key for idempotency
     * @return the API response with a {@link ScoreUpdateResponse}
     * @throws LeaderboardClientException if the request fails
     */
    public ApiResponse<ScoreUpdateResponse> submitScore(ScoreUpdateRequest request, String idempotencyKey) {
        String url = baseUrl + "/api/v1/leaderboards/" + request.leaderboardId() + "/scores";
        return postWithIdempotencyKey(url, request, ScoreUpdateResponse.class, idempotencyKey);
    }

    /**
     * Submits a score update with an auto-generated idempotency key.
     */
    public ApiResponse<ScoreUpdateResponse> submitScoreWithIdempotency(ScoreUpdateRequest request) {
        return submitScore(request, UUID.randomUUID().toString());
    }

    private <T, R> ApiResponse<R> post(String url, T requestBody, Class<R> responseType) {
        try {
            String json = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(DEFAULT_TIMEOUT)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            log.debug("POST {} body={}", url, json);

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            return parseResponse(response, responseType);
        } catch (JsonProcessingException e) {
            throw new LeaderboardClientException("Failed to serialize request body", e);
        } catch (IOException e) {
            throw new LeaderboardClientException("I/O error communicating with leaderboard service at " + url, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LeaderboardClientException("Request was interrupted", e);
        }
    }

    private <T, R> ApiResponse<R> postWithIdempotencyKey(String url, T requestBody, Class<R> responseType,
                                                          String idempotencyKey) {
        try {
            String json = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header(ApiConstants.IDEMPOTENCY_KEY_HEADER, idempotencyKey)
                    .timeout(DEFAULT_TIMEOUT)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            log.debug("POST {} idempotencyKey={} body={}", url, idempotencyKey, json);

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            return parseResponse(response, responseType);
        } catch (JsonProcessingException e) {
            throw new LeaderboardClientException("Failed to serialize request body", e);
        } catch (IOException e) {
            throw new LeaderboardClientException("I/O error communicating with leaderboard service at " + url, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LeaderboardClientException("Request was interrupted", e);
        }
    }

    @SuppressWarnings("unchecked")
    private <R> ApiResponse<R> parseResponse(HttpResponse<String> response, Class<R> responseType)
            throws JsonProcessingException {
        // Use Jackson's type factory to deserialize generic ApiResponse<R>
        var javaType = objectMapper.getTypeFactory()
                .constructParametricType(ApiResponse.class, responseType);
        return objectMapper.readValue(response.body(), javaType);
    }

    /**
     * Exception thrown when the leaderboard client encounters an error.
     */
    public static class LeaderboardClientException extends RuntimeException {
        public LeaderboardClientException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}