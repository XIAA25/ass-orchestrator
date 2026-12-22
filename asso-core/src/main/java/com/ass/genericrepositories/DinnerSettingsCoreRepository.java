package com.ass.genericrepositories;

import com.ass.domain.dinner.DinnerSettings;

/** The dinner settings: exactly one row, created by the migration with the defaults. */
public interface DinnerSettingsCoreRepository {

    DinnerSettings find();

    DinnerSettings save(DinnerSettings dinnerSettings);
}
