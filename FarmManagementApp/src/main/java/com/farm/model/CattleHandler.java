package com.farm.model;

import java.util.List;

public class CattleHandler extends User {
    public CattleHandler(String userId, String fullName, String username, String rawPassword) {
        super(userId, fullName, username, rawPassword, Role.CATTLE_HANDLER);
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
