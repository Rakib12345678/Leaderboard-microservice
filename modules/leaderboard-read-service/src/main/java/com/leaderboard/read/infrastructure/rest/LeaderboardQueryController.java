package com.leaderboard.read.infrastructure.rest;

import com.leaderboard.common.constant.ApiConstants;
import com.leaderboard.common.dto.*;
import com.leaderboard.read.application.service.LeaderboardQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(ApiConstants.API_V1)
@Tag(name = "Leaderboard Query", description = "Read-only endpoints for querying leaderboard rankings")
public class LeaderboardQueryController {

    private final LeaderboardQueryService queryService;

    public LeaderboardQueryController(LeaderboardQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/leaderboards/{leaderboardId}/top")
    @Operation(summary = "Get Top K entries", description = "Returns the top K entities on the leaderboard")
    public ResponseEntity<ApiResponse<List<LeaderboardEntryDto>>> getTopK(
            @Parameter(description = "Leaderboard ID", required = true)
            @PathVariable String leaderboardId,
            @Parameter(description = "Number of entries to return (1-100)")
            @RequestParam(defaultValue = "10") int limit) {

        if (limit < 1 || limit > ApiConstants.MAX_TOP_K_LIMIT) {
            limit = ApiConstants.DEFAULT_TOP_K_LIMIT;
        }

        List<LeaderboardEntryDto> entries = queryService.getTopK(leaderboardId, limit);
        return ResponseEntity.ok(ApiResponse.success(entries));
    }

    @GetMapping("/leaderboards/{leaderboardId}/rank/{entityId}")
    @Operation(summary = "Get entity rank", description = "Returns the rank of a specific entity")
    public ResponseEntity<ApiResponse<RankResponse>> getRank(
            @Parameter(description = "Leaderboard ID", required = true)
            @PathVariable String leaderboardId,
            @Parameter(description = "Entity ID", required = true)
            @PathVariable String entityId) {

        RankResponse response = queryService.getRank(leaderboardId, entityId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/leaderboards/{leaderboardId}/score/{entityId}")
    @Operation(summary = "Get entity score", description = "Returns the score of a specific entity")
    public ResponseEntity<ApiResponse<RankResponse>> getScore(
            @Parameter(description = "Leaderboard ID", required = true)
            @PathVariable String leaderboardId,
            @Parameter(description = "Entity ID", required = true)
            @PathVariable String entityId) {

        RankResponse response = queryService.getScore(leaderboardId, entityId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/leaderboards/{leaderboardId}/around/{entityId}")
    @Operation(summary = "Get Around Me", description = "Returns the entity plus neighbors above and below")
    public ResponseEntity<ApiResponse<AroundMeResponse>> getAroundMe(
            @Parameter(description = "Leaderboard ID", required = true)
            @PathVariable String leaderboardId,
            @Parameter(description = "Entity ID", required = true)
            @PathVariable String entityId,
            @Parameter(description = "Number of entries above and below (0-50)")
            @RequestParam(defaultValue = "5") int radius) {

        if (radius < 1 || radius > ApiConstants.MAX_AROUND_ME_RADIUS) {
            radius = ApiConstants.DEFAULT_AROUND_ME_RADIUS;
        }

        AroundMeResponse response = queryService.getAroundMe(leaderboardId, entityId, radius);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}