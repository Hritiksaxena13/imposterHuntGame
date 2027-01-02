
    package com.game.imposterhunt.controller;

    import org.springframework.web.bind.annotation.GetMapping;
    import org.springframework.web.bind.annotation.RestController;

    @RestController
    public class GameController {

        @GetMapping("/api/health")
        public String healthCheck() {
            return "Imposter Game Backend is running!";
        }
    }