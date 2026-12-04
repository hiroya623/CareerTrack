package com.careertrack.service;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.careertrack.constant.ApplicationStatus;
import com.careertrack.dto.ApplicationListItem;
import com.careertrack.model.Application;
import com.careertrack.model.StatusHistory;
import com.careertrack.repository.ApplicationRepository;
import com.careertrack.repository.CompanyRepository;
import com.careertrack.repository.ReplyRepository;
import com.careertrack.repository.StatusHistoryRepository;

/**
 * 応募情報に関する業務処理を管理するServiceクラス
 *
 * 応募情報の入力チェック、登録、更新、取得、削除を担当する。
 * また、応募情報と企業情報の関連付けも管理する。
 */
@Service
public class ApplicationService {

    /**
     * 応募情報Repository
     */
    private final ApplicationRepository applicationRepository;

    /**
     * 企業情報Repository
     */
    private final CompanyRepository companyRepository;

    /**
     * ステータス変更履歴Repository
     */
    private final StatusHistoryRepository statusHistoryRepository;

    /**
     * 返信情報Repository
     */
    private final ReplyRepository replyRepository;

    /**
     * Repositoryを受け取るコンストラクタ
     *
     * @param applicationRepository   応募情報Repository
     * @param companyRepository       企業情報Repository
     * @param statusHistoryRepository ステータス変更履歴Repository
     * @param replyRepository         返信情報Repository
     */
    public ApplicationService(
            ApplicationRepository applicationRepository,
            CompanyRepository companyRepository,
            StatusHistoryRepository statusHistoryRepository,
            ReplyRepository replyRepository) {

        this.applicationRepository = applicationRepository;
        this.companyRepository = companyRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.replyRepository = replyRepository;
    }

    /**
     * 応募情報を新規登録する
     *
     * @param userId      ログインユーザーID
     * @param application 登録する応募情報
     * @return 登録した応募情報ID
     */
    public String register(String userId, Application application) {

        // 入力内容と関連企業の存在を確認する
        validateAndNormalize(userId, application);

        // 登録日時と更新日時を設定する
        Date now = new Date();
        application.setCreatedAt(now);
        application.setUpdatedAt(now);

        // 応募情報をFirestoreに保存する
        String applicationId = applicationRepository.save(
                userId,
                null,
                application);

        // 初期ステータスの履歴を保存する
        saveStatusHistory(
                userId,
                applicationId,
                null,
                application.getStatus(),
                now);

        return applicationId;
    }

    /**
     * 応募情報を更新する
     *
     * @param userId        ログインユーザーID
     * @param applicationId 応募情報ID
     * @param application   更新する応募情報
     */
    public void update(
            String userId,
            String applicationId,
            Application application) {

        // 応募情報IDを確認する
        validateApplicationId(applicationId);

        // 更新対象の応募情報を取得する
        Application existingApplication = applicationRepository.findById(userId, applicationId);

        if (existingApplication == null) {
            throw new IllegalArgumentException(
                    "更新対象の応募情報が見つかりません。");
        }

        // 変更前のステータスを保持する
        String previousStatus = existingApplication.getStatus();

        // 入力内容と関連企業の存在を確認する
        validateAndNormalize(userId, application);

        // 登録日時は維持し、更新日時だけ変更する
        Date now = new Date();
        application.setCreatedAt(existingApplication.getCreatedAt());
        application.setUpdatedAt(now);

        // 応募情報を更新する
        applicationRepository.save(userId, applicationId, application);

        // ステータスが変更された場合だけ履歴を保存する
        if (!Objects.equals(
                previousStatus,
                application.getStatus())) {

            saveStatusHistory(
                    userId,
                    applicationId,
                    previousStatus,
                    application.getStatus(),
                    now);
        }
    }

    /**
     * 応募情報をIDで1件取得する
     *
     * @param userId        ログインユーザーID
     * @param applicationId 応募情報ID
     * @return 応募情報。存在しない場合はnull
     */
    public Application findById(String userId, String applicationId) {

        if (!StringUtils.hasText(applicationId)) {
            return null;
        }

        return applicationRepository.findById(userId, applicationId);
    }

    /**
     * ログインユーザーの応募情報を全件取得する
     *
     * @param userId ログインユーザーID
     * @return 応募情報一覧
     */
    public List<Application> findAll(String userId) {

        return applicationRepository.findAll(userId);
    }

