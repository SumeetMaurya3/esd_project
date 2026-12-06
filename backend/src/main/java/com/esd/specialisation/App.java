package com.esd.specialisation;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

@SpringBootApplication
public class App {
    public static void main(String[] args) {
        SpringApplicationBuilder b = new SpringApplicationBuilder(App.class);
        // CLI commands run without starting the web server
        if (args.length > 0) b.web(WebApplicationType.NONE);
        b.run(args);
    }
}
