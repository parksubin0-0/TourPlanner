package com.tour.util;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

// 설정값 읽기
//  1) config.properties       : 공통 설정 (GitHub에 올라감, API 키·DB 비밀번호는 비워 둠)
//  2) config-local.properties : 내 컴퓨터 전용 비밀 값 (API 키, DB 비밀번호) - .gitignore 로 GitHub에 올라가지 않음
//  같은 항목이 둘 다 있으면 2)의 값이 우선
public class Config {
    private static final Properties props = new Properties();

    static {
        if (!load("config.properties")) {
            System.err.println("[Config] config.properties 파일을 찾을 수 없습니다.");
        }
        load("config-local.properties");   // 없어도 됨 (없으면 config.properties 값만 사용)
    }

    private static boolean load(String fileName) {
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(fileName)) {
            if (in == null) return false;
            props.load(new InputStreamReader(in, StandardCharsets.UTF_8));   // 나중에 읽은 값이 덮어씀
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static String get(String key) {
        return props.getProperty(key, "").trim();
    }

    public static String get(String key, String defaultValue) {
        String v = get(key);
        return v.isEmpty() ? defaultValue : v;
    }
}
