package com.maha.krikbuzz;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class KrikbuzzApplication {
  public static void main(String[] args) {
    SpringApplication.run(KrikbuzzApplication.class, args);
  }
}