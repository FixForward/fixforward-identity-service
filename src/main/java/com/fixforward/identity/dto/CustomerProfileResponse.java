package com.fixforward.identity.dto;

public class CustomerProfileResponse {

    private String email;
    private String role;

    public CustomerProfileResponse(String email, String role) {
        this.email = email;
        this.role = role;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }
}
