package com.farm.model;

import java.util.List;

public class Admin extends User {
    public Admin(String userId, String fullName, String username, String rawPassword) {
        super(userId, fullName, username, rawPassword, Role.ADMIN);
    }

    @Override
    public List<String> getAllowedScreens() {
        return List.of(
                "Dashboard",
                "Livestock",
                "Inventory",
                "Rations",
                "Veterinary",
                "Yield Analytics",
                "Staff & Admin",
                "Audit Log",
                "Production"
        );
    }
}
