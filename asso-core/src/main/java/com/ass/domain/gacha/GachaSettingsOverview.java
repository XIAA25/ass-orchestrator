package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * The settings as the admin manages them.
 *
 * @param averageDuplicateReturn what a pull pays back on average when it is always a duplicate, without a prestige bonus.
 *     From the price on, pulls pay for themselves.
 */
@RecordBuilder
public record GachaSettingsOverview(GachaSettings gachaSettings, double averageDuplicateReturn) {}
