package com.ass.services;

import com.ass.facades.AchievementFacade;
import com.ass.genericrepositories.MetaGameCoreRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Separate from UserService, like BanService: the achievements need UserService, and this needs the achievements.
@Service
public class MetaGameService {

    @Autowired
    private MetaGameCoreRepository metaGameCoreRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private AchievementFacade achievementFacade;

    /**
     * Switches the meta-game (gacha and achievements together) on or off for the user. Nothing is deleted. Switching it
     * on also unlocks what they reached in the meantime.
     */
    @Transactional
    public void updateOptIn(long userId, boolean metaGameOptIn) {
        metaGameCoreRepository.lockMetaGame();
        userService.updateMetaGameOptIn(userId, metaGameOptIn);
        achievementFacade.checkPlayers(List.of(userId));
    }
}
