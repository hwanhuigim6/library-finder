package com.libraryfinder.web;

import java.util.logging.Level;
import java.util.logging.Logger;

import com.libraryfinder.config.MissingConfigException;

/**
 * 화면에 보여 줄 DB 오류 문구.
 * SQL 오류 원문에는 테이블 이름·서버 주소 같은 내부 정보가 들어갈 수 있으므로, 공개 서버에서는 화면에 내지 않고 서버 로그에만 남긴다.
 * 환경변수가 빠진 경우(MissingConfigException)는 비밀값이 아니라 변수 이름만 있으므로 그대로 보여 준다.
 */
final class Errors {

    private static final Logger LOG = Logger.getLogger(Errors.class.getName());

    private Errors() {
    }

    /** @param action "담지", "관심 목록을 읽지"처럼 "…못했습니다" 앞에 올 말 */
    static String db(String action, Exception e) {
        if (e instanceof MissingConfigException) {
            return e.getMessage();
        }
        LOG.log(Level.WARNING, "DB 오류: " + action, e);
        return "DB 오류로 " + action + " 못했습니다. 잠시 후 다시 시도하세요. (자세한 내용은 서버 로그에 남겼습니다)";
    }
}
