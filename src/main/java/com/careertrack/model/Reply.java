package com.careertrack.model;

import java.util.Date;

import org.springframework.format.annotation.DateTimeFormat;

/**
 * 応募情報ごとの返信情報を管理するModelクラス。
 *
 * Firestoreの以下の場所に保存する。
 * users/{userId}/applications/{applicationId}/replies/{replyId}
 *
 * 企業や求人サイトからの連絡に対する返信状況、
 * 返信期限日、返信予定日などの管理情報を扱う。
 */
public class Reply {

    /**
     * FirestoreのドキュメントID
     *
     * 返信情報を個別に識別し、編集・削除するために使用する。
     */
    private String id;

    /**
     * 返信件名
     *
     * 例：スカウトへの返信、面接日程の回答、
     * 書類提出依頼への返信
     */
    private String replyTitle;

    /**
     * 返信状況
     *
     * PENDING：要返信
     * REPLIED：返信済み
     * WAITING：企業からの返信待ち
     * NOT_REQUIRED：返信不要
     */
    private String replyStatus;

    /**
     * 企業や求人サイトから連絡を受信した日
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date receivedDate;

    /**
     * 企業から指定された返信期限日
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date deadlineDate;

    /**
     * 自分で設定した返信予定日
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date plannedReplyDate;

    /**
     * 実際に返信した日
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date repliedDate;

    /**
     * 返信内容や確認事項などに関するメモ
     */
    private String memo;

    /**
     * 返信情報の登録日時
     */
    private Date createdAt;

    /**
     * 返信情報の最終更新日時
     */
    private Date updatedAt;

    /**
     * デフォルトコンストラクタ。
     *
     * Firestoreからデータを取得する際に使用する。
     */
    public Reply() {
    }

    /**
     * 返信IDを取得する。
     *
     * @return 返信ID
     */
    public String getId() {
        return id;
    }

    /**
     * 返信IDを設定する。
     *
     * @param id 返信ID
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 返信件名を取得する。
     *
     * @return 返信件名
     */
    public String getReplyTitle() {
        return replyTitle;
    }

    /**
     * 返信件名を設定する。
     *
     * @param replyTitle 返信件名
     */
    public void setReplyTitle(String replyTitle) {
        this.replyTitle = replyTitle;
    }

    /**
     * 返信状況を取得する。
     *
     * @return 返信状況
     */
    public String getReplyStatus() {
        return replyStatus;
    }

    /**
     * 返信状況を設定する。
     *
     * @param replyStatus 返信状況
     */
    public void setReplyStatus(String replyStatus) {
        this.replyStatus = replyStatus;
    }

    /**
     * 連絡受信日を取得する。
     *
     * @return 連絡受信日
     */
    public Date getReceivedDate() {
        return receivedDate;
    }

    /**
     * 連絡受信日を設定する。
     *
     * @param receivedDate 連絡受信日
     */
    public void setReceivedDate(Date receivedDate) {
        this.receivedDate = receivedDate;
    }

    /**
     * 返信期限日を取得する。
     *
     * @return 返信期限日
     */
    public Date getDeadlineDate() {
        return deadlineDate;
    }

    /**
     * 返信期限日を設定する。
     *
     * @param deadlineDate 返信期限日
     */
    public void setDeadlineDate(Date deadlineDate) {
        this.deadlineDate = deadlineDate;
    }

    /**
     * 返信予定日を取得する。
     *
     * @return 返信予定日
     */
    public Date getPlannedReplyDate() {
        return plannedReplyDate;
    }

    /**
     * 返信予定日を設定する。
     *
     * @param plannedReplyDate 返信予定日
     */
    public void setPlannedReplyDate(Date plannedReplyDate) {
        this.plannedReplyDate = plannedReplyDate;
    }

    /**
     * 実際の返信日を取得する。
     *
     * @return 実際の返信日
     */
    public Date getRepliedDate() {
        return repliedDate;
    }

    /**
     * 実際の返信日を設定する。
     *
     * @param repliedDate 実際の返信日
     */
    public void setRepliedDate(Date repliedDate) {
        this.repliedDate = repliedDate;
    }

    /**
     * メモを取得する。
     *
     * @return メモ
     */
    public String getMemo() {
        return memo;
    }

    /**
     * メモを設定する。
     *
     * @param memo メモ
     */
    public void setMemo(String memo) {
        this.memo = memo;
    }

    /**
     * 登録日時を取得する。
     *
     * @return 登録日時
     */
    public Date getCreatedAt() {
        return createdAt;
    }

    /**
     * 登録日時を設定する。
     *
     * @param createdAt 登録日時
     */
    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * 最終更新日時を取得する。
     *
     * @return 最終更新日時
     */
    public Date getUpdatedAt() {
        return updatedAt;
    }

    /**
     * 最終更新日時を設定する。
     *
     * @param updatedAt 最終更新日時
     */
    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }
}