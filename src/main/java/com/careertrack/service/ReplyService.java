package com.careertrack.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.careertrack.model.Reply;
import com.careertrack.repository.ApplicationRepository;
import com.careertrack.repository.ReplyRepository;
import com.careertrack.util.DateUtils;

/**
 * 応募情報ごとの返信情報を管理するServiceクラス。
 *
 * 返信情報の入力チェック、登録・更新・取得・削除、
 * 表示順の制御などの業務処理を担当する。
 */
@Service
public class ReplyService {

        /**
         * 返信件名の最大文字数
         */
        private static final int MAX_TITLE_LENGTH = 100;

        /**
         * メモの最大文字数
         */
        private static final int MAX_MEMO_LENGTH = 5000;

        /**
         * 使用可能な返信ステータス
         */
        private static final Set<String> VALID_STATUSES = Set.of(
                        "PENDING",
                        "REPLIED",
                        "WAITING",
                        "NOT_REQUIRED");

        /**
         * 返信情報を操作するRepository
         */
        private final ReplyRepository replyRepository;

        /**
         * 応募情報を操作するRepository
         */
        private final ApplicationRepository applicationRepository;

        /**
         * コンストラクタ。
         *
         * @param replyRepository       返信情報Repository
         * @param applicationRepository 応募情報Repository
         */
        public ReplyService(
                        ReplyRepository replyRepository,
                        ApplicationRepository applicationRepository) {

                this.replyRepository = replyRepository;
                this.applicationRepository = applicationRepository;
        }

        /**
         * 返信情報を新規登録する。
         *
         * @param userId        ログインユーザーID
         * @param applicationId 応募ID
         * @param reply         登録する返信情報
         * @return 登録した返信ID
         */
        public String register(
                        String userId,
                        String applicationId,
                        Reply reply) {

                // 応募情報の存在を確認する
                validateApplication(userId, applicationId);

                // 返信情報の入力内容を確認する
                validateAndNormalize(reply);

                // 登録日時と更新日時を設定する
                Date now = new Date();

                reply.setCreatedAt(now);
                reply.setUpdatedAt(now);

                // 返信情報を保存する
                return replyRepository.save(
                                userId,
                                applicationId,
                                null,
                                reply);
        }

        /**
         * 返信情報を更新する。
         *
         * @param userId        ログインユーザーID
         * @param applicationId 応募ID
         * @param replyId       返信ID
         * @param reply         更新する返信情報
         */
        public void update(
                        String userId,
                        String applicationId,
                        String replyId,
                        Reply reply) {

                // 更新対象の返信情報を取得する
                Reply existingReply = findById(
                                userId,
                                applicationId,
                                replyId);

                // 返信情報の入力内容を確認する
                validateAndNormalize(reply);

                // 元の登録日時を維持する
                reply.setCreatedAt(existingReply.getCreatedAt());

                // 最終更新日時を設定する
                reply.setUpdatedAt(new Date());

                // 返信情報を更新する
                replyRepository.save(
                                userId,
                                applicationId,
                                replyId,
                                reply);
        }

        /**
         * 返信情報をIDで1件取得する。
         *
         * @param userId        ログインユーザーID
         * @param applicationId 応募ID
         * @param replyId       返信ID
         * @return 返信情報
         */
        public Reply findById(
                        String userId,
                        String applicationId,
                        String replyId) {

                // 応募情報の存在を確認する
                validateApplication(userId, applicationId);

                // 返信IDの入力内容を確認する
                if (replyId == null || replyId.isBlank()
                                || replyId.contains("/")) {

                        throw new IllegalArgumentException(
                                        "返信IDの指定が正しくありません。");
                }

                // 返信情報を取得する
                Reply reply = replyRepository.findById(
                                userId,
                                applicationId,
                                replyId);

                if (reply == null) {

                        throw new IllegalArgumentException(
                                        "指定された返信情報が存在しません。");
                }

                return reply;
        }

