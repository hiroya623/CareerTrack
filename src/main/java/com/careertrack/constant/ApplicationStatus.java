package com.careertrack.constant;

/**
 * 応募・選考状況の共通定数を管理するクラス。
 *
 * ControllerやServiceで使用するステータスの値を
 * 一元管理する。
 *
 * Firestoreに保存する既存の文字列と同じ値を使用する。
 */
public final class ApplicationStatus {

    /**
     * 気になる企業
     */
    public static final String INTERESTED = "INTERESTED";

    /**
     * スカウト
     */
    public static final String SCOUT = "SCOUT";

    /**
     * カジュアル面談
     */
    public static final String CASUAL_INTERVIEW = "CASUAL_INTERVIEW";

    /**
     * 書類選考
     */
    public static final String DOCUMENTS = "DOCUMENTS";

    /**
     * 面接
     */
    public static final String INTERVIEW = "INTERVIEW";

    /**
     * 採用
     */
    public static final String ACCEPTED = "ACCEPTED";

    /**
     * 不採用
     */
    public static final String REJECTED = "REJECTED";

    /**
     * 辞退
     */
    public static final String DECLINED = "DECLINED";

    /**
     * インスタンスの生成を禁止する。
     */
    private ApplicationStatus() {
    }
}