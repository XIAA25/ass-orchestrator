package com.ass.genericrepositories;

import com.ass.domain.gacha.GachaSettings;

/** The gacha settings: exactly one row, created by the migration with the defaults. */
public interface GachaSettingsCoreRepository {

    GachaSettings find();

    GachaSettings save(GachaSettings gachaSettings);
}
