package com.ass.genericrepositories;

import java.util.List;
import java.util.Optional;

/** Finds pictures on the web. Implemented in asso-picturesearch. */
public interface PictureSearch {

    /**
     * The web addresses of pictures, the best match first. Never throws: without a result, or when the search fails or is
     * switched off, it is empty.
     *
     * @param nsfwAllowed false keeps explicit pictures out as well as the search engines can
     */
    List<String> search(String query, boolean nsfwAllowed);

    /**
     * What is at this address, which may not be a picture at all. Empty when the site doesn't give it, when it is larger
     * than {@code maxBytes}, or when the address leads into the arcade's own network.
     */
    Optional<byte[]> download(String address, int maxBytes);
}
