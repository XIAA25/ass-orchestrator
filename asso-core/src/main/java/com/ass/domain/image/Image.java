package com.ass.domain.image;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * An image stored in the database (ADR-004). Its bytes never change: a replacement is a new image with a
 * new id, so it can be cached for good.
 *
 * @param contentType detected from the bytes, never taken from the upload's declared type
 * @param sha256 the bytes' SHA-256, in hex
 */
@RecordBuilder
public record Image(Long id, String contentType, byte[] data, String sha256) {}
