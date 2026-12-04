package com.careertrack.constant;

/**
 * 書類提出状況の共通定数を管理するクラス。
 *
 * Serviceなどで使用する書類提出状況の値を
 * 一元管理する。
 *
 * Firestoreに保存する既存の文字列と同じ値を使用する。
 */
public final class DocumentStatus {

    /**
     * 未提出
     */
    public static final String NOT_SUBMITTED = "NOT_SUBMITTED";

    /**
     * 提出済み
     */
    public static final String SUBMITTED = "SUBMITTED";

    /**
     * インスタンスの生成を禁止する。
     */
    private DocumentStatus() {
    }
}