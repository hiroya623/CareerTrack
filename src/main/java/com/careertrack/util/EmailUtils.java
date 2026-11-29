package com.careertrack.util;

import java.util.Locale;

/**
 * メールアドレスに関する共通処理を管理するクラス。
 */
public final class EmailUtils {

    /**
     * インスタンスの生成を禁止する。
     */
    private EmailUtils() {
    }

    /**
     * メールアドレスを正規化する。
     *
     * 前後の空白を除去し、小文字に統一する。
     *
     * @param email 正規化するメールアドレス
     * @return 正規化後のメールアドレス
     */
    public static String normalize(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }
}