    /**
     * 指定企業に紐付く応募情報を取得する
     *
     * 選考状況の優先順位で並び替え、
     * 同じ選考状況の場合は応募日の新しい順に表示する。
     *
     * @param userId    ログインユーザーID
     * @param companyId 企業ID
     * @return 並び替え済みの応募情報一覧
     */
    public List<ApplicationListItem> findByCompanyId(
            String userId,
            String companyId) {

        // 企業IDの入力を確認する
        if (!StringUtils.hasText(companyId)) {
            throw new IllegalArgumentException(
                    "企業IDが指定されていません。");
        }

        // 指定企業が存在することを確認する
        if (!companyRepository.existsById(userId, companyId)) {
            throw new IllegalArgumentException(
                    "指定された企業情報が見つかりません。");
        }

        // 指定企業の応募情報を取得する
        List<ApplicationListItem> applications = applicationRepository.findByCompanyId(userId, companyId);

        // 選考状況の優先順位と応募日で並び替える
        return applications.stream()
                .sorted(
                        Comparator
                                .comparingInt(
                                        (ApplicationListItem application) -> getStatusPriority(application.getStatus()))
                                .thenComparing(
                                        ApplicationListItem::getAppliedAt,
                                        Comparator.nullsLast(
                                                Comparator.reverseOrder())))
                .toList();
    }

    /**
     * 応募・選考状況の表示優先順位を取得する
     *
     * 数値が小さいほど優先的に表示する。
     *
     * @param status 応募・選考状況
     * @return 表示優先順位
     */
    private int getStatusPriority(String status) {

        // ステータスが未設定の場合は最後に表示する
        if (status == null) {
            return 99;
        }

        return switch (status) {
            case ApplicationStatus.INTERVIEW -> 1;
            case ApplicationStatus.DOCUMENTS -> 2;
            case ApplicationStatus.CASUAL_INTERVIEW -> 3;
            case ApplicationStatus.SCOUT -> 4;
            case ApplicationStatus.INTERESTED -> 5;
            case ApplicationStatus.ACCEPTED -> 6;
            case ApplicationStatus.REJECTED -> 7;
            case ApplicationStatus.DECLINED -> 8;
            default -> 99;
        };
    }

    /**
     * 指定された応募情報のステータス変更履歴を取得する
     *
     * @param userId        ログインユーザーID
     * @param applicationId 応募情報ID
     * @return ステータス変更履歴一覧
     */
    public List<StatusHistory> findStatusHistories(
            String userId,
            String applicationId) {

        // 応募情報IDを確認する
        validateApplicationId(applicationId);

        // 応募情報の存在を確認する
        if (!applicationRepository.existsById(userId, applicationId)) {
            throw new IllegalArgumentException(
                    "応募情報が見つかりません。");
        }

        // ステータス変更履歴を取得する
        return statusHistoryRepository.findAll(userId, applicationId);
    }

    /**
     * 応募情報を削除する
     *
     * 関連する返信情報が登録されている場合は、
     * 応募情報の削除を許可しない。
     *
     * @param userId        ログインユーザーID
     * @param applicationId 応募情報ID
     */
    public void delete(String userId, String applicationId) {

        // 応募情報IDを確認する
        validateApplicationId(applicationId);

        // 削除対象の存在を確認する
        if (!applicationRepository.existsById(userId, applicationId)) {
            throw new IllegalArgumentException(
                    "削除対象の応募情報が見つかりません。");
        }

        // 関連する返信情報が存在する場合は削除を許可しない
        if (replyRepository.existsByApplicationId(userId, applicationId)) {
            throw new IllegalArgumentException(
                    "返信情報が登録されているため、応募情報を削除できません。"
                            + "先に関連する返信情報をすべて削除してください。");
        }

        // 応募情報を削除する
        applicationRepository.deleteById(userId, applicationId);
    }

