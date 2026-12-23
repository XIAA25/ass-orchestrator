package com.ass.dinner;

import com.ass.domain.dinner.DinnerSettings;
import com.ass.domain.dinner.DinnerView;
import com.ass.domain.dinner.FirstDinnerVote;
import com.ass.domain.dinner.Restaurant;
import com.ass.facades.DinnerFacade;
import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class DinnerFacadeImpl implements DinnerFacade {

    @Autowired
    private DinnerService dinnerService;

    @Autowired
    private DinnerAdministrationService dinnerAdministrationService;

    @Override
    public DinnerView getDinner(boolean includeHidden) {
        return dinnerService.getDinner(includeHidden);
    }

    @Override
    public void vote(long userId, List<Long> restaurantIds) {
        dinnerService.vote(userId, restaurantIds);
    }

    @Override
    public void order(long userId, long restaurantId, String text) {
        dinnerService.order(userId, restaurantId, text);
    }

    @Override
    public void optOut(long userId) {
        dinnerService.optOut(userId);
    }

    @Override
    public List<FirstDinnerVote> findFirstVotes(Collection<Long> userIds) {
        return dinnerService.findFirstVotes(userIds);
    }

    @Override
    public void startPoll() {
        dinnerService.startPoll();
    }

    @Override
    public void closeVoting() {
        dinnerService.closeVoting();
    }

    @Override
    public void closeOrdering() {
        dinnerService.closeOrdering();
    }

    @Override
    public void setHidden(boolean hidden) {
        dinnerService.setHidden(hidden);
    }

    @Override
    public List<Restaurant> listRestaurants() {
        return dinnerAdministrationService.listRestaurants();
    }

    @Override
    public Restaurant createRestaurant(Restaurant restaurant) {
        return dinnerAdministrationService.saveRestaurant(restaurant);
    }

    @Override
    public Restaurant updateRestaurant(Restaurant restaurant) {
        return dinnerAdministrationService.saveRestaurant(restaurant);
    }

    @Override
    public DinnerSettings getSettings() {
        return dinnerAdministrationService.getSettings();
    }

    @Override
    public DinnerSettings updateSettings(DinnerSettings dinnerSettings) {
        return dinnerAdministrationService.updateSettings(dinnerSettings);
    }
}
