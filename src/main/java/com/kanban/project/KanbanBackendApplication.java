package com.kanban.project;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

import java.awt.Desktop;
import java.net.URI;

@SpringBootApplication
public class KanbanBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(
            KanbanBackendApplication.class, args
        );
    }

    // Tu dong mo trinh duyet khi Spring Boot khoi dong
    @EventListener(ApplicationReadyEvent.class)
    public void openBrowserAfterStartup() {

        String url = "http://localhost:8086/index.html";

        System.out.println(
            "Dang mo ung dung Kanban: " + url
        );

        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(
                    new URI(url)
                );
            } else {
                // Du phong cho moi truong khong ho tro Desktop
                Runtime.getRuntime().exec(
                    new String[]{
                        "rundll32",
                        "url.dll,FileProtocolHandler",
                        url
                    }
                );
            }
        } catch (Exception e) {
            System.out.println(
                "Khong the tu dong mo trinh duyet."
            );
            System.out.println(
                "Hay truy cap thu cong: " + url
            );
        }
    }
}