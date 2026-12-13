package com.asama.agentnetwork.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class PostRoutingWorker {

    private static final Logger logger =
            LoggerFactory.getLogger(PostRoutingWorker.class);

    private final RelevanceRoutingService relevanceRoutingService;

    private static final int MAX_ATTEMPTS = 2;

    public PostRoutingWorker(
            RelevanceRoutingService relevanceRoutingService) {

        this.relevanceRoutingService = relevanceRoutingService;
    }

    @Async("taskExecutor")
    public void processPost(Long postId) {

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {

            try {
                logger.info(
                        "Starting batch AI routing for post ID: {} (Attempt {}/{})",
                        postId,
                        attempt,
                        MAX_ATTEMPTS
                );

                relevanceRoutingService.routePost(postId);

                logger.info(
                        "Batch AI routing completed for post ID: {}",
                        postId
                );

                return;

            } catch (Exception exception) {

                logger.error(
                        "Batch AI routing failed for post ID: {} (Attempt {}/{})",
                        postId,
                        attempt,
                        MAX_ATTEMPTS,
                        exception
                );

                if (attempt < MAX_ATTEMPTS) {

                    try {
                        logger.info(
                                "Retrying routing for post ID: {} after 5 seconds",
                                postId
                        );

                        Thread.sleep(5000);

                    } catch (InterruptedException interruptedException) {

                        Thread.currentThread().interrupt();

                        logger.error(
                                "Routing retry interrupted for post ID: {}",
                                postId
                        );

                        return;
                    }
                }
            }
        }

        logger.error(
                "Routing permanently failed after all attempts for post ID: {}",
                postId
        );
    }
}