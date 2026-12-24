package com.ass.genericrepositories;

import java.nio.file.Path;

/** Exports the whole database. Implemented in asso-repository. */
public interface DatabaseExporter {

    /** Writes everything, as it is at this moment, to a new temporary file. The caller deletes it. */
    Path export();
}
