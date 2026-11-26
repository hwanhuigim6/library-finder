package com.libraryfinder.web;

import java.security.SecureRandom;
import java.util.HexFormat;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 방문자(브라우저) 구분. 로그인 없이, 처음 온 브라우저에 무작위 ID 쿠키를 주고 그 ID로 관심 목록을 나눈다.
 * (공개 배포 전에는 사용자 1명 전제였다 — 주소를 공개하면 모든 방문자가 한 목록을 함께 고치게 되므로 바꿨다.)
 *
 * 쿠키: 1년, HttpOnly(스크립트에서 못 읽음), SameSite=Lax(다른 사이트에서 보낸 POST에는 붙지 않음),
 * https로 들어온 요청이면 Secure.
 * 소장·대출 수집 결과(holding_fetch, holding, loan_check)는 방문자와 관계없는 공용 데이터라 함께 쓴다.
 */
public final class Visitor {

    static final String COOKIE = "lf_id";
    private static final int ONE_YEAR = 365 * 24 * 60 * 60;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ATTR = Visitor.class.getName();

    private Visitor() {
    }

    /** 이 요청의 방문자 ID (32자리 16진수). 쿠키가 없거나 형식이 틀리면 새로 만들어 쿠키로 보낸다. 응답을 쓰기 전에 부른다. */
    public static String id(HttpServletRequest req, HttpServletResponse resp) {
        Object cached = req.getAttribute(ATTR);
        if (cached instanceof String s) {
            return s;
        }
        String id = null;
        if (req.getCookies() != null) {
            for (Cookie c : req.getCookies()) {
                if (COOKIE.equals(c.getName()) && isValid(c.getValue())) {
                    id = c.getValue();
                }
            }
        }
        if (id == null) {
            id = newId();
            Cookie c = new Cookie(COOKIE, id);
            c.setPath(req.getContextPath().isEmpty() ? "/" : req.getContextPath());
            c.setMaxAge(ONE_YEAR);
            c.setHttpOnly(true);
            c.setSecure(req.isSecure());
            c.setAttribute("SameSite", "Lax");
            resp.addCookie(c);
        }
        req.setAttribute(ATTR, id);
        return id;
    }

    static boolean isValid(String id) {
        return id != null && id.matches("[0-9a-f]{32}");
    }

    static String newId() {
        byte[] b = new byte[16];
        RANDOM.nextBytes(b);
        return HexFormat.of().formatHex(b);
    }
}
