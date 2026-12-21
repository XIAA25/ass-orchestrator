package com.ass.repositories;

import com.ass.domain.queue.Play;
import com.ass.entitymappers.PlayEntityMapper;
import com.ass.genericrepositories.PlayCoreRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class PlayRepositoryImpl implements PlayCoreRepository {

    @Autowired
    private PlayRepository playRepository;

    @Autowired
    private PlayEntityMapper playEntityMapper;

    @Override
    public void saveAll(List<Play> plays) {
        playRepository.saveAll(plays.stream().map(playEntityMapper::toEntity).toList());
    }
}
