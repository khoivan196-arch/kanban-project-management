package com.kanban.project.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordGenerator {

    public static void main(String[] args) {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String password = "Kanban@123";

        String hash = encoder.encode(password);

        System.out.println("Password: " + password);
        System.out.println("BCrypt: " + hash);
        System.out.println("Length: " + hash.length());
        System.out.println("Match: " + encoder.matches(password, hash));

        System.out.println();

        System.out.println(
            "UPDATE qlkanban_v2.users "
            + "SET password_hash = '" + hash + "', "
            + "email = 'admin@gmail.com', "
            + "is_active = 1 "
            + "WHERE system_role = 'ADMIN';"
        );
    }
}