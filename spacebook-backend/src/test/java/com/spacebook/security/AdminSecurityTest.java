package com.spacebook.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that the admin moderation endpoints are gated to the {@code ADMIN} role. Non-admin
 * principals must be rejected before reaching the controller.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "HOST")
    void approveSpace_asHost_isForbidden() throws Exception {
        mockMvc.perform(put("/admin/spaces/{id}/approve", UUID.randomUUID()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "GUEST")
    void approveSpace_asGuest_isForbidden() throws Exception {
        mockMvc.perform(put("/admin/spaces/{id}/approve", UUID.randomUUID()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "HOST")
    void pendingSpaces_asHost_isForbidden() throws Exception {
        mockMvc.perform(get("/admin/spaces/pending"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "GUEST")
    void auditLog_asGuest_isForbidden() throws Exception {
        mockMvc.perform(get("/admin/audit-log"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void pendingSpaces_asAdmin_isReachable() throws Exception {
        // Confirms the role gate lets admins through — guards against an over-restrictive
        // misconfiguration that would block every role.
        mockMvc.perform(get("/admin/spaces/pending"))
                .andExpect(status().isOk());
    }
}
