package com.ass.services;

import com.ass.domain.user.Role;
import com.ass.domain.user.User;
import com.ass.exceptions.AdminNotBannableException;
import com.ass.exceptions.UserNotFoundException;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.UserCoreRepository;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Separate from UserService: the queue needs UserService, and banning needs the queue.
@Service
public class BanService {

    @Autowired
    private UserCoreRepository userCoreRepository;

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private Clock clock;

    /**
     * Admin: removes the player from every queue and locks their account (accounts spec, Au-D6). One transaction,
     * which holds the queue lock until the ban is saved: a join sent at the same moment comes before it, and is
     * removed, or after it, and is refused. Banning a banned player changes nothing.
     */
    @Transactional
    public User ban(long userId) {
        User user = existing(userId);
        if (user.role() == Role.ADMIN) {
            throw new AdminNotBannableException();
        }
        if (user.isBanned()) {
            return user;
        }
        queueFacade.removeFromEveryQueue(userId);
        userCoreRepository.updateBannedAt(userId, clock.instant());
        return existing(userId);
    }

    /** Admin: the player can log in and play again. Their old places in the queues are gone. */
    @Transactional
    public User unban(long userId) {
        userCoreRepository.updateBannedAt(userId, null);
        return existing(userId);
    }

    private User existing(long userId) {
        return userCoreRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
    }
}
