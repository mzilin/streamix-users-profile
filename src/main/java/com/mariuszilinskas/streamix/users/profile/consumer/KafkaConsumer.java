package com.mariuszilinskas.streamix.users.profile.consumer;

import com.mariuszilinskas.streamix.events.UserDeletedEvent;
import com.mariuszilinskas.streamix.users.profile.service.ProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

/**
 * Kafka consumer that reacts to user-lifecycle events and triggers profile cleanup.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaConsumer {

    private final ProfileService profileService;

    @KafkaListener(
            topics = "${kafka.topics.user-deleted}",
            groupId = "${kafka.groups.user-deletion}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleUserDeleted(UserDeletedEvent event) {
        log.info("Received UserDeleted event for User [userId: '{}']", event.getUserId());
        profileService.deleteAllUserProfiles(event.getUserId());
    }

}
