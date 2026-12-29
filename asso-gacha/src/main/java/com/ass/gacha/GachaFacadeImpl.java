package com.ass.gacha;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.GachaSettings;
import com.ass.domain.gacha.GachaSettingsOverview;
import com.ass.domain.gacha.Gift;
import com.ass.domain.gacha.OwnedItem;
import com.ass.domain.gacha.PictureSuggestion;
import com.ass.domain.gacha.PlayerCollection;
import com.ass.domain.gacha.PlayerGacha;
import com.ass.domain.gacha.PullOutcome;
import com.ass.domain.gacha.Rarity;
import com.ass.domain.gacha.RarityOverview;
import com.ass.domain.image.Image;
import com.ass.domain.leaderboard.LeaderboardEntry;
import com.ass.facades.GachaFacade;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class GachaFacadeImpl implements GachaFacade {

    @Autowired
    private RarityService rarityService;

    @Autowired
    private GachaItemService gachaItemService;

    @Autowired
    private GachaSettingsService gachaSettingsService;

    @Autowired
    private PullService pullService;

    @Autowired
    private GiftService giftService;

    @Autowired
    private CollectionService collectionService;

    @Autowired
    private PictureSuggestionService pictureSuggestionService;

    @Override
    public List<RarityOverview> listRarities() {
        return rarityService.listRarities();
    }

    @Override
    public List<RarityOverview> updateRarities(List<Rarity> rarities) {
        return rarityService.updateRarities(rarities);
    }

    @Override
    public List<GachaItem> listItems(long rarityId) {
        return gachaItemService.listItems(rarityId);
    }

    @Override
    public GachaItem createItem(GachaItem gachaItem, byte[] image) {
        return gachaItemService.createItem(gachaItem, image);
    }

    @Override
    public GachaItem updateItem(GachaItem gachaItem, byte[] image) {
        return gachaItemService.updateItem(gachaItem, image);
    }

    @Override
    public void deleteItem(long id) {
        gachaItemService.deleteItem(id);
    }

    @Override
    public Image getItemImage(long id) {
        return gachaItemService.getItemImage(id);
    }

    @Override
    public GachaSettingsOverview getSettings() {
        return gachaSettingsService.getSettings();
    }

    @Override
    public GachaSettingsOverview updateSettings(GachaSettings gachaSettings) {
        return gachaSettingsService.updateSettings(gachaSettings);
    }

    @Override
    public PlayerGacha getGacha(long userId) {
        return pullService.getGacha(userId);
    }

    @Override
    public PullOutcome pull(long userId, int count) {
        return pullService.pull(userId, count);
    }

    @Override
    public List<OwnedItem> listOwnedItems(long userId) {
        return pullService.listOwnedItems(userId);
    }

    @Override
    public Image getOwnedItemImage(long userId, long itemId) {
        return pullService.getOwnedItemImage(userId, itemId);
    }

    @Override
    public PlayerGacha useCreation(long userId, GachaItem gachaItem, byte[] image) {
        return pullService.useCreation(userId, gachaItem, image);
    }

    @Override
    public boolean isItemNameTaken(long userId, String name) {
        return pullService.isItemNameTaken(userId, name);
    }

    @Override
    public List<PictureSuggestion> suggestPictures(String name) {
        return pictureSuggestionService.suggestPictures(name);
    }

    @Override
    public Image getSuggestedPicture(String id) {
        return pictureSuggestionService.getSuggestedPicture(id);
    }

    @Override
    public void giveCoins(long userId, int amount) {
        giftService.giveCoins(userId, amount);
    }

    @Override
    public void giveFreePulls(long userId, int amount) {
        giftService.giveFreePulls(userId, amount);
    }

    @Override
    public void giveCreations(long userId, long rarityId, int amount) {
        giftService.giveCreations(userId, rarityId, amount);
    }

    @Override
    public List<Gift> listUnseenGifts(long userId) {
        return giftService.listUnseen(userId);
    }

    @Override
    public void markGiftsSeen(long userId, long lastGiftId) {
        giftService.markSeen(userId, lastGiftId);
    }

    @Override
    public List<LeaderboardEntry> getLeaderboard(long viewerId) {
        return collectionService.getLeaderboard(viewerId);
    }

    @Override
    public PlayerCollection getCollection(long viewerId, long playerId) {
        return collectionService.getCollection(viewerId, playerId);
    }
}
