package edu.university.uemssrs;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class UemssrsApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * Test 1: Verify that the Spring Boot application context loads.
     */
    @Test
    void contextLoads() {
        // If the application context fails to load,
        // this test will automatically fail.
    }

    /**
     * Test 2: Verify that PostgreSQL is accessible.
     */
    @Test
    void databaseConnectionIsAvailable() {

        Integer result = jdbcTemplate.queryForObject(
                "SELECT 1",
                Integer.class
        );

        assertEquals(
                1,
                result,
                "PostgreSQL database connection should be available."
        );
    }
}