        /**
         * 指定された応募情報の返信情報をすべて取得する。
         *
         * 返信状況や返信期限日、返信予定日に応じて、
         * 対応が必要な返信情報を優先的に表示する。
         *
         * @param userId        ログインユーザーID
         * @param applicationId 応募ID
         * @return 並び替え済みの返信情報一覧
         */
        public List<Reply> findAll(
                        String userId,
                        String applicationId) {

                // 応募情報の存在を確認する
                validateApplication(userId, applicationId);

                // 指定された応募情報の返信一覧を取得する
                List<Reply> replies = replyRepository.findAll(
                                userId,
                                applicationId);

                // 本日の日付を取得する
                LocalDate today = LocalDate.now();

                // 優先順位と日付で並び替える
                return replies.stream()
                                .sorted(
                                                Comparator
                                                                .comparingInt(
                                                                                (Reply reply) -> getReplyPriority(reply,
                                                                                                today))
                                                                .thenComparing(
                                                                                reply -> getReplySortDate(reply, today),
                                                                                Comparator.nullsLast(
                                                                                                Comparator.naturalOrder()))
                                                                .thenComparing(
                                                                                this::getReplyDescendingSortDate,
                                                                                Comparator.nullsLast(
                                                                                                Comparator.reverseOrder()))
                                                                .thenComparing(
                                                                                Reply::getUpdatedAt,
                                                                                Comparator.nullsLast(
                                                                                                Comparator.reverseOrder()))
                                                                .thenComparing(
                                                                                Reply::getId,
                                                                                Comparator.nullsLast(
                                                                                                Comparator.naturalOrder())))
                                .toList();
        }

        /**
         * 返信情報の表示優先順位を取得する。
         *
         * 1：返信期限超過
         * 2：返信予定日超過
         * 3：要返信・日付設定あり
         * 4：要返信・日付未設定
         * 5：企業からの返信待ち
         * 6：返信済み
         * 7：返信不要
         * 99：不明なステータス
         *
         * @param reply 返信情報
         * @param today 本日の日付
         * @return 表示優先順位
         */
        private int getReplyPriority(
                        Reply reply,
                        LocalDate today) {

                String status = reply.getReplyStatus();

                if ("WAITING".equals(status)) {
                        return 5;
                }

                if ("REPLIED".equals(status)) {
                        return 6;
                }

                if ("NOT_REQUIRED".equals(status)) {
                        return 7;
                }

                if (!isPending(reply)) {
                        return 99;
                }

                // 返信期限日と返信予定日を取得する
                LocalDate deadlineDate = DateUtils.toLocalDate(reply.getDeadlineDate());

                LocalDate plannedDate = DateUtils.toLocalDate(reply.getPlannedReplyDate());

                // 返信期限日を超過している場合
                if (DateUtils.isOverdue(deadlineDate, today)) {
                        return 1;
                }

                // 返信予定日を超過している場合
                if (DateUtils.isOverdue(plannedDate, today)) {
                        return 2;
                }

                // いずれかの日付が設定されている場合
                if (deadlineDate != null || plannedDate != null) {
                        return 3;
                }

                // 両方の日付が未設定の場合
                return 4;
        }

        /**
         * 昇順で並び替える際に使用する日付を取得する。
         *
         * 返信期限超過の場合は返信期限日、
         * 返信予定日超過の場合は返信予定日を使用する。
         *
         * それ以外の要返信情報は、
         * 返信期限日と返信予定日の早い方を使用する。
         *
         * @param reply 返信情報
         * @param today 本日の日付
         * @return 並び替えに使用する日付
         */
        private LocalDate getReplySortDate(
                        Reply reply,
                        LocalDate today) {

                // 要返信以外は降順で並び替える
                if (!isPending(reply)) {
                        return null;
                }

                LocalDate deadlineDate = DateUtils.toLocalDate(reply.getDeadlineDate());

                LocalDate plannedDate = DateUtils.toLocalDate(reply.getPlannedReplyDate());

                // 返信期限超過の場合
                if (DateUtils.isOverdue(deadlineDate, today)) {
                        return deadlineDate;
                }

                // 返信予定日超過の場合
                if (DateUtils.isOverdue(plannedDate, today)) {
                        return plannedDate;
                }

                // 返信期限日が未設定の場合
                if (deadlineDate == null) {
                        return plannedDate;
                }

                // 返信予定日が未設定の場合
                if (plannedDate == null) {
                        return deadlineDate;
                }

                // 両方設定されている場合は早い方を使用する
                return deadlineDate.isBefore(plannedDate)
                                ? deadlineDate
                                : plannedDate;
        }

