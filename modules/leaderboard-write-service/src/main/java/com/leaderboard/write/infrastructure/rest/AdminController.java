package com.leaderboard.write.infrastructure.rest;

import com.leaderboard.common.constant.ApiConstants;
import com.leaderboard.common.dto.ApiResponse;
import com.leaderboard.common.dto.CreateLeaderboardRequest;
import com.leaderboard.common.dto.LeaderboardDefinitionDto;
import com.leaderboard.write.application.port.in.CreateLeaderboardUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiConstants.API_V1)
@Tag(name = "Leaderboard Admin", description = "Admin endpoints for managing leaderboard definitions")
public class AdminController {

    private final CreateLeaderboardUseCase createLeaderboardUseCase;

    public AdminController(CreateLeaderboardUseCase createLeaderboardUseCase) {
        this.createLeaderboardUseCase = createLeaderboardUseCase;
    }

    @PostMapping("/leaderboards")
    @Operation(summary = "Create a new leaderboard", description = "Creates a new leaderboard definition. Once created, any application can submit scores.")
    public ResponseEntity<ApiResponse<LeaderboardDefinitionDto>> createLeaderboard(
            @Valid @RequestBody CreateLeaderboardRequest request) {

        LeaderboardDefinitionDto result = createLeaderboardUseCase.createLeaderboard(request);

        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.accepted("Leaderboard creation accepted for processing", result));
    }
}