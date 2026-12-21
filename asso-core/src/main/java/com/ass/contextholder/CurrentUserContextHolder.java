package com.ass.contextholder;

import com.ass.domain.user.User;

/** The user authenticated for the current request. Implemented in asso-security. */
public interface CurrentUserContextHolder {

    /** Only valid inside an endpoint that requires authentication. */
    User getCurrentUser();
}
