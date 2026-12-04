package com.careertrack.constant;

/**
 * カレンダー画面で使用する共通定数を管理するクラス。
 *
 * Controller、Service、DTOで使用する時間軸や
 * 予定の表示時間に関する設定値を一元管理する。
 */
public final class CalendarConstants {

    /**
     * 週間カレンダーの表示開始時刻
     */
    public static final int WEEK_START_HOUR = 7;

    /**
     * 週間カレンダーの表示終了時刻
     *
     * 27時は翌日の午前3時を表す。
     */
    public static final int WEEK_END_HOUR = 27;

    /**
     * 翌日の予定を前日に表示する際の境界時刻
     */
    public static final int NEXT_DAY_BOUNDARY_HOUR = WEEK_END_HOUR % 24;

    /**
     * 週間カレンダーの時間軸全体の長さ（分）
     */
    public static final int TOTAL_MINUTES = (WEEK_END_HOUR - WEEK_START_HOUR) * 60;

    /**
     * 予定の標準表示時間（分）
     *
     * 面談・面接は原則60分として表示する。
     */
    public static final int DEFAULT_DURATION_MINUTES = 60;

    /**
     * インスタンスの生成を禁止する。
     */
    private CalendarConstants() {
    }
}