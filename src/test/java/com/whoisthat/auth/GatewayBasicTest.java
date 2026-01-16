package com.whoisthat.auth;

import com.whoisthat.auth.util.JwtUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GatewayBasicTest {

    @Test
    void testJwtTokenGeneration() {
        String token = JwtUtil.generateToken(1L, "testuser");
        
        assertNotNull(token);
        assertFalse(token.isEmpty());
        assertTrue(token.length() > 20);
    }

    @Test
    void testJwtTokenValidation() {
        String token = JwtUtil.generateToken(1L, "testuser");
        
        assertDoesNotThrow(() -> {
            var claims = JwtUtil.validateToken(token);
            assertEquals("testuser", claims.getSubject());
            assertEquals(1L, claims.get("userId", Long.class));
        });
    }

    @Test
    void testInvalidJwtTokenValidation() {
        String invalidToken = "invalid.token.here";
        
        assertThrows(Exception.class, () -> {
            JwtUtil.validateToken(invalidToken);
        });
    }
}
