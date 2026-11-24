package com.example.permit.review;

import org.springframework.stereotype.Component;

/** いま操作している人の役割。実測用に単純化している。 */
@Component
public class RoleHolder {

    private String role = "APPLICANT";

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
