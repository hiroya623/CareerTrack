package com.careertrack.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * 日付・日時に関する共通処理を提供する
 * ユーティリティクラス。
 *
 * Date型からLocalDate型・LocalDateTime型への変換や、
 * 日付の超過判定などを行う。
 */
public final class DateUtils {

    /**
     * インスタンスの生成を禁止する。
     */
    private DateUtils() {
    }

    /**
     * Date型をLocalDate型に変換する。
     *
     * @param date 変換対象の日付
     * @return 変換後の日付。未設定の場合はnull
     */
    public static LocalDate toLocalDate(Date date) {

        if (date == null) {
            return null;
        }

        return date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    /**
     * Date型をLocalDateTime型に変換する。
     *
     * @param date 変換対象の日時
     * @return 変換後の日時。未設定の場合はnull
     */
    public static LocalDateTime toLocalDateTime(Date date) {

        if (date == null) {
            return null;
        }

        return date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
    }

    /**
     * 指定された日付が基準日より前かどうかを判定する。
     *
     * @param date  判定対象の日付
     * @param today 基準日
     * @return 日付を超過している場合はtrue
     */
    public static boolean isOverdue(
            LocalDate date,
            LocalDate today) {

        return date != null && date.isBefore(today);
    }
}