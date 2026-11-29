package com.farm.model;

import java.util.List;

public class Veterinarian extends User {
    public Veterinarian(String userId, String fullName, String username, String rawPassword) {
        super(userId, fullName, username, rawPassword, Role.VETERINARIAN);
    }

    @Override
    public List<String> getAllowedScreens() {
        return List.of(
                "Dashboard",
                "Livestock",
                "Inventory",
                "Rations",
                "Veterinary"
        );
    }
}
