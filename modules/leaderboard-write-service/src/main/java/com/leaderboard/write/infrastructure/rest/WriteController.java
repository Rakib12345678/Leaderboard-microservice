package com.leaderboard.write.infrastructure.rest;

import com.leaderboard.common.constant.ApiConstants;
import com.leaderboard.common.dto.ApiResponse;
import com.leaderboard.common.dto.ScoreUpdateRequest;
import com.leaderboard.common.dto.ScoreUpdateResponse;
import com.leaderboard.write.application.port.in.SubmitScoreUseCase;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiConstants.API_V1)
@Tag(name = "Leaderboard Write", description = "Endpoints for submitting score updates")
public class WriteController {

    private final SubmitScoreUseCase submitScoreUseCase;

    public WriteController(SubmitScoreUseCase submitScoreUseCase) {
        this.submitScoreUseCase = submitScoreUseCase;
    }

    @PostMapping("/leaderboards/{leaderboardId}/scores")
    @Operation(summary = "Submit a score update", description = "Submits a score update for a leaderboard entity. Processing is asynchronous.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "202", description = "Score update accepted"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid request"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Duplicate idempotency key")
    })
    public ResponseEntity<ApiResponse<ScoreUpdateResponse>> submitScore(
            @Parameter(description = "Leaderboard ID", required = true)
            @PathVariable String leaderboardId,

            @Parameter(description = "Idempotency key for deduplication")
            @RequestHeader(value = ApiConstants.IDEMPOTENCY_KEY_HEADER, required = false)
            String idempotencyKey,

            @Valid @RequestBody ScoreUpdateRequest request) {

        // Ensure the path variable matches the request body
        if (!leaderboardId.equals(request.leaderboardId())) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(400, "Leaderboard ID in path does not match request body",
                            (List<ApiResponse.ApiError>) null, null));
        }

        ScoreUpdateResponse response = submitScoreUseCase.submitScore(request, idempotencyKey);

        String message = "DUPLICATE".equals(response.status())
                ? "Duplicate request — already processed"
                : "Score update accepted for processing";

        HttpStatus status = "DUPLICATE".equals(response.status())
                ? HttpStatus.CONFLICT
                : HttpStatus.ACCEPTED;

        return ResponseEntity.status(status)
                .body(ApiResponse.accepted(message, response));
    }
}