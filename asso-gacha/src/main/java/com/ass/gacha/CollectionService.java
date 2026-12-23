package com.ass.gacha;

import com.ass.domain.gacha.CollectionRarityBuilder;
import com.ass.domain.gacha.OwnedItem;
import com.ass.domain.gacha.PlayerCollection;
import com.ass.domain.gacha.PlayerCollectionBuilder;
import com.ass.domain.leaderboard.LeaderboardEntry;
import com.ass.domain.user.User;
import com.ass.genericrepositories.GachaItemCoreRepository;
import com.ass.genericrepositories.OwnedItemCoreRepository;
import com.ass.genericrepositories.RarityCoreRepository;
import com.ass.services.LeaderboardRanker;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What players see of each other's items (gacha spec, G-D9). */
@Service
public class CollectionService {

    @Autowired
    private OwnedItemCoreRepository ownedItemCoreRepository;

    @Autowired
    private GachaItemCoreRepository gachaItemCoreRepository;

    @Autowired
    private RarityCoreRepository rarityCoreRepository;

    @Autowired
    private PullService pullService;

    @Autowired
    private LeaderboardRanker leaderboardRanker;

    @Transactional(readOnly = true)
    public List<LeaderboardEntry> getLeaderboard(long viewerId) {
        pullService.requireParticipant(viewerId);
        return leaderboardRanker.rank(ownedItemCoreRepository.findScores());
    }

    @Transactional(readOnly = true)
    public PlayerCollection getCollection(long viewerId, long playerId) {
        pullService.requireParticipant(viewerId);
        User player = leaderboardRanker.requireVisiblePlayer(playerId);
        List<OwnedItem> ownedItems = ownedItemCoreRepository.findByUserId(playerId);
        Map<Long, Long> owned = ownedItems.stream()
                .collect(Collectors.groupingBy(ownedItem -> ownedItem.item().rarityId(), Collectors.counting()));
        Map<Long, Integer> items = gachaItemCoreRepository.countByRarityId();
        Set<Long> viewerItemIds = ownedItemCoreRepository.findItemIdsByUserId(viewerId);
        return PlayerCollectionBuilder.builder()
                .userId(playerId)
                .username(player.username())
                .rarities(rarityCoreRepository.findAll().stream()
                        .map(rarity -> CollectionRarityBuilder.builder()
                                .rarity(rarity)
                                .items(items.getOrDefault(rarity.id(), 0))
                                .owned(owned.getOrDefault(rarity.id(), 0L).intValue())
                                .build())
                        .toList())
                .items(ownedItems.stream()
                        .filter(ownedItem ->
                                viewerItemIds.contains(ownedItem.item().id()))
                        .toList())
                .build();
    }
}
