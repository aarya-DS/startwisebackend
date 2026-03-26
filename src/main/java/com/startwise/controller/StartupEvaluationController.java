package com.startwise.controller;

import com.startwise.dto.EvaluateStartupRequest;
import com.startwise.dto.EvaluationResponse;
import com.startwise.service.StartupEvaluationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/startup")
@RequiredArgsConstructor
public class StartupEvaluationController {

    private final StartupEvaluationService startupEvaluationService;

    @PostMapping("/evaluate")
    public ResponseEntity<EvaluationResponse> evaluate(@Valid @RequestBody EvaluateStartupRequest request) {
        return ResponseEntity.ok(startupEvaluationService.evaluate(request));
    }
}
