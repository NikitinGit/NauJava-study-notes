package ru.igornikitin.studynotes.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.ui.Model;

import ru.igornikitin.studynotes.domain.user.UserRole;

/** Общие данные для шапки сайта. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SiteHeader {

    /** Показывает ссылку на JavaMelody только администратору. */
    public static void addMonitoringAccess(Model model, HttpServletRequest request) {
        model.addAttribute("canViewMonitoring", request.isUserInRole(UserRole.ADMIN.name()));
    }
}
