package org.bbyriny.backend.config;

import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.bbyriny.backend.dto.DragonEvent;
import org.bbyriny.backend.dto.HelperEvent;

@Component
public class ChangeListener {
    private static final Logger log = LoggerFactory.getLogger(ChangeListener.class);
    private final SimpMessagingTemplate messagingTemplate;

    public ChangeListener(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleDragonEvent(DragonEvent event) {
        send("/topic/dragons", event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleHelperEvent(HelperEvent event) {
        send("/topic/helpers", event);
    }

    private void send(String topic, Object event) {
        try {
            messagingTemplate.convertAndSend(topic, event);
        } catch (RuntimeException e) {
            log.warn("Не удалось отправить обновление {}", topic, e);
        }
    }
}
