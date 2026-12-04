package com.careertrack.dto;

import java.util.Date;

/**
 * ホーム画面のタスク一覧に表示する情報を管理するDTOクラス。
 *
 * 企業ごとに登録されている以下の情報を集約する。
 *
 * ・応募・選考情報
 * ・提出書類情報
 * ・面談・面接情報
 * ・返信情報
 *
 * タスク専用のデータはFirestoreに保存せず、
 * 既存の登録情報から画面表示用のデータを生成する。
 */
public class TaskListItem {

    /**
     * 元の登録情報のドキュメントID
     *
     * 応募ID、書類ID、面談・面接ID、返信IDのいずれか。
     */
    private String sourceId;

    /**
     * タスクの分類
     *
     * APPLICATION：応募・選考
     * DOCUMENT：提出書類
     * INTERVIEW：面談・面接
     * REPLY：返信対応
     */
    private String taskType;

    /**
     * 関連企業のID
     *
     * 企業詳細画面への画面遷移に使用する。
     */
    private String companyId;

    /**
     * 関連企業の名称
     */
    private String companyName;

    /**
     * タスクの表示名
     *
     * 例：
     * 応募検討
     * 履歴書の提出
     * 一次面接
     * 面接候補日への回答
     */
    private String title;

    /**
     * 関連する応募職種・求人名
     *
     * 応募・選考タスクや返信対応タスクにおいて、
     * どの応募情報に関連するタスクかを表示するために使用する。
     */
    private String jobTitle;

    /**
     * 元の登録情報の状況
     *
     * 応募・選考の場合は選考ステータス、
     * 提出書類の場合は提出状況、
     * 面談・面接の場合は実施形式、
     * 返信対応の場合は返信状況を格納する。
     */
    private String status;

    /**
     * 対応予定日・予定日時
     *
     * 提出書類の場合：提出予定日
     * 面談・面接の場合：実施予定日時
     * 返信対応の場合：返信予定日
     * 応募・選考の場合：未設定
     */
    private Date plannedDate;

    /**
     * 対応期限日
     *
     * 提出書類の場合：提出期限日
     * 返信対応の場合：返信期限日
     */
    private Date deadlineDate;

    /**
     * 対応期限を超過しているかどうか
     *
     * 提出期限日または返信期限日が
     * 本日より前の場合にtrueを設定する。
     */
    private boolean deadlineOverdue;

    /**
     * 対応予定日を超過しているかどうか
     *
     * 提出予定日または返信予定日が
     * 本日より前の場合にtrueを設定する。
     */
    private boolean plannedDateOverdue;

    /**
     * デフォルトコンストラクタ
     */
    public TaskListItem() {
    }

    // sourceIdの取得・設定
    public String getSourceId() {
        return sourceId;
    }

    public void setSourceId(String sourceId) {
        this.sourceId = sourceId;
    }

    // taskTypeの取得・設定
    public String getTaskType() {
        return taskType;
    }

    public void setTaskType(String taskType) {
        this.taskType = taskType;
    }

    // companyIdの取得・設定
    public String getCompanyId() {
        return companyId;
    }

    public void setCompanyId(String companyId) {
        this.companyId = companyId;
    }

    // companyNameの取得・設定
    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    // titleの取得・設定
    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    // jobTitleの取得・設定
    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    // statusの取得・設定
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    // plannedDateの取得・設定
    public Date getPlannedDate() {
        return plannedDate;
    }

    public void setPlannedDate(Date plannedDate) {
        this.plannedDate = plannedDate;
    }

    // deadlineDateの取得・設定
    public Date getDeadlineDate() {
        return deadlineDate;
    }

    public void setDeadlineDate(Date deadlineDate) {
        this.deadlineDate = deadlineDate;
    }

    // deadlineOverdueの取得・設定
    public boolean isDeadlineOverdue() {
        return deadlineOverdue;
    }

    public void setDeadlineOverdue(boolean deadlineOverdue) {
        this.deadlineOverdue = deadlineOverdue;
    }

    // plannedDateOverdueの取得・設定
    public boolean isPlannedDateOverdue() {
        return plannedDateOverdue;
    }

    public void setPlannedDateOverdue(boolean plannedDateOverdue) {
        this.plannedDateOverdue = plannedDateOverdue;
    }
}