package ru.igornikitin.studynotes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Веб-приложение для заметок и учебных карточек. */
@SpringBootApplication
@EnableJpaAuditing(setDates = false)
public class StudyNotesApplication {

    /** Запускает приложение со встроенным веб-сервером. */
    public static void main(String[] args) {
        SpringApplication.run(StudyNotesApplication.class, args);
    }
}
