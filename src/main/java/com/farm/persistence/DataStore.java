package com.farm.persistence;

import com.farm.model.FarmData;

import java.io.IOException;

public interface DataStore {
    FarmData load() throws IOException;
    void save(FarmData data) throws IOException;
}
