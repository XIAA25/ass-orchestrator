package com.ass.entitymappers;

import com.ass.domain.queue.FairnessCredit;
import com.ass.domain.queue.FairnessCreditBuilder;
import com.ass.entities.FairnessCreditEntity;
import org.springframework.stereotype.Component;

// The session and activity are not part of the domain record: the port is always asked for one session and
// activity, and passes them when saving.
@Component
public class FairnessCreditEntityMapper {

    public FairnessCredit toDomain(FairnessCreditEntity fairnessCreditEntity) {
        return FairnessCreditBuilder.builder()
                .userId(fairnessCreditEntity.getUserId())
                .forgivenCycles(fairnessCreditEntity.getForgivenCycles())
                .catchUps(fairnessCreditEntity.getCatchUps())
                .build();
    }

    /** Copies the counters onto an entity (new, or loaded from the database keeping its timestamps). */
    public void copyToEntity(FairnessCredit fairnessCredit, FairnessCreditEntity fairnessCreditEntity) {
        fairnessCreditEntity.setUserId(fairnessCredit.userId());
        fairnessCreditEntity.setForgivenCycles(fairnessCredit.forgivenCycles());
        fairnessCreditEntity.setCatchUps(fairnessCredit.catchUps());
    }
}
