package org.rrc.disaster_response_system.config;

import org.rrc.disaster_response_system.entity.User;
import java.util.Set;
import org.rrc.disaster_response_system.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("dev")
public class DevDataLoader {

    @Bean
    CommandLineRunner seedUsers(UserRepository users, PasswordEncoder encoder) {
        return args -> {
            if (users.findByUsername("admin").isEmpty()) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setPassword(encoder.encode("admin123"));
                admin.setFullName("Dev Admin");
                admin.setEmail("admin@example.com");
                admin.setPhone("+250700000000");
                admin.addRole(User.Role.ADMIN);
                admin.setOrganization(User.Organization.RRC);
                users.save(admin);
            }
            if (users.findByUsername("officer").isEmpty()) {
                User officer = new User();
                officer.setUsername("officer");
                officer.setPassword(encoder.encode("officer123"));
                officer.setFullName("Dev Officer");
                officer.setEmail("officer@example.com");
                officer.setPhone("+250711111111");
                officer.addRole(User.Role.DISASTER_OFFICER);
                officer.setOrganization(User.Organization.RRC);
                users.save(officer);
            }
            if (users.findByUsername("responder").isEmpty()) {
                User responder = new User();
                responder.setUsername("responder");
                responder.setPassword(encoder.encode("responder123"));
                responder.setFullName("Dev Responder");
                responder.setEmail("responder@example.com");
                responder.setPhone("+250722222222");
                responder.addRole(User.Role.FIELD_RESPONDER);
                responder.setOrganization(User.Organization.RRC);
                users.save(responder);
            }
            if (users.findByUsername("citizen").isEmpty()) {
                User citizen = new User();
                citizen.setUsername("citizen");
                citizen.setPassword(encoder.encode("citizen123"));
                citizen.setFullName("Dev Citizen");
                citizen.setEmail("citizen@example.com");
                citizen.setPhone("+250733333333");
                citizen.addRole(User.Role.CITIZEN);
                citizen.setOrganization(User.Organization.PUBLIC);
                users.save(citizen);
            }
        };
    }
}
