package com.ass.gacha;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.Rarity;
import com.ass.domain.gacha.RarityOverview;
import com.ass.domain.image.Image;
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
}