        /**
         * 降順で並び替える際に使用する日付を取得する。
         *
         * 日付未設定の要返信情報は登録日時、
         * 企業からの返信待ち・返信済みは実際の返信日、
         * 返信不要は最終更新日時を使用する。
         *
         * @param reply 返信情報
         * @return 並び替えに使用する日付
         */
        private Date getReplyDescendingSortDate(Reply reply) {

                String status = reply.getReplyStatus();

                if (isPending(reply)
                                && reply.getDeadlineDate() == null
                                && reply.getPlannedReplyDate() == null) {

                        return reply.getCreatedAt();
                }

                if ("WAITING".equals(status)
                                || "REPLIED".equals(status)) {

                        return reply.getRepliedDate();
                }

                if ("NOT_REQUIRED".equals(status)) {
                        return reply.getUpdatedAt();
                }

                return null;
        }

        /**
         * 返信期限日を超過しているか判定する。
         *
         * 要返信の情報を対象とし、
         * 返信期限日が本日より前の場合にtrueを返す。
         *
         * @param reply 返信情報
         * @param today 本日の日付
         * @return 返信期限日を超過している場合はtrue
         */
        public boolean isDeadlineOverdue(
                        Reply reply,
                        LocalDate today) {

                if (!isPending(reply)) {
                        return false;
                }

                return DateUtils.isOverdue(
                                DateUtils.toLocalDate(reply.getDeadlineDate()),
                                today);
        }

        /**
         * 返信予定日を超過しているか判定する。
         *
         * 要返信の情報を対象とし、
         * 返信予定日が本日より前の場合にtrueを返す。
         *
         * @param reply 返信情報
         * @param today 本日の日付
         * @return 返信予定日を超過している場合はtrue
         */
        public boolean isPlannedDateOverdue(
                        Reply reply,
                        LocalDate today) {

                if (!isPending(reply)) {
                        return false;
                }

                return DateUtils.isOverdue(
                                DateUtils.toLocalDate(reply.getPlannedReplyDate()),
                                today);
        }

        /**
         * 返信情報を削除する。
         *
         * @param userId        ログインユーザーID
         * @param applicationId 応募ID
         * @param replyId       返信ID
         */
        public void delete(
                        String userId,
                        String applicationId,
                        String replyId) {

                // 削除対象の返信情報が存在することを確認する
                findById(userId, applicationId, replyId);

                // 返信情報を削除する
                replyRepository.deleteById(
                                userId,
                                applicationId,
                                replyId);
        }

        /**
         * 応募情報が存在することを確認する。
         *
         * ログインユーザーが管理する応募情報のみを対象とする。
         *
         * @param userId        ログインユーザーID
         * @param applicationId 応募ID
         */
        private void validateApplication(
                        String userId,
                        String applicationId) {

                if (userId == null || userId.isBlank()
                                || userId.contains("/")) {

                        throw new IllegalArgumentException(
                                        "ユーザーIDの指定が正しくありません。");
                }

                if (applicationId == null
                                || applicationId.isBlank()
                                || applicationId.contains("/")
                                || !applicationRepository.existsById(
                                                userId,
                                                applicationId)) {

                        throw new IllegalArgumentException(
                                        "指定された応募情報が存在しません。");
                }
        }

