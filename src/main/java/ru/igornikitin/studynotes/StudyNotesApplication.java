package ru.igornikitin.studynotes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Веб-приложение для заметок и учебных карточек. */
@SpringBootApplication
@EnableJpaAuditing(setDates = false)
@EnableScheduling
public class StudyNotesApplication {

    /** Запускает приложение со встроенным веб-сервером. */
    public static void main(String[] args) {
        SpringApplication.run(StudyNotesApplication.class, args);
    }
}
