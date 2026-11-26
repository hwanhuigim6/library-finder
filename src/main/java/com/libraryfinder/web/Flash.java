package com.libraryfinder.web;

import java.io.Serializable;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * redirect 뒤 화면에 한 번만 보여 줄 메시지 (POST → redirect → GET, PRG 패턴).
 * level은 Bootstrap alert 색 이름 (success, info, warning, danger).
 */
public record Flash(String level, String message) implements Serializable {

    private static final String KEY = "flash";

    public static void put(HttpServletRequest request, String level, String message) {
        request.getSession().setAttribute(KEY, new Flash(level, message));
    }

    /** 꺼내면서 지운다. 없으면 null. */
    public static Flash take(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Flash flash = (Flash) session.getAttribute(KEY);
        session.removeAttribute(KEY);
        return flash;
    }
}
