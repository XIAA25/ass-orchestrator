package com.ass.genericrepositories;

import com.ass.domain.settings.Branding;

/** The installation's branding: exactly one, created by the migration with defaults. */
public interface BrandingCoreRepository {

    Branding find();

    /**
     * The branding, locked until the current transaction ends, so changes to it (and the logo replaced with
     * it) run one after another.
     */
    Branding findForUpdate();

    Branding save(Branding branding);
}
