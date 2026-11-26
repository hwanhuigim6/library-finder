package com.libraryfinder.config;

/** 필요한 환경변수가 없을 때. 메시지에는 변수 이름만 들어간다. */
public class MissingConfigException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String name;

    public MissingConfigException(String name) {
        super("서버 환경변수 " + name + "가 설정되지 않았습니다. README의 '환경변수'를 참고해 설정한 뒤 서버를 다시 시작하세요.");
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
