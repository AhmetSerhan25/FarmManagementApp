package com.farm.model;

import java.util.List;

public class CoopWorker extends User {
    public CoopWorker(String userId, String fullName, String username, String rawPassword) {
        super(userId, fullName, username, rawPassword, Role.COOP_WORKER);
    }

    @Override
    public List<String> getAllowedScreens() {
        return List.of(
                "Dashboard",
                "Livestock",
                "Inventory",
                "Rations",
                "Production"
        );
    }
}