        /**
         * 返信情報の入力内容を確認し、整形する。
         *
         * 必須入力、文字数、返信状況、日付の整合性を確認する。
         *
         * @param reply 確認する返信情報
         */
        private void validateAndNormalize(Reply reply) {

                if (reply == null) {

                        throw new IllegalArgumentException(
                                        "返信情報を入力してください。");
                }

                // 返信件名の必須入力チェック
                if (reply.getReplyTitle() == null
                                || reply.getReplyTitle().isBlank()) {

                        throw new IllegalArgumentException(
                                        "返信件名を入力してください。");
                }

                // 返信件名の前後の空白を除去する
                reply.setReplyTitle(reply.getReplyTitle().strip());

                // 返信件名の文字数チェック
                if (reply.getReplyTitle().length() > MAX_TITLE_LENGTH) {

                        throw new IllegalArgumentException(
                                        "返信件名は100文字以内で入力してください。");
                }

                // 返信状況の必須入力チェック
                String status = reply.getReplyStatus();

                if (status == null || status.isBlank()) {

                        throw new IllegalArgumentException(
                                        "返信状況を選択してください。");
                }

                // 使用可能な返信ステータスか確認する
                if (!VALID_STATUSES.contains(status)) {

                        throw new IllegalArgumentException(
                                        "返信状況の指定が正しくありません。");
                }

                // メモの文字数チェックと整形
                if (reply.getMemo() != null) {

                        if (reply.getMemo().length() > MAX_MEMO_LENGTH) {

                                throw new IllegalArgumentException(
                                                "メモは5000文字以内で入力してください。");
                        }

                        String memo = reply.getMemo().strip();

                        reply.setMemo(memo.isEmpty() ? null : memo);
                }

                // 日付の整合性を確認する
                validateDates(reply);
        }

        /**
         * 返信情報の日付の整合性を確認する。
         *
         * @param reply 確認する返信情報
         */
        private void validateDates(Reply reply) {

                String status = reply.getReplyStatus();

                LocalDate today = LocalDate.now();

                LocalDate receivedDate = DateUtils.toLocalDate(reply.getReceivedDate());

                LocalDate deadlineDate = DateUtils.toLocalDate(reply.getDeadlineDate());

                LocalDate plannedDate = DateUtils.toLocalDate(reply.getPlannedReplyDate());

                LocalDate repliedDate = DateUtils.toLocalDate(reply.getRepliedDate());

                // 返信済み・企業からの返信待ちは実際の返信日が必須
                if (("REPLIED".equals(status)
                                || "WAITING".equals(status))
                                && repliedDate == null) {

                        throw new IllegalArgumentException(
                                        "実際の返信日を入力してください。");
                }

                // 返信期限日が連絡受信日より前の場合
                if (receivedDate != null
                                && deadlineDate != null
                                && deadlineDate.isBefore(receivedDate)) {

                        throw new IllegalArgumentException(
                                        "返信期限日は連絡受信日以降の日付を指定してください。");
                }

                // 返信予定日が連絡受信日より前の場合
                if (receivedDate != null
                                && plannedDate != null
                                && plannedDate.isBefore(receivedDate)) {

                        throw new IllegalArgumentException(
                                        "返信予定日は連絡受信日以降の日付を指定してください。");
                }

                // 返信予定日が返信期限日より後の場合
                if (plannedDate != null
                                && deadlineDate != null
                                && plannedDate.isAfter(deadlineDate)) {

                        throw new IllegalArgumentException(
                                        "返信予定日は返信期限日以前の日付を指定してください。");
                }

                // 実際の返信日が連絡受信日より前の場合
                if (receivedDate != null
                                && repliedDate != null
                                && repliedDate.isBefore(receivedDate)) {

                        throw new IllegalArgumentException(
                                        "実際の返信日は連絡受信日以降の日付を指定してください。");
                }

                // 実際の返信日が未来の日付の場合
                if (repliedDate != null
                                && repliedDate.isAfter(today)) {

                        throw new IllegalArgumentException(
                                        "実際の返信日に未来の日付は指定できません。");
                }
        }

        /**
         * 要返信の情報かどうかを判定する。
         *
         * @param reply 返信情報
         * @return 要返信の場合はtrue
         */
        private boolean isPending(Reply reply) {

                return "PENDING".equals(reply.getReplyStatus());
        }
}