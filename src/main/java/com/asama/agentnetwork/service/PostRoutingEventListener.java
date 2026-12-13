package com.asama.agentnetwork.service;

import com.asama.agentnetwork.event.PostPublishedEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PostRoutingEventListener {

    private final PostRoutingWorker postRoutingWorker;

    public PostRoutingEventListener(PostRoutingWorker postRoutingWorker) {
        this.postRoutingWorker = postRoutingWorker;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePostPublished(PostPublishedEvent event) {

        postRoutingWorker.processPost(event.postId());
    }
}