    /**
     * 応募情報の入力内容を確認・整理する
     *
     * @param userId      ログインユーザーID
     * @param application 入力された応募情報
     */
    private void validateAndNormalize(
            String userId,
            Application application) {

        // 応募情報が指定されていることを確認する
        if (application == null) {
            throw new IllegalArgumentException(
                    "応募情報が指定されていません。");
        }

        // 企業IDが入力されていることを確認する
        if (!StringUtils.hasText(application.getCompanyId())) {
            throw new IllegalArgumentException(
                    "関連する企業を指定してください。");
        }

        // 関連付ける企業がログインユーザーの所有する企業か確認する
        if (!companyRepository.existsById(
                userId,
                application.getCompanyId())) {

            throw new IllegalArgumentException(
                    "関連付ける企業情報が見つかりません。");
        }

        // 求人名が入力されている場合は前後の空白を除去する
        if (application.getJobTitle() != null) {
            application.setJobTitle(
                    application.getJobTitle().trim());
        }

        // 求人サイト名の前後の空白を除去する
        // 未入力の場合はnullに統一する
        application.setJobSiteName(
                normalizeOptionalText(application.getJobSiteName()));

        // 求人掲載URLの前後の空白を除去する
        // 未入力の場合はnullに統一する
        application.setJobPostingUrl(
                normalizeOptionalText(application.getJobPostingUrl()));

        // 求人掲載URLの形式を確認する
        validateJobPostingUrl(application.getJobPostingUrl());

        // 応募・選考状況が入力されていることを確認する
        if (!StringUtils.hasText(application.getStatus())) {
            throw new IllegalArgumentException(
                    "応募・選考状況を指定してください。");
        }

        // 応募・選考状況が許可された値か確認する
        List<String> allowedStatuses = List.of(
                ApplicationStatus.INTERESTED,
                ApplicationStatus.SCOUT,
                ApplicationStatus.CASUAL_INTERVIEW,
                ApplicationStatus.DOCUMENTS,
                ApplicationStatus.INTERVIEW,
                ApplicationStatus.ACCEPTED,
                ApplicationStatus.REJECTED,
                ApplicationStatus.DECLINED);

        if (!allowedStatuses.contains(application.getStatus())) {
            throw new IllegalArgumentException(
                    "指定された応募・選考状況は使用できません。");
        }

        // メモが入力されている場合は前後の空白を除去する
        if (application.getMemo() != null) {
            application.setMemo(application.getMemo().trim());
        }
    }

    /**
     * 任意入力項目の文字列を整理する
     *
     * 前後の空白を除去し、
     * 未入力または空白のみの場合はnullを返す。
     *
     * @param value 入力された文字列
     * @return 整理後の文字列
     */
    private String normalizeOptionalText(String value) {

        if (!StringUtils.hasText(value)) {
            return null;
        }

        return value.strip();
    }

    /**
     * 求人掲載URLの形式を確認する
     *
     * 未入力の場合は許可する。
     * 入力されている場合はHTTP・HTTPS形式のみ許可する。
     *
     * @param jobPostingUrl 求人掲載URL
     */
    private void validateJobPostingUrl(String jobPostingUrl) {

        // 任意項目のため、未入力の場合は検証しない
        if (jobPostingUrl == null) {
            return;
        }

        try {

            // 入力された文字列をURIに変換する
            URI uri = new URI(jobPostingUrl);

            // URLのスキームを取得する
            String scheme = uri.getScheme();

            // HTTP・HTTPS以外のURLは許可しない
            if (!"http".equalsIgnoreCase(scheme)
                    && !"https".equalsIgnoreCase(scheme)) {

                throw new IllegalArgumentException(
                        "求人掲載URLはhttp://またはhttps://から始まるURLを入力してください。");
            }

            // ホスト名が存在することを確認する
            if (!StringUtils.hasText(uri.getHost())) {

                throw new IllegalArgumentException(
                        "正しい求人掲載URLを入力してください。");
            }

            // ユーザー認証情報を含むURLは許可しない
            if (uri.getUserInfo() != null) {

                throw new IllegalArgumentException(
                        "認証情報を含む求人掲載URLは登録できません。");
            }

        } catch (URISyntaxException e) {

            throw new IllegalArgumentException(
                    "正しい求人掲載URLを入力してください。");
        }
    }

    /**
     * 応募情報IDの入力値を検証する。
     *
     * @param applicationId 検証する応募情報ID
     */
    private void validateApplicationId(String applicationId) {

        if (!StringUtils.hasText(applicationId)) {
            throw new IllegalArgumentException(
                    "応募情報IDが指定されていません。");
        }
    }

    /**
     * 応募情報のステータス変更履歴を保存する。
     *
     * @param userId         ログインユーザーID
     * @param applicationId  応募情報ID
     * @param previousStatus 変更前のステータス
     * @param newStatus      変更後のステータス
     * @param changedAt      変更日時
     */
    private void saveStatusHistory(
            String userId,
            String applicationId,
            String previousStatus,
            String newStatus,
            Date changedAt) {

        // ステータス変更履歴を作成する
        StatusHistory history = new StatusHistory();

        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setChangedAt(changedAt);
        history.setMemo(null);

        // ステータス変更履歴を保存する
        statusHistoryRepository.save(
                userId,
                applicationId,
                history);
    }
}
