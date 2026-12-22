package com.ass.genericrepositories;

import com.ass.domain.queue.QueueSettings;

/** The queue's settings: exactly one row, created by the migration with the defaults. */
public interface QueueSettingsCoreRepository {

    QueueSettings find();

    QueueSettings save(QueueSettings queueSettings);
}
