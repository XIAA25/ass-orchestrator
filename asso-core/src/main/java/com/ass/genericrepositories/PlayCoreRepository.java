package com.ass.genericrepositories;

import com.ass.domain.queue.Play;
import java.util.List;

public interface PlayCoreRepository {

    void saveAll(List<Play> plays);
}
