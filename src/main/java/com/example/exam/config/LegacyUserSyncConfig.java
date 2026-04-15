package com.example.exam.config;

import com.example.exam.model.User;
import com.example.exam.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

@Configuration
public class LegacyUserSyncConfig {

    @Bean
    CommandLineRunner syncLegacyStudents(JdbcTemplate jdbcTemplate, UserRepository userRepository) {
        return args -> {
            dropStaleStudentForeignKeys(jdbcTemplate);

            List<String> tables = jdbcTemplate.queryForList("SHOW TABLES LIKE 'students'", String.class);
            if (tables.isEmpty()) {
                return;
            }

            List<Map<String, Object>> legacyStudents = jdbcTemplate.queryForList(
                    "SELECT username, password, mobile_number, full_name, profile_pic_url, role FROM students"
            );

            for (Map<String, Object> row : legacyStudents) {
                String username = (String) row.get("username");
                if (username == null || userRepository.findByUsername(username).isPresent()) {
                    continue;
                }

                User user = new User();
                user.setUsername(username);
                user.setPassword((String) row.get("password"));
                user.setMobileNumber((String) row.get("mobile_number"));
                user.setFullName((String) row.get("full_name"));
                user.setProfilePicUrl((String) row.get("profile_pic_url"));
                user.setRole((String) row.get("role"));
                userRepository.save(user);
            }
        };
    }

    private void dropStaleStudentForeignKeys(JdbcTemplate jdbcTemplate) {
        List<Map<String, Object>> staleConstraints = jdbcTemplate.queryForList("""
                SELECT TABLE_NAME, CONSTRAINT_NAME
                FROM information_schema.KEY_COLUMN_USAGE
                WHERE TABLE_SCHEMA = DATABASE()
                  AND REFERENCED_TABLE_NAME = 'students'
                GROUP BY TABLE_NAME, CONSTRAINT_NAME
                """);

        for (Map<String, Object> constraint : staleConstraints) {
            String tableName = (String) constraint.get("TABLE_NAME");
            String constraintName = (String) constraint.get("CONSTRAINT_NAME");
            jdbcTemplate.execute("ALTER TABLE `" + tableName + "` DROP FOREIGN KEY `" + constraintName + "`");
        }
    }
}
